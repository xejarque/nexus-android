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
package org.meshtastic.core.network.radio

import okio.ByteString.Companion.encodeUtf8
import org.meshtastic.core.common.util.crc32
import org.meshtastic.core.model.NodeAddress
import org.meshtastic.proto.User

/**
 * Someone heard on a channel whom the radio holds no contact for. The name written in front of the text is all there
 * is, so they get a node of their own that cannot be written to. It names their texts and stays off the node list.
 */
internal data class MeshCoreChannelSender(val name: String, val isMeshtastic: Boolean) {
    val num: Int = MESHCORE_NODE_PREFIX or (name.encodeUtf8().crc32().toInt() and NODE_HASH_MASK)

    fun user(): User = User.Builder()
        .also {
            it.id = NodeAddress.numToDefaultId(num)
            it.long_name = if (isMeshtastic) name else "$name (MC)"
            it.short_name = name.take(SHORT_NAME_LENGTH)
            it.is_unmessagable = true
        }
        .build()

    companion object {
        /** Null when [name] cannot be a node name, so the words before the colon were part of the message. */
        fun named(name: String, isMeshtastic: Boolean): MeshCoreChannelSender? = name
            .takeIf { it.isNotBlank() && it.encodeUtf8().size <= MAX_NAME_BYTES }
            ?.let { MeshCoreChannelSender(it, isMeshtastic) }

        private const val MAX_NAME_BYTES = 32
        private const val SHORT_NAME_LENGTH = 4
        private const val MESHCORE_NODE_PREFIX = 0x4D000000
        private const val NODE_HASH_MASK = 0x00FFFFFF
    }
}
