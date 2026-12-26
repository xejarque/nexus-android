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
package org.meshtastic.feature.messaging

import dev.mokkery.MockMode
import dev.mokkery.mock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import okio.ByteString.Companion.decodeHex
import org.meshtastic.core.model.MeshLog
import org.meshtastic.core.model.MessageRoute
import org.meshtastic.core.repository.RadioController
import org.meshtastic.core.testing.FakeMeshLogRepository
import org.meshtastic.proto.Data
import org.meshtastic.proto.FromRadio
import org.meshtastic.proto.MeshPacket
import org.meshtastic.proto.PortNum
import kotlin.test.Test
import kotlin.test.assertEquals

class MessageRoutesViewModelTest {

    @Test
    fun `routes of the asked packet come in the order heard and only once`() {
        val newestFirst = listOf(report(packet = "02", path = "cc"), report("01", "bb"), report("01", "aa"))
        val repeated = newestFirst + report("01", "aa")

        val routes = routesReported(repeated, packetId = 1)

        assertEquals(listOf(listOf("aa"), listOf("bb")), routes.map { it.relays })
    }

    @Test
    fun `routes are read off the collector's dispatcher`() = runTest {
        val compute = StandardTestDispatcher(TestCoroutineScheduler())
        val viewModel =
            MessageRoutesViewModel(
                meshLogRepository = FakeMeshLogRepository(),
                jenCoreRawRepository = EmptyJenCoreRawRepository(),
                radioController = mock<RadioController>(MockMode.autofill),
                computeDispatcher = compute,
            )
        val seen = mutableListOf<Map<Int, List<MessageRoute>>>()

        // Not backgroundScope: its context carries this test's scheduler, which the other dispatcher rejects.
        val collector = CoroutineScope(StandardTestDispatcher(testScheduler))
        collector.launch { viewModel.routesByPacket.toList(seen) }
        runCurrent()
        assertEquals(emptyList(), seen)

        compute.scheduler.runCurrent()
        runCurrent()
        assertEquals(listOf(emptyMap()), seen)
        collector.cancel()
    }

    private fun report(packet: String, path: String): MeshLog {
        val payload = ("4d43525401" + packet + "000000" + "010101" + "10" + "a6ff" + path).decodeHex()
        val data =
            Data.Builder()
                .also {
                    it.portnum = PortNum.PRIVATE_APP
                    it.payload = payload
                }
                .build()
        val meshPacket = MeshPacket.Builder().also { it.decoded = data }.build()
        return MeshLog(
            uuid = packet + path,
            message_type = "Packet",
            received_date = 0,
            raw_message = "",
            fromRadio = FromRadio.Builder().also { it.packet = meshPacket }.build(),
        )
    }
}
