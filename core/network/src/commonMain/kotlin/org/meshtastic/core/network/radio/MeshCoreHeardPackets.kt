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

import okio.Buffer
import okio.ByteString
import org.meshtastic.core.common.util.nowMillis
import org.meshtastic.core.model.MeshCoreChannel
import org.meshtastic.core.model.MeshCoreCompanionPayload
import org.meshtastic.core.model.MeshCoreFrameInfo
import org.meshtastic.core.model.MeshCorePayload
import org.meshtastic.core.model.MeshCoreRouteReport
import org.meshtastic.core.model.decodeMeshCoreGroupText

/** One radio packet as `LOG_RX_DATA` reports it: the frame, path included, and how well it came in. */
internal data class HeardPacket(val frame: MeshCoreFrameInfo, val snr: Float, val rssi: Int)

/** Whether a heard packet carries one particular text. */
internal typealias TextCarrier = (HeardPacket) -> Boolean

/** The route one heard copy of the text [packetId] came by. */
internal data class HeardRoute(val packetId: Int, val copy: HeardPacket) {
    fun report(): ByteString = with(copy.frame) {
        val path = pathHashes.fold(Buffer()) { buffer, hash -> buffer.write(hash) }.readByteString()
        MeshCoreRouteReport.encode(packetId, routeType, pathHashSize, path, copy.snr, copy.rssi)
    }
}

/**
 * Finds every route a text came by. Companion text frames only count the hops, but the radio also logs each packet it
 * hears, path included; the copies of one packet share their payload, whichever way they came.
 */
internal class MeshCoreHeardPackets(private val now: () -> Long = { nowMillis }) {
    /** A sent text none of whose repeats has been heard yet. */
    private class Awaited(val carries: TextCarrier, val sentAt: Long)

    private val recent = ArrayDeque<HeardPacket>()
    private val followed = LinkedHashMap<ByteString, Int>()
    private val awaited = LinkedHashMap<Int, Awaited>()

    /** Keeps [packet]; returns its route when it is a copy of a followed text. */
    fun heard(packet: HeardPacket): HeardRoute? = // A direct-routed packet only holds the hops it still has to make.
        if (packet.frame.routeType in FLOOD_ROUTES) keep(packet) else null

    private fun keep(packet: HeardPacket): HeardRoute? {
        recent.addLast(packet)
        if (recent.size > RECENT_LIMIT) recent.removeFirst()
        val packetId = followed[packet.frame.payload] ?: firstCopyOfSent(packet)
        return packetId?.let { HeardRoute(it, packet) }
    }

    /** Follows the received text [packetId]; returns the routes of the copies heard before the radio handed it over. */
    fun followReceived(packetId: Int, carries: TextCarrier): List<HeardRoute> {
        val first = recent.firstOrNull { it.frame.payload !in followed && carries(it) } ?: return emptyList()
        follow(first.frame.payload, packetId)
        return recent.filter { it.frame.payload == first.frame.payload }.map { HeardRoute(packetId, it) }
    }

    /** Follows the sent text [packetId]: its routes are the repeats heard from now on. */
    fun followSent(packetId: Int, carries: TextCarrier) {
        awaited[packetId] = Awaited(carries, now())
        awaited.dropEldestBeyond(FOLLOWED_LIMIT)
    }

    fun clear() {
        recent.clear()
        followed.clear()
        awaited.clear()
    }

    /**
     * Direct messages between the same two nodes look alike, so a copy is taken to be of the newest one and the older
     * ones are given up: a route on the wrong message is worse than none. Repeats come within seconds, so a text stops
     * being awaited soon after.
     */
    private fun firstCopyOfSent(packet: HeardPacket): Int? {
        val oldest = now() - AWAIT_MILLIS
        awaited.values.removeAll { it.sentAt < oldest }
        val alike = awaited.filterValues { it.carries(packet) }.keys.toList()
        val packetId = alike.lastOrNull() ?: return null
        alike.forEach(awaited::remove)
        follow(packet.frame.payload, packetId)
        return packetId
    }

    private fun follow(payload: ByteString, packetId: Int) {
        followed[payload] = packetId
        followed.dropEldestBeyond(FOLLOWED_LIMIT)
    }

    private fun <K> LinkedHashMap<K, *>.dropEldestBeyond(limit: Int) {
        if (size > limit) remove(keys.first())
    }

    private companion object {
        const val RECENT_LIMIT = 64
        const val FOLLOWED_LIMIT = 32
        const val AWAIT_MILLIS = 30_000L
        val FLOOD_ROUTES = setOf(0, 1) // Transport flood and flood.
    }
}

/** A channel message is recognised by opening it: same sender clock and same text. */
internal fun channelTextCarrier(channel: MeshCoreChannel, timestamp: Int, body: String): TextCarrier = { heard ->
    heard.frame.payloadType == MeshCoreCompanionPayload.GRP_TXT &&
        decodeMeshCoreGroupText(heard.frame.payload, listOf(channel))?.let { opened ->
            opened.timestamp.toInt() == timestamp &&
                listOfNotNull(opened.sender, opened.text).joinToString(": ") == body
        } == true
}

/** A direct message cannot be opened here; its ends are named by the first byte of their public keys. */
internal fun directTextCarrier(from: Byte, to: Byte): TextCarrier = { heard ->
    heard.frame.payloadType == MeshCorePayload.TXT_MSG &&
        heard.frame.senderHash?.get(0) == from &&
        heard.frame.destinationHash?.get(0) == to
}
