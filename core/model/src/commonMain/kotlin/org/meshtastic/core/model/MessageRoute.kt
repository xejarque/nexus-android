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

/** One way a message reached this radio, or one repeat of our own that came back to it. */
data class MessageRoute(
    /** The repeaters known, oldest first, as hex: MeshCore path hashes, or the one Meshtastic relay byte. */
    val relays: List<String>,
    /** Repeaters crossed: more than [relays] when only some are known, [UNKNOWN_HOPS] when the radio did not say. */
    val hopCount: Int,
    /** How this radio heard it, from the last repeater; null when not measured. */
    val snr: Float?,
    val rssi: Int?,
) {
    /** Repeaters crossed that are not named in [relays]; they are the oldest ones. */
    val unknownRelays: Int
        get() = (hopCount - relays.size).coerceAtLeast(0)

    companion object {
        const val UNKNOWN_HOPS = -1
    }
}
