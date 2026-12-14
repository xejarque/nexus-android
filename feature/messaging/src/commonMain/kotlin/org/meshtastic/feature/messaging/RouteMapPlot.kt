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

import org.meshtastic.core.model.MeshProfile
import org.meshtastic.core.model.MessageRoute
import org.meshtastic.core.model.Node
import org.meshtastic.core.model.RawTunnelContact
import org.meshtastic.core.model.TracerouteOverlay
import org.meshtastic.core.model.meshProfile
import org.meshtastic.proto.Position

/** A place on the map, under the node number the traceroute map draws it with. */
internal data class RoutePoint(val nodeNum: Int, val position: Position)

/** One route drawn with the traceroute map, and how many of its repeaters have no known place. */
internal data class RouteMapPlot(val overlay: TracerouteOverlay, val positions: Map<Int, Position>, val unplaced: Int)

/** Finds where a relay is from its hash. A hash that fits several nodes is left off the map rather than guessed. */
internal class RelayLocator(private val pointsByKey: Map<String, RoutePoint?>) {
    fun locate(relayHex: String): RoutePoint? =
        pointsByKey.keys.singleOrNull { it.endsWithHash(relayHex) }?.let(pointsByKey::get)

    /** Keys of MeshCore nodes start with their hash; Meshtastic relay bytes end the node number. */
    private fun String.endsWithHash(hash: String): Boolean =
        if (startsWith(NODE_NUM_PREFIX)) endsWith(hash.lowercase()) else startsWith(hash.lowercase())

    companion object {
        private const val NODE_NUM_PREFIX = "!"
        private const val NODE_NUM_HEX_LENGTH = 8
        private const val HEX_RADIX = 16
        private const val SYNTHETIC_NUM_BYTES = 4
        private const val DEGREES_TO_PROTO = 1e7

        /** MeshCore relays are known by public key: the nodes first, then the adverts the raw tunnel heard. */
        fun meshCore(nodes: List<Node>, contacts: List<RawTunnelContact>): RelayLocator {
            val fromContacts = contacts.associate { it.publicKey.hex() to it.toPoint() }
            val fromNodes =
                nodes
                    .filter { it.meshProfile == MeshProfile.MESHCORE }
                    .mapNotNull { node ->
                        val key = (node.publicKey ?: node.user.public_key).takeIf { it.size >= SYNTHETIC_NUM_BYTES }
                        key?.let { it.hex() to (node.toPoint() ?: fromContacts[it.hex()]) }
                    }
                    .toMap()
            return RelayLocator(fromContacts + fromNodes)
        }

        fun meshtastic(nodes: List<Node>, ourNodeNum: Int?): RelayLocator = RelayLocator(
            nodes
                .filter { it.meshProfile == MeshProfile.MESHTASTIC && it.num != ourNodeNum }
                .associate { node ->
                    val hex = node.num.toUInt().toString(HEX_RADIX).padStart(NODE_NUM_HEX_LENGTH, '0')
                    "$NODE_NUM_PREFIX$hex" to node.toPoint()
                },
        )

        private fun RawTunnelContact.toPoint(): RoutePoint? = position?.let { (latitude, longitude) ->
            val nodeNum = publicKey.substring(0, SYNTHETIC_NUM_BYTES).hex().toUInt(HEX_RADIX).toInt()
            val place =
                Position.Builder()
                    .also {
                        it.latitude_i = (latitude * DEGREES_TO_PROTO).toInt()
                        it.longitude_i = (longitude * DEGREES_TO_PROTO).toInt()
                    }
                    .build()
            RoutePoint(nodeNum, place)
        }
    }
}

internal fun Node.toPoint(): RoutePoint? = validPosition?.let { RoutePoint(num, it) }

/** Null when fewer than two places are known: there is no line to draw. */
internal fun routeMapPlot(
    packetId: Int,
    route: MessageRoute,
    origin: RoutePoint?,
    destination: RoutePoint?,
    locator: RelayLocator,
): RouteMapPlot? {
    val relays = route.relays.mapNotNull(locator::locate)
    val points = listOfNotNull(origin) + relays + listOfNotNull(destination)
    val positions = points.associate { it.nodeNum to it.position }
    if (positions.size < 2) return null
    return RouteMapPlot(
        overlay = TracerouteOverlay(requestId = packetId, forwardRoute = points.map { it.nodeNum }),
        positions = positions,
        unplaced = route.relays.size - relays.size + route.unknownRelays,
    )
}
