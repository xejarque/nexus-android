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

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.dp

/**
 * Lays readings out across the full width: the first at the start, the last at the end and the rest between. With
 * [columns] each row is a grid of that many, so a short last row keeps to the columns above it. Unlike a plain row, a
 * reading that does not fit moves whole to the next line instead of being squeezed.
 */
@Composable
internal fun NodeMetricFlow(columns: Int? = null, content: @Composable () -> Unit) {
    Layout(content = content, modifier = Modifier.fillMaxWidth()) { measurables, constraints ->
        val width = constraints.maxWidth
        val gap = 8.dp.roundToPx()
        val lineGap = 8.dp.roundToPx()
        val items =
            measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }.filter { it.width > 0 }
        val rows = metricRows(items.map { it.width }, width, gap, columns ?: Int.MAX_VALUE)
        val heights = rows.map { row -> row.maxOf { items[it].height } }
        val height = heights.sum() + lineGap * (rows.size - 1).coerceAtLeast(0)
        layout(width, height.coerceIn(constraints.minHeight, constraints.maxHeight)) {
            var top = 0
            rows.forEachIndexed { index, row ->
                val placeables: List<Placeable> = row.map { items[it] }
                metricOffsets(placeables.map { it.width }, width, gap, columns).forEachIndexed { i, x ->
                    placeables[i].placeRelative(x, top + (heights[index] - placeables[i].height) / 2)
                }
                top += heights[index] + lineGap
            }
        }
    }
}

/** Fills rows in order, each with at most [limit] items that fit [width] with [gap] between them. */
internal fun metricRows(widths: List<Int>, width: Int, gap: Int, limit: Int): List<List<Int>> {
    val rows = mutableListOf<MutableList<Int>>()
    var used = 0
    widths.forEachIndexed { index, item ->
        val row = rows.lastOrNull()
        if (row == null || row.size == limit || used + gap + item > width) {
            rows += mutableListOf(index)
            used = item
        } else {
            row += index
            used += gap + item
        }
    }
    return rows
}

/** Where each item of one row starts: on its column's anchor (start, middle, end) unless a neighbour is in the way. */
internal fun metricOffsets(widths: List<Int>, width: Int, gap: Int, columns: Int?): List<Int> {
    val last = (columns ?: widths.size) - 1
    val offsets = widths.mapIndexed { i, item -> if (last <= 0) 0 else (width - item) * i / last }.toMutableList()
    for (i in 1..widths.lastIndex) offsets[i] = maxOf(offsets[i], offsets[i - 1] + widths[i - 1] + gap)
    var limit = width
    for (i in widths.indices.reversed()) {
        offsets[i] = minOf(offsets[i], limit - widths[i]).coerceAtLeast(0)
        limit = offsets[i] - gap
    }
    return offsets
}
