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
package org.meshtastic.feature.messaging.alerts

import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode.Companion.exactly
import dev.mokkery.verifySuspend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okio.ByteString.Companion.toByteString
import org.meshtastic.core.common.util.nowSeconds
import org.meshtastic.core.model.ConnectionState
import org.meshtastic.core.model.MeshProfile
import org.meshtastic.core.model.Node
import org.meshtastic.core.repository.ConnectionStateProvider
import org.meshtastic.core.repository.MeshCoreToolsPrefs
import org.meshtastic.core.repository.PhoneChannelRepository
import org.meshtastic.core.repository.PhoneChannelsState
import org.meshtastic.core.repository.UiPrefs
import org.meshtastic.core.repository.usecase.SendMessageOutcome
import org.meshtastic.core.repository.usecase.SendMessageUseCase
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.UiText
import org.meshtastic.core.resources.sos_not_connected
import org.meshtastic.core.testing.FakeNodeRepository
import org.meshtastic.core.testing.FakeRadioConfigRepository
import org.meshtastic.core.ui.util.SnackbarManager
import org.meshtastic.feature.messaging.EmptyJenCoreRawRepository
import org.meshtastic.feature.messaging.MessagingUiTextResolver
import org.meshtastic.proto.ChannelSet
import org.meshtastic.proto.ChannelSettings
import org.meshtastic.proto.Config
import org.meshtastic.proto.Position
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class SosSendTest {
    private val connection = MutableStateFlow<ConnectionState>(ConnectionState.Connected)
    private val nodes = FakeNodeRepository()
    private val radioConfig = FakeRadioConfigRepository()
    private val snackbars = SnackbarManager()
    private val send: SendMessageUseCase = mock(MockMode.autofill)
    private val target = SosTarget("0^all", "Team", MeshProfile.MESHTASTIC)
    private val originalResolver = MessagingUiTextResolver.resolve

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        MessagingUiTextResolver.resolve = { text ->
            if ((text as UiText.Resource).res == Res.string.sos_not_connected) "not connected" else "not sent"
        }
    }

    @AfterTest
    fun tearDown() {
        MessagingUiTextResolver.resolve = originalResolver
        Dispatchers.resetMain()
    }

    private fun viewModel() = MessagingAlertsViewModel(
        rawRepository = EmptyJenCoreRawRepository(),
        radioConfigRepository = radioConfig,
        phoneChannels =
        mock<PhoneChannelRepository>(MockMode.autofill) {
            every { state } returns MutableStateFlow(PhoneChannelsState())
        },
        toolsPrefs =
        mock<MeshCoreToolsPrefs>(MockMode.autofill) {
            every { sosEnabled } returns MutableStateFlow(true)
            every { ignoredChannels } returns MutableStateFlow(emptySet())
        },
        uiPrefs =
        mock<UiPrefs>(MockMode.autofill) { every { meshCoreCatalog } returns MutableStateFlow(emptySet()) },
        nodeRepository = nodes,
        sendMessageUseCase = send,
        connectionStateProvider =
        mock<ConnectionStateProvider>(MockMode.autofill) { every { connectionState } returns connection },
        snackbarManager = snackbars,
    )

    @Test
    fun `without a radio the SOS is not queued and the user is told`() = runTest {
        connection.value = ConnectionState.Disconnected

        viewModel().sendSos(target)

        assertEquals("not connected", snackbars.events.first().message)
        verifySuspend(exactly(0)) { send(any(), any(), any()) }
    }

    @Test
    fun `an SOS that was refused or failed is reported`() = runTest {
        everySuspend { send(any(), any(), any()) } returns SendMessageOutcome.Refused
        viewModel().sendSos(target)
        assertEquals("not sent", snackbars.events.first().message)

        everySuspend { send(any(), any(), any()) } calls { error("database is locked") }
        viewModel().sendSos(target)
        assertEquals("not sent", snackbars.events.first().message)
    }

    @Test
    fun `a nameless secondary channel can get the SOS and a free slot cannot`() = runTest {
        val primary = ChannelSettings.Builder().also { it.name = "Team" }.build()
        val free = ChannelSettings.Builder().build()
        val nameless = ChannelSettings.Builder().also { it.psk = byteArrayOf(1).toByteString() }.build()
        val lora =
            Config.LoRaConfig.Builder()
                .also {
                    it.use_preset = true
                    it.modem_preset = Config.LoRaConfig.ModemPreset.LONG_FAST
                }
                .build()
        radioConfig.setChannelSet(
            ChannelSet.Builder()
                .also {
                    it.settings = listOf(primary, free, nameless)
                    it.lora_config = lora
                }
                .build(),
        )

        val targets = viewModel().sosTargets.first { it.isNotEmpty() }

        assertEquals(listOf("Team", "LongFast"), targets.map { it.name })
        assertEquals("2^all", targets.last().contactKey)
    }

    @Test
    fun `only a position that is not recent is reported as old`() {
        fun positionFrom(time: Int) = nodes.setOurNode(
            Node(
                num = 1,
                position =
                Position.Builder()
                    .also {
                        it.latitude_i = 400_000_000
                        it.longitude_i = -37_000_000
                        it.time = time
                    }
                    .build(),
            ),
        )
        val viewModel = viewModel()

        positionFrom(nowSeconds.toInt())
        assertNull(viewModel.oldPosition())
        positionFrom(nowSeconds.toInt() - 3600)
        assertNotNull(viewModel.oldPosition())
        positionFrom(0)
        assertNotNull(viewModel.oldPosition(), "a position of unknown age")
    }
}
