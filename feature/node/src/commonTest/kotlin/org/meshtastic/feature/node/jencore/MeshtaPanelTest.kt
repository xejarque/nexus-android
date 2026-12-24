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

import kotlin.test.Test
import kotlin.test.assertEquals

class MeshtaPanelTest {
    @Test
    fun keepsStableDestinationsAndAlwaysAllowsEditing() {
        assertEquals(listOf(-1, 1, 3), visiblePanelTabs(setOf("contacts", "files", "sunset")))
        assertEquals(listOf(-1), visiblePanelTabs(setOf("contacts", "files", "packets", "nexus")))
        assertEquals(listOf(-1, 0, 1, 2, 3), visiblePanelTabs(emptySet()))
    }

    @Test
    fun binsOldestToNewestExcludingFutureAndExpiredFrames() {
        val bins = trafficBins(listOf(0L, 1L, 840_000L, 840_001L, 900_000L, 900_001L), 900_000L)
        assertEquals(15, bins.size)
        assertEquals(1, bins.first())
        assertEquals(1, bins[13])
        assertEquals(2, bins.last())
        assertEquals(4, bins.sum())
    }
}
