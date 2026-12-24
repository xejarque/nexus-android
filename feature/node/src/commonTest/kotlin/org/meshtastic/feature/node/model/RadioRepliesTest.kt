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
import org.meshtastic.core.model.MessageStatus
import org.meshtastic.core.model.Node
import kotlin.test.Test
import kotlin.test.assertEquals

private const val OURS = 1

class RadioRepliesTest {

    private fun message(id: Int, text: String, from: Int = OURS, replyId: Int? = null) = Message(
        uuid = id.toLong(),
        receivedTime = id.toLong(),
        node = Node(num = from),
        text = text,
        fromLocal = from == OURS,
        time = "",
        read = true,
        status = MessageStatus.RECEIVED,
        routingError = 0,
        packetId = id,
        emojis = emptyList(),
        snr = 0f,
        rssi = 0,
        hopsAway = 0,
        replyId = replyId,
    )

    private fun replies(vararg messages: Message) = radioReplies(messages.toList(), 10, OURS).map { it.text }

    @Test
    fun `our radio's messages after the command are its replies`() {
        val found = replies(message(9, "earlier"), message(10, "/mtcl STATUS"), message(11, "P1"), message(12, "P2"))

        assertEquals(listOf("P1", "P2"), found)
    }

    @Test
    fun `other nodes and the next command's answers are left out`() {
        val found =
            replies(
                message(10, "/mtcl STATUS"),
                message(11, "hello", from = 2),
                message(12, "mine"),
                message(13, "/mtcl FW"),
                message(14, "other"),
            )

        assertEquals(listOf("mine"), found)
    }

    @Test
    fun `a reply that quotes the command counts after another one was sent`() {
        val found = replies(message(10, "/mtcl A"), message(11, "/mtcl B"), message(12, "late", replyId = 10))

        assertEquals(listOf("late"), found)
    }
}
