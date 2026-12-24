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

import org.meshtastic.core.common.util.MetricFormatter
import org.meshtastic.core.model.MeshCoreHashNames
import org.meshtastic.core.model.MessageRoute

/**
 * A repeater seen in the path of at least one copy of a message. MeshCore channels have no acknowledgement, so this is
 * all that can be known about who heard it.
 */
internal data class HeardRepeater(
    val hash: String,
    /** Its place in the shortest path it appears in, counting from 1 at the sender. */
    val hop: Int,
    /** Only measured when this radio heard the repeater itself, as the last one of a path. */
    val snr: Float?,
    val rssi: Int?,
)

/** One entry per repeater across [routes], nearest to the sender first and then in the order heard. */
internal fun heardRepeaters(routes: List<MessageRoute>): List<HeardRepeater> = routes
    .flatMap { route ->
        route.relays.mapIndexed { index, hash ->
            val isLast = index == route.relays.lastIndex
            HeardRepeater(
                hash = hash,
                hop = route.unknownRelays + index + 1,
                snr = route.snr.takeIf { isLast },
                rssi = route.rssi.takeIf { isLast },
            )
        }
    }
    .groupBy { it.hash }
    .map { (_, seen) ->
        val measured = seen.filter { it.rssi != null || it.snr != null }.maxByOrNull { it.snr ?: Float.MIN_VALUE }
        seen.minBy { it.hop }.copy(snr = measured?.snr, rssi = measured?.rssi)
    }
    .sortedBy { it.hop }

/** One line per repeater, laid out as the Meshtastic ACK summary is. */
internal fun formatHeardRepeaters(repeaters: List<HeardRepeater>, names: MeshCoreHashNames): String =
    repeaters.joinToString("\n") { repeater ->
        listOfNotNull(
            names.label(repeater.hash),
            repeater.rssi?.let { MetricFormatter.rssi(it) },
            repeater.snr?.let { MetricFormatter.snr(it, 1) },
            "${repeater.hop} hops",
        )
            // Lines wrap between metrics, never inside one.
            .joinToString(" · ") { it.replace(' ', NO_BREAK_SPACE) }
    }

/** Repeaters the received copy of a message crossed: the first copy heard says it, with no 3-bit ceiling. */
internal fun receivedHops(routes: List<MessageRoute>): Int? =
    routes.firstOrNull()?.hopCount?.takeIf { it != MessageRoute.UNKNOWN_HOPS }
