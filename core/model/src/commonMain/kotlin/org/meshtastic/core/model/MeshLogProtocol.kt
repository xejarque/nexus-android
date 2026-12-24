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

/** The companion translates messages into ordinary Packet records without the firmware's JenCore flags. */
fun MeshLog.isMeshCorePacket(nodes: Map<Int, Node>): Boolean {
    val packet = meshPacket
    val rawKind = parseRawTunnelChunk(packet?.encrypted)?.kind
    return when {
        jenCoreFlags != null -> true
        rawKind != null -> rawKind == RawTunnelKind.MESHCORE
        message_type == "JRAW" -> raw_message.startsWith("JRAW MESHCORE ")
        message_type != "Packet" || packet == null -> false
        else -> listOf(packet.from, packet.to).any { nodes[it]?.meshProfile == MeshProfile.MESHCORE }
    }
}
