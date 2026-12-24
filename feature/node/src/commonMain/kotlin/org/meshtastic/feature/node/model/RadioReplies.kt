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
package org.meshtastic.feature.node.model

import org.meshtastic.core.model.Message

/**
 * The replies to the command sent as [packetId]: what our own radio wrote after it on that conversation, up to the next
 * command. A reply that quotes the command counts wherever it lands.
 */
fun radioReplies(messages: List<Message>, packetId: Int, ourNodeNum: Int?): List<Message> {
    val inOrder = messages.sortedBy { it.receivedTime }
    val command = inOrder.firstOrNull { it.packetId == packetId } ?: return emptyList()
    val later = inOrder.filter { it.uuid != command.uuid && it.receivedTime >= command.receivedTime }
    val nextCommandAt = later.firstOrNull { it.text.startsWith("/") }?.receivedTime ?: Long.MAX_VALUE
    return inOrder.filter { reply ->
        val isOurs = reply.node.num == ourNodeNum && !reply.text.startsWith("/")
        val followsIt = reply in later && reply.receivedTime < nextCommandAt
        isOurs && (reply.replyId == packetId || followsIt)
    }
}
