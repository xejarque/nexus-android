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
package org.meshtastic.feature.node.jencore.admin

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.meshtastic.core.common.util.DateFormatter
import org.meshtastic.core.common.util.MetricFormatter
import org.meshtastic.core.common.util.NumberFormatter
import org.meshtastic.core.model.MeshCoreNeighbours
import org.meshtastic.core.model.NeighbourPoint
import org.meshtastic.core.model.RawTunnelContact
import org.meshtastic.core.model.RepeaterMetric
import org.meshtastic.core.model.RepeaterSample
import org.meshtastic.core.model.layoutNeighbours
import org.meshtastic.core.repository.JenCoreRawRepository
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.meshcore_history_battery
import org.meshtastic.core.resources.meshcore_history_empty
import org.meshtastic.core.resources.meshcore_history_humidity
import org.meshtastic.core.resources.meshcore_history_noise
import org.meshtastic.core.resources.meshcore_history_queue
import org.meshtastic.core.resources.meshcore_history_range
import org.meshtastic.core.resources.meshcore_history_rssi
import org.meshtastic.core.resources.meshcore_history_snr
import org.meshtastic.core.resources.meshcore_history_temperature
import org.meshtastic.core.resources.meshcore_history_title
import org.meshtastic.core.resources.meshcore_neighbour_map_hint
import org.meshtastic.core.resources.meshcore_neighbour_map_legend
import org.meshtastic.core.resources.meshcore_neighbour_map_title
import org.meshtastic.core.ui.theme.StatusColors.StatusGreen
import org.meshtastic.core.ui.theme.StatusColors.StatusRed
import org.meshtastic.core.ui.theme.StatusColors.StatusYellow

private const val SHORT_HASH_CHARS = 4
private const val GOOD_SNR = 5f
private const val FAIR_SNR = -7f
private const val MAP_MARGIN = 0.85f
private const val CENTER_RADIUS = 10f
private const val NODE_RADIUS = 7f
private const val LINK_WIDTH = 4f
private const val CHART_WIDTH = 4f

/** Who the repeater hears, drawn around it and coloured by signal. Needs a neighbours answer first. */
@Composable
internal fun NeighbourMapCard(contact: RawTunnelContact, session: RepeaterSession) {
    val data = session.guest[GuestQuery.NEIGHBOURS]?.data
    val neighbours = remember(data) { data?.let { MeshCoreNeighbours.read(it) }?.neighbours.orEmpty() }
    val repository = koinInject<JenCoreRawRepository>()
    val contacts by remember { repository.observeContacts() }.collectAsStateWithLifecycle(emptyList())
    AdminCard {
        Text(stringResource(Res.string.meshcore_neighbour_map_title), style = MaterialTheme.typography.titleMedium)
        if (neighbours.isEmpty()) {
            Note(stringResource(Res.string.meshcore_neighbour_map_hint))
        } else {
            val points = remember(neighbours, contacts) { layoutNeighbours(neighbours, contact.position, contacts) }
            NeighbourCanvas(points)
            points.forEach { point ->
                StatusRow(
                    label = point.name ?: point.neighbour.keyPrefix.hex(),
                    value = MetricFormatter.snr(point.neighbour.snr),
                    color = snrColor(point.neighbour.snr),
                )
            }
            Note(stringResource(Res.string.meshcore_neighbour_map_legend))
        }
    }
}

@Composable
@ReadOnlyComposable
private fun snrColor(snr: Float): Color = when {
    snr >= GOOD_SNR -> MaterialTheme.colorScheme.StatusGreen
    snr >= FAIR_SNR -> MaterialTheme.colorScheme.StatusYellow
    else -> MaterialTheme.colorScheme.StatusRed
}

