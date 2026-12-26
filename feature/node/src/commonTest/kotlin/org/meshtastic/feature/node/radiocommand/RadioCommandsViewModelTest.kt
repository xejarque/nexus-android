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
package org.meshtastic.feature.node.radiocommand

import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.meshtastic.core.model.radiocommand.RadioCommand
import org.meshtastic.core.model.radiocommand.RadioCommandCategory
import org.meshtastic.core.model.radiocommand.RadioFirmware
import org.meshtastic.core.repository.RadioInterfaceService
import org.meshtastic.core.testing.FakeApplicationCoroutineScope
import org.meshtastic.core.testing.FakeNodeRepository
import org.meshtastic.core.testing.FakeRadioConfigRepository
import org.meshtastic.core.testing.FakeServiceRepository
import org.meshtastic.core.testing.TestDataFactory
import org.meshtastic.feature.node.domain.usecase.RadioCommandOutcome
import org.meshtastic.feature.node.domain.usecase.RunRadioCommandUseCase
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class RadioCommandsViewModelTest {
    private val nodes = FakeNodeRepository()
    private val config = FakeRadioConfigRepository()
    private val radio: RadioInterfaceService = mock(MockMode.autofill)
    private val useCase =
        RunRadioCommandUseCase(
            sendMessageUseCase = mock(MockMode.autofill),
            radioConfigRepository = config,
            packetRepository = mock(MockMode.autofill),
            nodeRepository = nodes,
            uiPrefs = mock(MockMode.autofill),
            radioInterfaceService = radio,
            applicationScope = FakeApplicationCoroutineScope(UnconfinedTestDispatcher()),
        )
    private val name =
        RadioCommand(
            id = "name",
            template = "get name",
            readback = "get name",
            category = RadioCommandCategory.entries.first { it.firmware == RadioFirmware.ZEPHTACORE },
        )

    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = RadioCommandsViewModel(useCase, nodes, FakeServiceRepository(), config)

    private fun connectTo(nodeNum: Int, firmware: String = "2.7.0") =
        nodes.setMyNodeInfo(TestDataFactory.createMyNodeInfo(myNodeNum = nodeNum, firmwareVersion = firmware))

    @Test
    fun `what is known about one radio is not carried over to the next`() = runTest {
        everySuspend { radio.runRadioCli(any()) } returns "> Ana"
        connectTo(1)
        val viewModel = viewModel()
        viewModel.confirmMeshtacore()
        viewModel.run(name, "get name")
        viewModel.read(name)
        assertEquals(mapOf("name" to "Ana"), viewModel.currentValues.value)

        connectTo(1, firmware = "2.7.1")
        assertTrue(viewModel.meshtacoreConfirmed.value, "the same radio is still confirmed")

        connectTo(2)
        assertFalse(viewModel.meshtacoreConfirmed.value)
        assertTrue(viewModel.currentValues.value.isEmpty())
        assertTrue(viewModel.results.value.isEmpty())
    }

    @Test
    fun `a link that drops while a command is written says it was not sent`() = runTest {
        everySuspend { radio.runRadioCli(any()) } calls { error("not connected") }

        val outcomes = useCase(RadioFirmware.ZEPHTACORE, "get name", secret = false).toList()

        assertEquals(listOf<RadioCommandOutcome>(RadioCommandOutcome.NotSent), outcomes)
    }
}
