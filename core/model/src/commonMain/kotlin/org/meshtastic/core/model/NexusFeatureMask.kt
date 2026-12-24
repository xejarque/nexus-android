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

private const val OPAQUE_BIT = 1L shl 0
private const val RAW_TUNNEL_BIT = 1L shl 4
private const val HEX_RADIX = 16

// The status (`JT FEATURES: 0x...`) or a change (`... (mask=0x...)`); OxiMesh tags its replies `OM`.
private val FEATURE_MASK = Regex("""(?:JT|OM|MESHTACORE) FEATURES:\s*(?:0x|.*\(mask=0x)([0-9A-Fa-f]{1,16})\b""")

/** The feature mask a Nexus firmware reported about itself. */
data class NexusFeatureMask(val mask: Long) {
    /** Forwards packets it cannot decrypt to the phone. */
    val forwardsOpaque: Boolean
        get() = mask and OPAQUE_BIT != 0L

    /** Passes raw MeshCore frames to and from the phone. */
    val rawTunnel: Boolean
        get() = mask and RAW_TUNNEL_BIT != 0L

    companion object {
        /** Null when [reply] is no `FEATURES` reply. */
        fun parse(reply: String): NexusFeatureMask? =
            FEATURE_MASK.find(reply)?.groupValues?.get(1)?.toULongOrNull(HEX_RADIX)?.let {
                NexusFeatureMask(it.toLong())
            }
    }
}
