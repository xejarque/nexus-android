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

import okio.ByteString
import okio.ByteString.Companion.decodeHex
import okio.ByteString.Companion.toByteString

/**
 * A route to one MeshCore node typed by the user: the repeaters to cross, nearest to us first. An empty list means
 * "send straight to it".
 */
data class MeshCoreManualRoute(val hashes: List<ByteString>) {
    val hashSize: Int
        get() = hashes.firstOrNull()?.size ?: 1

    /** The route as MeshCore frames carry it. */
    fun toDirectRoute(): MeshCoreRoute.Direct {
        val path = hashes.fold(ByteArray(0)) { all, hash -> all + hash.toByteArray() }
        return MeshCoreRoute.Direct(((hashSize - 1) shl HASH_SIZE_SHIFT) or hashes.size, path.toByteString())
    }

    /** The hashes as the user types them, such as a1,b2. */
    fun text(): String = hashes.joinToString(",") { it.hex() }

    companion object {
        private const val HASH_SIZE_SHIFT = 6
        private const val MAX_HASH_SIZE = 3
        private const val MAX_HOPS = 63
        private const val MAX_PATH_BYTES = 64
        private const val HEX_PER_BYTE = 2
        private val SEPARATORS = Regex("[,;>→\\s-]+")
        private val HEX = Regex("[0-9a-fA-F]+")

        /**
         * Reads hashes separated by commas, spaces or arrows, all of 1, 2 or 3 bytes. Blank text is the route with no
         * repeaters. Null when the text is not such a path or is too long for a MeshCore frame.
         */
        @Suppress("ReturnCount")
        fun parse(text: String): MeshCoreManualRoute? {
            val words = text.split(SEPARATORS).filter { it.isNotEmpty() }
            val length = words.firstOrNull()?.length ?: return MeshCoreManualRoute(emptyList())
            if (length % HEX_PER_BYTE != 0 || length / HEX_PER_BYTE > MAX_HASH_SIZE) return null
            if (words.any { it.length != length || !HEX.matches(it) }) return null
            if (words.size > MAX_HOPS || words.size * length / HEX_PER_BYTE > MAX_PATH_BYTES) return null
            return MeshCoreManualRoute(words.map { it.decodeHex() })
        }
    }
}
