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
package org.meshtastic.core.common.util

/**
 * MeshCore Catalunya's packet analyzer and the pages it has for one packet, known by the lower-case hex of its MeshCore
 * hash.
 */
object MeshCoreAnalyzer {
    const val BASE_URL = "https://analyzer.meshcore.cat"

    /** The route page's button that draws every path; it opens showing only the first one. */
    const val SHOW_ALL_ROUTES_SELECTOR = ".mc-rt-path-clear"

    /** The packet page's button that replays it hop by hop on the live map; no address does that. */
    const val REPLAY_SELECTOR = ".replay-live-btn"

    fun mapUrl(hash: String): String = "$BASE_URL/#/map?packet=$hash"

    fun packetUrl(hash: String): String = "$BASE_URL/#/packets/$hash"

    fun traceUrl(hash: String): String = "$BASE_URL/#/tools/trace/$hash"

    fun channelUrl(channel: String): String = "$BASE_URL/#/channels/${channel.percentEncoded()}"

    fun channelMessagesUrl(channel: String, limit: Int): String =
        "$BASE_URL/api/channels/${channel.percentEncoded()}/messages?limit=$limit"

    fun packetApiUrl(hash: String): String = "$BASE_URL/api/packets/$hash"

    private fun String.percentEncoded(): String = encodeToByteArray().joinToString("") { byte ->
        val char = byte.toInt().toChar()
        if (char in UNRESERVED) {
            char.toString()
        } else {
            "%" + (byte.toInt() and BYTE_MASK).toString(HEX_RADIX).uppercase().padStart(2, '0')
        }
    }

    private val UNRESERVED = (('a'..'z') + ('A'..'Z') + ('0'..'9') + listOf('-', '.', '_', '~')).toSet()
    private const val BYTE_MASK = 0xFF
    private const val HEX_RADIX = 16
}
