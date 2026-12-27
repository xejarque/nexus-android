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
package org.meshtastic.core.network.service

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MeshCoreAnalyzerServiceTest {
    private fun service(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        MeshCoreAnalyzerService(HttpClient(MockEngine { respond(body, status) }))

    @Test
    fun channelMessagesWithoutAHashOrATimeAreLeftOut() = runTest {
        val body =
            """{"messages":[
                {"sender":"Hill","text":"hi","timestamp":"2026-12-26T19:35:36Z","packetHash":"5a96","hops":2},
                {"sender":"Lake","text":"no hash","timestamp":"2026-12-26T19:35:36Z"},
                {"sender":"Lake","text":"no time","packetHash":"aa"}
            ],"total":3}"""

        val messages = service(body).channelMessages("#bot")

        assertEquals(listOf(AnalyzerMessage("Hill", "hi", 1_798_313_736_000, "5a96")), messages)
    }

    @Test
    fun observationsCarryTheirPath() = runTest {
        val body =
            """{"packet":{},"observations":[
                {"observer_name":"Base","observer_iata":"BCN","path_json":"[\"47D3\",\"D929\"]","snr":12.75},
                {"observer_name":"Near","path_json":null}
            ]}"""

        val observations = service(body).observations("d4af")

        assertEquals(
            listOf(
                AnalyzerObservation("Base", "BCN", listOf("47D3", "D929")),
                AnalyzerObservation("Near", null, emptyList()),
            ),
            observations,
        )
    }

    @Test
    fun anUnknownPacketIsEmptyAndAFailureIsNull() = runTest {
        assertEquals(emptyList(), service("", HttpStatusCode.NotFound).observations("d4af"))
        assertNull(service("", HttpStatusCode.InternalServerError).observations("d4af"))
        assertNull(service("<html>").channelMessages("#bot"))
    }
}
