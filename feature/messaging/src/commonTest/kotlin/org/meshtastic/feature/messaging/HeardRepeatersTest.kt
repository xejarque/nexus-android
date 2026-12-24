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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HeardRepeatersTest {

    @Test
    fun `each repeater is listed once with its nearest hop`() {
        val routes =
            listOf(
                MessageRoute(listOf("aa", "bb"), hopCount = 2, snr = -4f, rssi = -120),
                MessageRoute(listOf("bb"), hopCount = 1, snr = 8f, rssi = -100),
            )

        val heard = heardRepeaters(routes)

        assertEquals(listOf("aa", "bb"), heard.map { it.hash })
        assertEquals(listOf(1, 1), heard.map { it.hop })
    }

    @Test
    fun `signal belongs only to the repeater this radio heard`() {
        val heard = heardRepeaters(listOf(MessageRoute(listOf("aa", "bb"), hopCount = 2, snr = 3f, rssi = -90)))

        assertNull(heard.first().rssi)
        assertEquals(-90, heard.last().rssi)
    }

    @Test
    fun `received hops are not capped at seven`() {
        val routes = listOf(MessageRoute(List(12) { "aa" }, hopCount = 12, snr = null, rssi = null))

        assertEquals(12, receivedHops(routes))
    }

    @Test
    fun `hops are unknown without a route`() {
        assertNull(receivedHops(emptyList()))
    }
}
