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
package org.meshtastic.feature.node.jencore

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okio.ByteString.Companion.decodeHex
import org.meshtastic.core.model.RawTunnelContact
import org.meshtastic.core.model.RawTunnelKind
import org.meshtastic.core.model.RawTunnelPacket
import org.meshtastic.core.repository.FileService
import org.meshtastic.core.repository.JenCoreRawRepository
import org.meshtastic.core.repository.UiPrefs
import org.meshtastic.core.repository.XModemManager
import org.meshtastic.core.repository.usecase.SendMessageUseCase
import org.meshtastic.core.testing.FakeMeshLogRepository
import org.meshtastic.core.testing.FakeNodeRepository
import org.meshtastic.core.testing.FakeRadioConfigRepository
import org.meshtastic.core.ui.util.SnackbarManager
import org.meshtastic.feature.node.domain.usecase.SendNexusCommandUseCase
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class JenCoreViewModelTest {

    private val mainDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(mainDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class OneFrame : JenCoreRawRepository {
        override fun observePackets(limit: Int): Flow<List<RawTunnelPacket>> = flowOf(
            listOf(
                RawTunnelPacket(
                    uuid = "frame",
                    logUuid = null,
                    receivedDate = 1_000L,
                    kind = RawTunnelKind.MESHCORE,
                    sequence = 1,
                    frame = "1500".decodeHex(),
                    meshCore = null,
                    rssi = -90,
                    snr = 5f,
                    frequencyError = null,
                    codingRate = null,
                    fromNum = 1,
                    channel = 0,
                ),
            ),
        )

        override fun observeContacts(): Flow<List<RawTunnelContact>> = flowOf(emptyList())

        override suspend fun insert(packet: RawTunnelPacket) = Unit

        override suspend fun deleteAll() = Unit
    }

    @Test
    fun `packet rows are decoded off the main dispatcher`() = runTest {
        val compute = StandardTestDispatcher(TestCoroutineScheduler())
        val uiPrefs =
            mock<UiPrefs>(MockMode.autofill) { every { meshCoreRegions } returns MutableStateFlow(emptyList()) }
        val radioConfigRepository = FakeRadioConfigRepository()
        val viewModel =
            JenCoreViewModel(
                sendNexusCommandUseCase =
                SendNexusCommandUseCase(
                    radioConfigRepository,
                    mock<SendMessageUseCase>(MockMode.autofill),
                    uiPrefs,
                ),
                nodeRepository = FakeNodeRepository(),
                rawRepository = OneFrame(),
                meshLogRepository = FakeMeshLogRepository(),
                radioConfigRepository = radioConfigRepository,
                xModemManager =
                mock<XModemManager>(MockMode.autofill) { every { fileTransferFlow } returns emptyFlow() },
                fileService = mock<FileService>(MockMode.autofill),
                snackbarManager = SnackbarManager(),
                uiPrefs = uiPrefs,
                computeDispatcher = compute,
            )

        backgroundScope.launch { viewModel.packetRows.collect {} }
        runCurrent()
        assertEquals(0, viewModel.packetRows.value.size)

        compute.scheduler.runCurrent()
        runCurrent()
        assertEquals(1, viewModel.packetRows.value.size)
    }
}
