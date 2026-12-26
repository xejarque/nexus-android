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
package org.meshtastic.feature.node.jencore.tools

import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okio.ByteString
import okio.ByteString.Companion.decodeHex
import okio.ByteString.Companion.toByteString
import org.meshtastic.core.model.MeshCoreTrace
import org.meshtastic.core.model.RawTunnelContact
import org.meshtastic.core.model.RawTunnelKind
import org.meshtastic.core.model.RawTunnelPacket
import org.meshtastic.core.model.parseRawTunnelChunk
import org.meshtastic.core.repository.JenCoreRawRepository
import org.meshtastic.core.repository.MeshCoreToolsPrefs
import org.meshtastic.core.repository.PacketHandler
import org.meshtastic.proto.ToRadio
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PingViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val frames = MutableSharedFlow<RawTunnelPacket>(extraBufferCapacity = 8)
    private val sent = mutableListOf<ByteString>()
    private val raw: JenCoreRawRepository = mock(MockMode.autofill)
    private val prefs: MeshCoreToolsPrefs = mock(MockMode.autofill)
    private val radio: PacketHandler = mock(MockMode.autofill)
    private val contact =
        RawTunnelContact(
            publicKey = "da29e95b02e00ffa15645775fb1d2ba222a1943395eea06b94e2c057b7be69d0".decodeHex(),
            name = "Hill",
            nodeType = 2,
            lastHeard = 0,
            senderHash = null,
            pathHashes = emptyList(),
            rssi = null,
            snr = null,
        )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        every { raw.incomingFrames } returns frames
        every { prefs.manualRoutes } returns MutableStateFlow(emptyMap())
        every { radio.trySendToRadio(any()) } calls
            {
                val encrypted = it.arg<ToRadio>(0).packet?.encrypted
                sent += checkNotNull(parseRawTunnelChunk(encrypted)).bytes
                true
            }
    }

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel() = PingViewModel(raw, radio, prefs, testScheduler.timeSource)

    /** The trace as it comes home: the same payload, with one SNR for its one hop. */
    private fun echoOf(trace: ByteString, receivedDate: Long) = RawTunnelPacket(
        uuid = "echo",
        logUuid = null,
        receivedDate = receivedDate,
        kind = RawTunnelKind.MESHCORE,
        sequence = 1,
        frame = (byteArrayOf(trace[0], 1, 20) + trace.substring(2).toByteArray()).toByteString(),
        meshCore = null,
        rssi = null,
        snr = 3f,
        frequencyError = null,
        codingRate = null,
        fromNum = 1,
        channel = 0,
    )

    @Test
    fun `the round trip is timed by the phone and not by the radio clock`() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.start(contact)
        runCurrent()

        advanceTimeBy(200)
        // A radio whose clock is far from the phone's, and counts whole seconds.
        frames.emit(echoOf(sent.single(), receivedDate = 30_000L))
        runCurrent()

        val ping = viewModel.run.value.pings.single()
        assertEquals(200L, ping.roundTripMillis)
        assertEquals(5f, ping.snrThere)
        assertEquals(3f, ping.snrBack)
        viewModel.stop()
    }

    @Test
    fun `pings nobody answers are counted as lost`() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.start(contact)

        testScheduler.advanceUntilIdle()

        val run = viewModel.run.value
        assertEquals(5, run.pings.size)
        assertTrue(run.pings.all { it.lost })
        assertEquals(false, run.running)
        assertEquals(5, sent.map { MeshCoreTrace.read(it)?.tag }.distinct().size)
    }

    @Test
    fun `a frame the radio does not take ends the run as not sent`() = runTest(dispatcher) {
        every { radio.trySendToRadio(any()) } returns false
        val viewModel = viewModel()

        viewModel.start(contact)
        testScheduler.advanceUntilIdle()

        assertTrue(viewModel.run.value.notSent)
        assertEquals(emptyList(), viewModel.run.value.pings)
    }
}
