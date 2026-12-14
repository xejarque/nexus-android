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
package org.meshtastic.feature.messaging

import org.meshtastic.core.model.AckInfo
import org.meshtastic.core.model.Message
import org.meshtastic.core.model.MessageRoute
import org.meshtastic.core.model.MessageStatus
import org.meshtastic.core.model.Node
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MessageRoutesTest {

    @Test
    fun `reported routes win over what the message carries`() {
        val reported = listOf(MessageRoute(listOf("a1b2"), 1, snr = 5f, rssi = -80))

        assertEquals(reported, messageRoutes(received(hopsAway = 3), isMeshCore = true, reported, echo = null))
    }

    @Test
    fun `a received message gives the one route it arrived by`() {
        val routes = messageRoutes(received(hopsAway = 3), isMeshCore = false, emptyList(), echo = null)

        assertEquals(listOf(MessageRoute(listOf("2a"), 3, snr = 6.5f, rssi = -90)), routes)
    }

    @Test
    fun `our own message gives a route per ack heard from somewhere`() {
        val acks = listOf(AckInfo(relayNode = 0x0B, rssi = -70, snr = 2f, hopsUsed = 1), AckInfo())
        val mine = received(hopsAway = 0).copy(fromLocal = true, acks = acks)

        val routes = messageRoutes(mine, isMeshCore = false, emptyList(), echo = null)

        assertEquals(listOf(MessageRoute(listOf("0b"), 1, snr = 2f, rssi = -70)), routes)
    }

    @Test
    fun `only the sender of a received Meshtastic message can be traced`() {
        val message = received(hopsAway = 2)

        assertEquals(1, tracerouteTarget(message, isMeshCore = false))
        assertNull(tracerouteTarget(message, isMeshCore = true))
        assertNull(tracerouteTarget(message.copy(fromLocal = true), isMeshCore = false))
    }

    @Test
    fun `a sender the radio does not know is named by the text`() {
        assertEquals("Ana", senderName(received(hopsAway = 1).copy(text = "Ana: hola")))
        assertEquals("", senderName(received(hopsAway = 1)))
    }

    private fun received(hopsAway: Int) = Message(
        uuid = 1,
        receivedTime = 0,
        node = Node(num = 1),
        text = "hola",
        fromLocal = false,
        time = "",
        read = true,
        status = MessageStatus.DELIVERED,
        routingError = 0,
        packetId = 7,
        emojis = emptyList(),
        snr = 6.5f,
        rssi = -90,
        hopsAway = hopsAway,
        replyId = null,
        relayNode = 0x2A,
    )
}
