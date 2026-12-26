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
package org.meshtastic.core.data.manager

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.meshtastic.core.model.CompanionData
import org.meshtastic.core.model.CompanionProfile
import org.meshtastic.core.model.DataPacket
import org.meshtastic.core.model.MeshCoreTapback
import org.meshtastic.core.model.MeshProfile
import org.meshtastic.core.model.Message
import org.meshtastic.core.model.MessageStatus
import org.meshtastic.core.model.Node
import org.meshtastic.core.model.NodeAddress
import org.meshtastic.core.repository.MeshCoreCompanionRepository
import org.meshtastic.core.repository.PacketRepository
import org.meshtastic.core.repository.ReadTapback
import org.meshtastic.core.testing.FakeNodeRepository
import org.meshtastic.core.testing.FakeRadioConfigRepository
import org.meshtastic.proto.User
import kotlin.test.Test
import kotlin.test.assertEquals

class MeshCoreTapbacksImplTest {
    private val ours =
        Message(
            uuid = 1,
            receivedTime = SENT_SECONDS * 1_000,
            node = node("Node name"),
            text = "hola",
            fromLocal = true,
            time = "",
            meshTime = SENT_SECONDS * 1_000,
            read = true,
            status = MessageStatus.DELIVERED,
            routingError = 0,
            packetId = PACKET_ID,
            emojis = emptyList(),
            snr = null,
            rssi = null,
            hopsAway = 0,
            replyId = null,
        )

    private val packetRepository =
        mock<PacketRepository>(MockMode.autofill) {
            every { getMessagesFrom(any(), any(), any(), any()) } returns flowOf(listOf(ours))
        }

    private val tapbacks =
        MeshCoreTapbacksImpl(
            packetRepository = lazyOf(packetRepository),
            nodeRepository = FakeNodeRepository().also { it.setOurNode(node("Node name")) },
            radioConfigRepository = FakeRadioConfigRepository(),
            companion =
            mock<MeshCoreCompanionRepository>(MockMode.autofill) {
                every { data } returns
                    MutableStateFlow(CompanionData(profile = CompanionProfile(name = COMPANION_NAME)))
            },
        )

    private val target = MeshCoreTapback.Target(COMPANION_NAME, "hola", SENT_SECONDS, fromLocal = true)

    @Test
    fun `a reaction to our text on a phone channel names us as the companion does`() = runTest {
        val wire = MeshCoreTapback.reactionText("👍", target, direct = false)
        val packet =
            DataPacket(NodeAddress.ID_BROADCAST, PHONE_CHANNEL, wire).also { it.meshProfile = MeshProfile.MESHCORE }

        assertEquals(ReadTapback.Reaction("👍", PACKET_ID), tapbacks.read(packet, CONTACT_KEY))
    }

    @Test
    fun `our reaction on a phone channel is written as other apps read it`() = runTest {
        assertEquals(
            MeshCoreTapback.reactionText("👍", target, direct = false),
            tapbacks.reactionText("👍", PACKET_ID, CONTACT_KEY),
        )
    }

    private fun node(name: String) = Node(num = 7, user = User.Builder().also { it.long_name = name }.build())

    private companion object {
        const val PACKET_ID = 42
        const val PHONE_CHANNEL = 100
        const val CONTACT_KEY = "100^all"
        const val SENT_SECONDS = 1_790_000_000L
        const val COMPANION_NAME = "Radio name"
    }
}
