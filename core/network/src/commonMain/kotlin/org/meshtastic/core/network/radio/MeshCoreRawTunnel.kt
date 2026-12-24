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
@file:Suppress("MagicNumber")

package org.meshtastic.core.network.radio

import okio.ByteString
import okio.ByteString.Companion.toByteString
import org.meshtastic.core.model.NodeAddress
import org.meshtastic.core.model.RawTunnelKind
import org.meshtastic.core.model.encodeRawTunnelChunks
import org.meshtastic.core.model.parseRawTunnelChunk
import org.meshtastic.proto.MeshPacket

/**
 * Makes a companion radio look like one with the Nexus raw tunnel: the packets it logs (`LOG_RX_DATA`) become tunnel
 * packets of our own node, and tunnel packets the app sends become `CMD_SEND_RAW_PACKET`.
 */
internal class MeshCoreRawTunnel {
    private var sequence = 0
    private var firstHalf: ByteString? = null
    private var firstHalfSequence = 0

    /** The tunnel packets for one `LOG_RX_DATA` frame, from [ownNum] to everyone. */
    fun heard(logFrame: ByteArray, ownNum: Int, rxTime: Int): List<MeshPacket> {
        if (logFrame.size <= LOG_PACKET_AT) return emptyList()
        sequence = sequence % MAX_SEQUENCE + 1
        val frame = logFrame.toByteString(LOG_PACKET_AT, logFrame.size - LOG_PACKET_AT)
        return encodeRawTunnelChunks(RawTunnelKind.MESHCORE, sequence, frame).map { chunk ->
            MeshPacket.Builder()
                .also {
                    it.from = ownNum
                    it.to = NodeAddress.NODENUM_BROADCAST
                    it.rx_time = rxTime
                    it.rx_snr = logFrame[1] / 4f
                    // The byte wraps below -128 dBm, and a received signal is never positive.
                    it.rx_rssi = logFrame[2].toInt().let { raw -> if (raw > 0) raw - 256 else raw }
                    it.encrypted = chunk
                }
                .build()
        }
    }

    /**
     * The command that puts a tunnel packet's frame on air: null while the frame is incomplete, and when it is longer
     * than the radio takes.
     */
    @Suppress("ReturnCount")
    fun command(encrypted: ByteString): ByteArray? {
        val chunk = parseRawTunnelChunk(encrypted)?.takeIf { it.kind == RawTunnelKind.MESHCORE } ?: return null
        if (chunk.count == 1) return sendRawPacket(chunk.bytes)
        if (chunk.index == 0) {
            firstHalf = chunk.bytes
            firstHalfSequence = chunk.sequence
            return null
        }
        val head = firstHalf?.takeIf { chunk.sequence == firstHalfSequence } ?: return null
        firstHalf = null
        return sendRawPacket((head.toByteArray() + chunk.bytes.toByteArray()).toByteString())
    }

    private fun sendRawPacket(frame: ByteString): ByteArray? = frame
        .takeIf { it.size in MIN_PACKET_BYTES..MAX_PACKET_BYTES }
        ?.let { byteArrayOf(SEND_RAW_PACKET, PRIORITY) + it.toByteArray() }

    companion object {
        const val SEND_RAW_PACKET: Byte = 0x41

        /** The priority MeshCore gives the packets it originates. */
        private const val PRIORITY: Byte = 1

        /** The radio's frame is 176 bytes, the command and priority included. */
        const val MAX_PACKET_BYTES = 174
        private const val MIN_PACKET_BYTES = 2
        private const val LOG_PACKET_AT = 3
        private const val MAX_SEQUENCE = 255
    }
}
