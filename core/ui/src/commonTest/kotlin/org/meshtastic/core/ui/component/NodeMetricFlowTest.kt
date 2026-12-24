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
package org.meshtastic.core.ui.component

import kotlin.test.Test
import kotlin.test.assertEquals

class NodeMetricFlowTest {
    @Test
    fun readingsSpreadFromEdgeToEdge() {
        assertEquals(listOf(0, 40, 80), metricOffsets(listOf(20, 20, 20), 100, 5, null))
        assertEquals(listOf(0, 70), metricOffsets(listOf(20, 30), 100, 5, null))
    }

    @Test
    fun aShortGridRowKeepsItsColumns() {
        assertEquals(listOf(0, 40), metricOffsets(listOf(20, 20), 100, 5, 3))
    }

    @Test
    fun aWideReadingPushesItsNeighboursWithoutOverlap() {
        assertEquals(listOf(0, 55, 80), metricOffsets(listOf(50, 20, 20), 100, 5, 3))
        assertEquals(listOf(0, 25, 80), metricOffsets(listOf(20, 50, 20), 100, 5, 3))
    }

    @Test
    fun whatDoesNotFitMovesWholeToTheNextRow() {
        assertEquals(listOf(listOf(0, 1), listOf(2)), metricRows(listOf(50, 45, 20), 100, 5, 3))
        assertEquals(listOf(listOf(0, 1, 2), listOf(3)), metricRows(listOf(10, 10, 10, 10), 100, 5, 3))
    }
}