@Composable
private fun NeighbourCanvas(points: List<NeighbourPoint>) {
    val colors = points.map { snrColor(it.neighbour.snr) }
    val center = MaterialTheme.colorScheme.primary
    val textStyle = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface)
    val measurer: TextMeasurer = rememberTextMeasurer()
    Canvas(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
        val half = size.width / 2
        val middle = Offset(half, half)
        points.forEachIndexed { index, point ->
            val at = Offset(half + point.x * half * MAP_MARGIN, half - point.y * half * MAP_MARGIN)
            drawLine(colors[index], middle, at, strokeWidth = LINK_WIDTH)
            drawCircle(colors[index], NODE_RADIUS, at, style = if (point.geographic) Stroke(LINK_WIDTH) else Stroke(1f))
            val label =
                measurer.measure(point.name ?: point.neighbour.keyPrefix.hex().take(SHORT_HASH_CHARS), textStyle)
            val x = at.x.coerceAtMost(size.width - label.size.width)
            drawText(label, topLeft = Offset(x.coerceAtLeast(0f), at.y))
        }
        drawCircle(center, CENTER_RADIUS, middle)
    }
}

private fun RepeaterMetric.label(): StringResource = when (this) {
    RepeaterMetric.BATTERY_VOLTS -> Res.string.meshcore_history_battery
    RepeaterMetric.NOISE_FLOOR -> Res.string.meshcore_history_noise
    RepeaterMetric.LAST_RSSI -> Res.string.meshcore_history_rssi
    RepeaterMetric.LAST_SNR -> Res.string.meshcore_history_snr
    RepeaterMetric.TX_QUEUE -> Res.string.meshcore_history_queue
    RepeaterMetric.TEMPERATURE -> Res.string.meshcore_history_temperature
    RepeaterMetric.HUMIDITY -> Res.string.meshcore_history_humidity
}

/** How one reading of the repeater changed across the answers this phone got. */
@Composable
internal fun HistoryCard(history: List<RepeaterSample>) {
    var chosen by remember { mutableStateOf(RepeaterMetric.BATTERY_VOLTS) }
    val available = RepeaterMetric.entries.filter { metric -> history.any { metric in it.values } }
    AdminCard {
        Text(stringResource(Res.string.meshcore_history_title), style = MaterialTheme.typography.titleMedium)
        if (available.isEmpty()) {
            Note(stringResource(Res.string.meshcore_history_empty))
            return@AdminCard
        }
        val metric = chosen.takeIf { it in available } ?: available.first()
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            available.forEach {
                FilterChip(
                    selected = it == metric,
                    onClick = { chosen = it },
                    label = { Text(stringResource(it.label())) },
                )
            }
        }
        val points = history.mapNotNull { sample -> sample.values[metric]?.let { sample.time to it } }
        HistoryChart(points)
        Note(
            stringResource(
                Res.string.meshcore_history_range,
                NumberFormatter.format(points.minOf { it.second }.toDouble(), 2),
                NumberFormatter.format(points.maxOf { it.second }.toDouble(), 2),
                NumberFormatter.format(points.last().second.toDouble(), 2),
                DateFormatter.formatDateTime(points.first().first),
                DateFormatter.formatDateTime(points.last().first),
            ),
        )
    }
}

/** A line over time; a single reading is a dot. */
@Composable
private fun HistoryChart(points: List<Pair<Long, Float>>) {
    val color = MaterialTheme.colorScheme.primary
    Canvas(modifier = Modifier.fillMaxWidth().height(140.dp)) {
        val low = points.minOf { it.second }
        val range = (points.maxOf { it.second } - low).takeIf { it > 0f } ?: 1f
        val start = points.first().first
        val span = (points.last().first - start).takeIf { it > 0 } ?: 1L
        val spots = points.map { (time, value) ->
            Offset(size.width * (time - start) / span, size.height * (1f - (value - low) / range))
        }
        val line = Path()
        spots.forEachIndexed { index, spot ->
            if (index == 0) line.moveTo(spot.x, spot.y) else line.lineTo(spot.x, spot.y)
            drawCircle(color, CHART_WIDTH, spot)
        }
        drawPath(line, color, style = Stroke(CHART_WIDTH))
    }
}
