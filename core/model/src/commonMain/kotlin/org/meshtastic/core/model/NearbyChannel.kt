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

private const val PAYLOAD_GRP_TXT = 0x05
private val HASHTAG = Regex("(?<![\\w#])#[a-z0-9][a-z0-9-]{1,29}")

/** A channel heard on the air that the user does not have, and how many of its frames were heard. */
data class NearbyChannel(val channel: MeshCoreChannel, val heard: Int)

/**
 * The channels among [candidates] that open one of the heard [frames] and whose key is not in [ownKeys] nor its name in
 * [ignored]. Hashtags written in the messages that could be opened are tried too, since their key follows from the
 * name. A channel with a private key stays unknown: there is no way to tell its name.
 */
fun findNearbyChannels(
    frames: List<ByteString>,
    candidates: List<MeshCoreChannel>,
    ownKeys: Set<ByteString>,
    ignored: Set<String>,
): List<NearbyChannel> {
    val payloads =
        frames
            .mapNotNull { MeshCoreFrameParser.parse(it) }
            .filter { it.payloadType == PAYLOAD_GRP_TXT }
            .map { it.payload }
            .distinct()
    val mentioned =
        payloads
            .mapNotNull { decodeMeshCoreGroupText(it, candidates) }
            .flatMap { message -> HASHTAG.findAll(message.text.lowercase()).map { it.value }.toList() }
            .distinct()
            .map { MeshCoreChannel.hashtag(it) }
    return (candidates + mentioned)
        .distinctBy { it.key }
        .filter { it.key !in ownKeys && it.name !in ignored }
        .mapNotNull { channel ->
            val heard = payloads.count { decodeMeshCoreGroupText(it, listOf(channel)) != null }
            if (heard > 0) NearbyChannel(channel, heard) else null
        }
        .sortedByDescending { it.heard }
}
