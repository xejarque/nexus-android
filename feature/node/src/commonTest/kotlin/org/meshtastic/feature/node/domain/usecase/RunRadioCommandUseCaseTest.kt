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
package org.meshtastic.feature.node.domain.usecase

import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.meshtastic.core.model.Message
import org.meshtastic.core.model.MessageStatus
import org.meshtastic.core.model.Node
import org.meshtastic.core.model.radiocommand.RadioFirmware
import org.meshtastic.core.repository.PacketRepository
import org.meshtastic.core.repository.UiPrefs
import org.meshtastic.core.repository.usecase.SendMessageOutcome
import org.meshtastic.core.repository.usecase.SendMessageUseCase
import org.meshtastic.core.testing.FakeApplicationCoroutineScope
import org.meshtastic.core.testing.FakeNodeRepository
import org.meshtastic.core.testing.FakeRadioConfigRepository
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

private const val PACKET = 7
private const val LINE = "/mtcl SKEY 1 abc"

@OptIn(ExperimentalCoroutinesApi::class)
class RunRadioCommandUseCaseTest {
    private val us = Node(num = 1)
    private val nodes = FakeNodeRepository()
    private val rows = MutableStateFlow<List<Message>>(emptyList())
    private val send: SendMessageUseCase = mock(MockMode.autofill)
    private val packets: PacketRepository = mock(MockMode.autofill)
    private val uiPrefs: UiPrefs = mock(MockMode.autofill)

    private val command = message(uuid = 1, at = 1_000, text = LINE, packetId = PACKET, status = MessageStatus.ENROUTE)
    private val lateReply = message(uuid = 2, at = 26_000, text = "> abc")
    private val typed = message(uuid = 3, at = 27_000, text = "hello", status = MessageStatus.ENROUTE)

    @BeforeTest
    fun setUp() {
        nodes.setOurNode(us)
        rows.value = listOf(command)
        every { uiPrefs.nexusChannelName } returns MutableStateFlow("")
        everySuspend { send.invoke(any(), any(), any()) } returns SendMessageOutcome.Queued(PACKET)
        every { packets.getMessagesFrom(any(), any(), any(), any()) } returns rows
        everySuspend { packets.deleteMessages(any()) } calls
            {
                val gone = it.arg<List<Long>>(0)
                rows.value = rows.value.filterNot { row -> row.uuid in gone }
            }
    }

    private fun message(
        uuid: Long,
        at: Long,
        text: String,
        packetId: Int = uuid.toInt() + 100,
        status: MessageStatus = MessageStatus.RECEIVED,
    ) = Message(
        uuid = uuid,
        receivedTime = at,
        node = us,
        text = text,
        fromLocal = true,
        time = "",
        read = true,
        status = status,
        routingError = 0,
        packetId = packetId,
        emojis = emptyList(),
        snr = null,
        rssi = null,
        hopsAway = 0,
        replyId = null,
    )

    private fun TestScope.useCase() = RunRadioCommandUseCase(
        radioConfigRepository = FakeRadioConfigRepository(),
        sendMessageUseCase = send,
        packetRepository = packets,
        nodeRepository = nodes,
        uiPrefs = uiPrefs,
        radioInterfaceService = mock(MockMode.autofill),
        applicationScope = FakeApplicationCoroutineScope(StandardTestDispatcher(testScheduler)),
    )

    @Test
    fun `an answer to a secret command that arrives after the wait is deleted`() = runTest {
        val outcomes = useCase()(RadioFirmware.MESHTACORE, LINE, secret = true).toList()
        runCurrent()
        assertEquals(listOf<RadioCommandOutcome>(RadioCommandOutcome.NoAnswer), outcomes)
        assertEquals(emptyList(), rows.value)

        rows.value = listOf(lateReply, typed)
        runCurrent()

        assertEquals(listOf(typed), rows.value)
    }

    @Test
    fun `it is deleted too when the screen was left before it came`() = runTest {
        val useCase = useCase()
        val screen = backgroundScope.launch { useCase(RadioFirmware.MESHTACORE, LINE, secret = true).collect() }
        runCurrent()
        screen.cancel()
        advanceTimeBy(25_000)
        assertEquals(emptyList(), rows.value)

        rows.value = listOf(lateReply)
        runCurrent()

        assertEquals(emptyList(), rows.value)
    }
}
