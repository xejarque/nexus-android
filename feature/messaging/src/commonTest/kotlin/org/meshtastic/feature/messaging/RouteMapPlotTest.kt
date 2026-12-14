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

import org.meshtastic.core.model.MessageRoute
import org.meshtastic.proto.Position
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RouteMapPlotTest {

    private val origin = point(1)
    private val destination = point(2)
    private val locator = RelayLocator(mapOf("a1b2ff" to point(10), "a1c3ff" to point(11)))

    @Test
    fun `the line runs from the origin through the located relays to us`() {
        val plot = routeMapPlot(7, route("a1b2", "a1c3"), origin, destination, locator)

        assertEquals(listOf(1, 10, 11, 2), plot?.overlay?.forwardRoute)
        assertEquals(0, plot?.unplaced)
    }

    @Test
    fun `a hash that fits two nodes is counted as unplaced`() {
        val plot = routeMapPlot(7, route("a1"), origin, destination, locator)

        assertEquals(listOf(1, 2), plot?.overlay?.forwardRoute)
        assertEquals(1, plot?.unplaced)
    }

    @Test
    fun `one known place draws nothing`() {
        assertNull(routeMapPlot(7, route("ee"), origin, null, locator))
    }

    private fun route(vararg relays: String) = MessageRoute(relays.toList(), relays.size, snr = null, rssi = null)

    private fun point(num: Int) = RoutePoint(num, Position.Builder().also { it.latitude_i = num }.build())
}
