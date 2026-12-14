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
package org.meshtastic.core.model

import okio.ByteString.Companion.decodeHex
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MeshCoreRouteReportTest {

    // "MCRT" 1, packet id 0x00ABC779, flood, two-byte hashes, 2 hops, -4.25 dB, -90 dBm, a1b2 c3d4.
    private val twoHops = "4d43525401" + "79c7ab00" + "010202" + "ef" + "a6ff" + "a1b2c3d4"

    @Test
    fun `a report gives the packet it belongs to and its route`() {
        val report = MeshCoreRouteReport.parse(twoHops.decodeHex())

        val route = MessageRoute(relays = listOf("a1b2", "c3d4"), hopCount = 2, snr = -4.25f, rssi = -90)
        assertEquals(MeshCoreRouteReport(0x00ABC779, route), report)
    }

    @Test
    fun `a text heard direct has no relays`() {
        val report = MeshCoreRouteReport.parse(("4d43525401" + "01000000" + "010100" + "10" + "a6ff").decodeHex())

        assertEquals(MessageRoute(relays = emptyList(), hopCount = 0, snr = 4f, rssi = -90), report?.route)
    }

    @Test
    fun `other private port traffic is not a report`() {
        assertNull(MeshCoreRouteReport.parse("47414d45532068692d73636f726573".decodeHex()))
    }

    @Test
    fun `a report cut short is refused`() {
        assertNull(MeshCoreRouteReport.parse(twoHops.dropLast(2).decodeHex()))
    }

    @Test
    fun `a report written by the app reads back as the same route`() {
        val path = "a1b2c3d4".decodeHex()

        val report = MeshCoreRouteReport.parse(MeshCoreRouteReport.encode(-7, 1, 2, path, -7.75f, -104))

        assertEquals(MeshCoreRouteReport(-7, MessageRoute(listOf("a1b2", "c3d4"), 2, -7.75f, -104)), report)
    }
}
