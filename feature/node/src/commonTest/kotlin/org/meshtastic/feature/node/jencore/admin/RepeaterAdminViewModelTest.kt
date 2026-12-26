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
package org.meshtastic.feature.node.jencore.admin

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okio.ByteString.Companion.decodeHex
import org.meshtastic.core.di.CoroutineDispatchers
import org.meshtastic.core.model.MeshCoreIdentity
import org.meshtastic.core.model.RawTunnelContact
import org.meshtastic.core.model.RawTunnelKind
import org.meshtastic.core.model.RawTunnelPacket
import org.meshtastic.core.repository.JenCoreRawRepository
import org.meshtastic.core.repository.MeshCoreAdminStore
import org.meshtastic.core.repository.MeshCoreToolsPrefs
import org.meshtastic.core.repository.PacketHandler
import org.meshtastic.core.repository.StoredMeshCoreIdentity
import org.meshtastic.core.ui.util.SnackbarManager
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The answers are the frames [RepeaterAdminEngineTest] uses, for the same identity and repeater. */
@OptIn(ExperimentalCoroutinesApi::class)
class RepeaterAdminViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val frames = MutableSharedFlow<RawTunnelPacket>(extraBufferCapacity = 8)
    private val store: MeshCoreAdminStore = mock(MockMode.autofill)
    private val raw: JenCoreRawRepository = mock(MockMode.autofill)
    private val prefs: MeshCoreToolsPrefs = mock(MockMode.autofill)
    private val radio: PacketHandler = mock(MockMode.autofill)
    private val me =
        MeshCoreIdentity.fromSeed(
            "0102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f20".decodeHex().toByteArray(),
        )
    private val repeaterKey = "da29e95b02e00ffa15645775fb1d2ba222a1943395eea06b94e2c057b7be69d0"
    private val loginOk = "2101cc79da22b4ccf854e3505101415dae3fbd6fe50aa1ab00ceab81efa5fd405a49a2e80a2d99"
    private val cliAnswer =
        "094079da9e5cdd55c27101dc4f6fce9d228d8be07b7d03485185d24366126a00e11be03b6fd2d608f2fed7bbe74b5b37f67a4e12b7ee"

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        every { store.identity() } returns StoredMeshCoreIdentity(me.publicKey.hex(), me.privateKey.hex())
        every { store.trustedKeys() } returns emptySet()
        every { raw.incomingFrames } returns frames
        every { prefs.manualRoutes } returns MutableStateFlow(emptyMap())
        every { radio.trySendToRadio(any()) } returns true
    }

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.signedIn(): RepeaterAdminViewModel {
        val viewModel =
            RepeaterAdminViewModel(
                store = store,
                rawRepository = raw,
                packetHandler = radio,
                dispatchers = CoroutineDispatchers(dispatcher, dispatcher, dispatcher),
                snackbarManager = SnackbarManager(),
                toolsPrefs = prefs,
            )
        backgroundScope.launch { viewModel.sessions.collect() }
        runCurrent()
        val contact =
            RawTunnelContact(
                publicKey = repeaterKey.decodeHex(),
                name = "Hill",
                nodeType = RepeaterAdminEngine.MESHCORE_REPEATER,
                lastHeard = 0,
                senderHash = null,
                pathHashes = emptyList(),
                rssi = null,
                snr = null,
                hashSize = 1,
            )
        assertTrue(viewModel.open(contact))
        viewModel.login(repeaterKey, "password")
        runCurrent()
        hear(loginOk)
        return viewModel
    }

    private fun TestScope.hear(frame: String) {
        frames.tryEmit(
            RawTunnelPacket(
                uuid = "frame",
                logUuid = null,
                receivedDate = 0,
                kind = RawTunnelKind.MESHCORE,
                sequence = 1,
                frame = frame.decodeHex(),
                meshCore = null,
                rssi = null,
                snr = null,
                frequencyError = null,
                codingRate = null,
                fromNum = 1,
                channel = 0,
            ),
        )
        runCurrent()
    }

    private fun RepeaterAdminViewModel.route() = sessions.value.getValue(repeaterKey).route

    @Test
    fun `the route is kept while commands are answered and dropped when one is not`() = runTest(dispatcher) {
        val viewModel = signedIn()

        viewModel.sendCli(repeaterKey, "ver")
        runCurrent()
        hear(cliAnswer)
        advanceTimeBy(60_000)
        runCurrent()
        assertNotNull(viewModel.route())

        viewModel.sendCli(repeaterKey, "clock")
        advanceTimeBy(60_000)
        runCurrent()
        assertNull(viewModel.route())
    }
}
