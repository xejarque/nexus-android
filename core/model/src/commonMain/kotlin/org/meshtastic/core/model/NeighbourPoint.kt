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

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Where to draw one neighbour of a repeater, on a square where the repeater sits at (0, 0) and the edges are at ±1.
 * East is positive [x] and north positive [y].
 */
data class NeighbourPoint(
    val neighbour: MeshCoreNeighbour,
    val name: String?,
    val x: Float,
    val y: Float,
    /** False when a position was unknown and the spot only says how strong the link is. */
    val geographic: Boolean,
)

private const val STRONG_SNR = 10f
private const val WEAK_SNR = -20f
private const val NEAREST_RADIUS = 0.3f
private const val KM_PER_DEGREE = 111.32
private const val HALF_TURN = 180.0

/**
 * Places the [neighbours] around a repeater at [center] (latitude, longitude). Those whose position the [contacts] know
 * go where they are, to scale. The others are spread on a ring, closer in the stronger they were heard.
 */
fun layoutNeighbours(
    neighbours: List<MeshCoreNeighbour>,
    center: Pair<Double, Double>?,
    contacts: List<RawTunnelContact>,
): List<NeighbourPoint> {
    val matches = neighbours.map { neighbour ->
        neighbour to contacts.singleOrNull { it.publicKey.startsWith(neighbour.keyPrefix) }
    }
    val offsets = matches.map { (_, contact) -> offsetKm(center, contact?.position) }
    val span = offsets.filterNotNull().maxOfOrNull { max(abs(it.first), abs(it.second)) } ?: 0.0
    val scale = if (span == 0.0) 0.0 else 1.0 / span
    val unplaced = offsets.count { it == null }
    var ringSlot = 0
    return matches.zip(offsets) { (neighbour, contact), offset ->
        val spot =
            offset?.let { (east, north) -> (east * scale) to (north * scale) }
                ?: onRing(ringSlot++, unplaced, neighbour.snr)
        NeighbourPoint(neighbour, contact?.name, spot.first.toFloat(), spot.second.toFloat(), offset != null)
    }
}

private fun onRing(slot: Int, slots: Int, snr: Float): Pair<Double, Double> {
    val weakness = ((STRONG_SNR - snr) / (STRONG_SNR - WEAK_SNR)).coerceIn(0f, 1f)
    val radius = NEAREST_RADIUS + (1f - NEAREST_RADIUS) * weakness
    val angle = 2 * PI * slot / slots
    return (radius * sin(angle)) to (radius * cos(angle))
}

/** East and north distance in km from [from] to [to]; good enough for radio ranges. */
private fun offsetKm(from: Pair<Double, Double>?, to: Pair<Double, Double>?): Pair<Double, Double>? {
    if (from == null || to == null) return null
    val east = (to.second - from.second) * KM_PER_DEGREE * cos(from.first * PI / HALF_TURN)
    val north = (to.first - from.first) * KM_PER_DEGREE
    return east to north
}
