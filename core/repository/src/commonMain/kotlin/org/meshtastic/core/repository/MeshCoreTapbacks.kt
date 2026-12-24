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
package org.meshtastic.core.repository

import org.meshtastic.core.model.DataPacket

/** What a received MeshCore text turned out to be. */
sealed interface ReadTapback {
    data class Reaction(val emoji: String, val targetPacketId: Int) : ReadTapback

    data class Reply(val targetPacketId: Int) : ReadTapback
}

/** Replies and reactions in MeshCore conversations, carried in the message text so other apps understand them. */
interface MeshCoreTapbacks {
    /** The text to send for [emoji] on message [replyId]; null when [contactKey] is not a MeshCore conversation. */
    suspend fun reactionText(emoji: String, replyId: Int, contactKey: String): String?

    /** [text] as a reply to message [replyId]; unchanged outside MeshCore or when the mention would not fit. */
    suspend fun replyText(text: String, replyId: Int, contactKey: String): String

    /** What the received [packet] points at; null for an ordinary message or one whose target is not stored. */
    suspend fun read(packet: DataPacket, contactKey: String): ReadTapback?

    /** For radios and tests that have no MeshCore side. */
    object None : MeshCoreTapbacks {
        override suspend fun reactionText(emoji: String, replyId: Int, contactKey: String): String? = null

        override suspend fun replyText(text: String, replyId: Int, contactKey: String): String = text

        override suspend fun read(packet: DataPacket, contactKey: String): ReadTapback? = null
    }
}
