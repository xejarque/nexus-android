/*
 * Copyright (c) 2026 Jentastic contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package org.meshtastic.core.data.phonechannel

import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.ByteString.Companion.encodeUtf8
import org.meshtastic.core.model.CompanionChannel
import org.meshtastic.core.model.CompanionConversation
import org.meshtastic.core.model.CompanionData
import org.meshtastic.core.model.CompanionDelivery
import org.meshtastic.core.model.CompanionMessage
import org.meshtastic.core.model.CompanionProfile
import org.meshtastic.core.model.ConnectionState
import org.meshtastic.core.model.DataPacket
import org.meshtastic.core.model.MessageStatus
import org.meshtastic.core.model.Node
import org.meshtastic.core.model.NodeAddress
import org.meshtastic.core.model.Reaction
import org.meshtastic.core.model.meshCoreCompanionVersion
import org.meshtastic.core.repository.CompanionSendResult
import org.meshtastic.core.repository.ConnectionStateProvider
import org.meshtastic.core.repository.MeshCoreCompanionRepository
import org.meshtastic.core.repository.MeshDataHandler
import org.meshtastic.core.repository.NodeManager
import org.meshtastic.core.repository.PacketHandler
import org.meshtastic.core.repository.PacketRepository
import org.meshtastic.core.repository.UiPrefs
import org.meshtastic.core.repository.usecase.SendMessageUseCase
import org.meshtastic.core.testing.FakeApplicationCoroutineScope
import org.meshtastic.core.testing.FakeNodeRepository
import org.meshtastic.core.testing.FakeRadioConfigRepository
import org.meshtastic.core.testing.TestDataFactory
import org.meshtastic.proto.User
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@OptIn(ExperimentalCoroutinesApi::class)
class PhoneChannelRepositoryImplTest {
    private val club = CompanionChannel("club", "11".repeat(16))
    private val companionData =
        MutableStateFlow(CompanionData(profile = CompanionProfile(name = "Me"), channels = listOf(club)))
    private val companion =
        mock<MeshCoreCompanionRepository>(MockMode.autofill) {
            every { data } returns companionData
            everySuspend { sendChannel(any(), any()) } calls
                { call ->
                    storeSent(call.arg(1))
                    CompanionSendResult.SENT
                }
        }

    private val nodes = mutableMapOf<Int, Node>()
    private val nodeManager =
        mock<NodeManager>(MockMode.autofill) {
            every { myNodeNum } returns MutableStateFlow<Int?>(MY_NODE)
            every { nodeDBbyNodeNum } returns nodes
        }

    private val statuses = mutableListOf<Pair<Int, MessageStatus>>()
    private val reactionUpdates = mutableListOf<Reaction>()
    private var reactions = emptyList<Reaction>()
    private val packetRepository =
        mock<PacketRepository>(MockMode.autofill) {
            everySuspend { findPacketsWithId(any()) } calls { call -> listOf(text("ok", call.arg(0))) }
            everySuspend { updateMessageStatus(any<DataPacket>(), any()) } calls
                { call ->
                    statuses.add(call.arg<DataPacket>(0).id to call.arg(1))
                }
            everySuspend { findReactionsWithId(any()) } calls { reactions }
            everySuspend { updateReaction(any()) } calls { call -> reactionUpdates.add(call.arg(0)) }
        }

    private val received = mutableListOf<DataPacket>()
    private val dataHandler =
        mock<MeshDataHandler>(MockMode.autofill) {
            every { rememberDataPacket(any(), any(), any(), any()) } calls { call -> received.add(call.arg(0)) }
        }

    private fun storeSent(text: String) = companionData.update { data ->
        val message = message("sent-${data.messages.size}", text, outgoing = true)
        data.copy(messages = data.messages + message)
    }

    private fun message(id: String, text: String, outgoing: Boolean) = CompanionMessage(
        id = id,
        conversation = CompanionConversation.channel(club.keyHex),
        outgoing = outgoing,
        sender = if (outgoing) "Me" else "Ana",
        text = text,
        timestamp = SENDER_SECONDS,
        at = 0,
        delivery = if (outgoing) CompanionDelivery.SENT else CompanionDelivery.RECEIVED,
    )

    private fun text(body: String, id: Int) =
        DataPacket(NodeAddress.ID_BROADCAST, FIRST_NUMBER, body).also { it.id = id }

    private fun TestScope.repository(): PhoneChannelRepositoryImpl {
        val nodeRepository = FakeNodeRepository()
        nodeRepository.setMyNodeInfo(
            TestDataFactory.createMyNodeInfo(
                myNodeNum = MY_NODE,
                firmwareVersion = meshCoreCompanionVersion("1", 40),
            ),
        )
        return PhoneChannelRepositoryImpl(
            companion = companion,
            packetHandler = mock<PacketHandler>(MockMode.autofill),
            nodeRepository = nodeRepository,
            nodeManager = nodeManager,
            radioConfigRepository = FakeRadioConfigRepository(),
            uiPrefs = mock<UiPrefs>(MockMode.autofill),
            connectionStateProvider =
            mock<ConnectionStateProvider>(MockMode.autofill) {
                every { connectionState } returns MutableStateFlow<ConnectionState>(ConnectionState.Connected)
            },
            packetRepository = lazyOf(packetRepository),
            dataHandler = lazyOf(dataHandler),
            sendMessageUseCase = lazyOf(mock<SendMessageUseCase>(MockMode.autofill)),
            scope = FakeApplicationCoroutineScope(UnconfinedTestDispatcher(testScheduler)),
        )
    }

    @Test
    fun `the repeat of one of two identical texts delivers that one`() = runTest {
        val repository = repository()
        repository.send(text("ok", 1))
        repository.send(text("ok", 2))

        repository.onMeshCoreText(companionData.value.messages.first(), MY_NODE)

        assertEquals(listOf(1 to MessageStatus.DELIVERED), statuses)
    }

    @Test
    fun `a repeated reaction of ours is delivered`() = runTest {
        reactions =
            listOf(
                Reaction(
                    replyId = 9,
                    user = User.Builder().build(),
                    emoji = "👍",
                    timestamp = 0,
                    snr = null,
                    rssi = null,
                    hopsAway = 0,
                    packetId = 3,
                    status = MessageStatus.ENROUTE,
                ),
            )
        val repository = repository()
        repository.send(text("r:0000:00", 3))

        repository.onMeshCoreText(companionData.value.messages.single(), MY_NODE)

        assertEquals(listOf(MessageStatus.DELIVERED), reactionUpdates.map { it.status })
    }

    @Test
    fun `a received text keeps the time its writer gave it`() = runTest {
        repository().onMeshCoreText(message("in", "hola", outgoing = false), MY_NODE)

        assertEquals(SENDER_SECONDS * 1_000, received.single().time)
    }

    @Test
    fun `a writer who is already a contact is filed under it`() = runTest {
        nodes[CONTACT_NUM] =
            Node(
                num = CONTACT_NUM,
                user =
                User.Builder()
                    .also {
                        it.id = "!4d000002"
                        it.long_name = "Ana (MC)"
                        it.public_key = "key".encodeUtf8()
                    }
                    .build(),
            )

        repository().onMeshCoreText(message("in", "hola", outgoing = false), MY_NODE)

        assertEquals("!4d000002", received.single().from)
    }

    @Test
    fun `a Meshtastic channel without a PSK is refused`() = runTest {
        assertFalse(repository().addMeshtastic("club", ""))
    }

    private companion object {
        const val MY_NODE = 7
        const val CONTACT_NUM = 0x4D000002
        const val FIRST_NUMBER = 100
        const val SENDER_SECONDS = 1_790_000_000L
    }
}
