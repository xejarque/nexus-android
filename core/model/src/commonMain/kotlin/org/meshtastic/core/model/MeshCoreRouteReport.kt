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
@file:Suppress("MagicNumber", "ReturnCount")

package org.meshtastic.core.model

import okio.Buffer
import okio.ByteString
import okio.ByteString.Companion.encodeUtf8
import org.meshtastic.core.model.util.measuredSnr

/**
 * One route one of our texts was heard by, carried in a private-port packet of our own node: "MCRT", version, packet id
 * (LE), route type, hash size, hop count, SNR in quarter dB, RSSI (LE) and the path. Meshtacore sends it, and the app
 * writes the same for a radio that only logs what it hears.
 */
data class MeshCoreRouteReport(val packetId: Int, val route: MessageRoute) {
    companion object {
        private val MAGIC = "MCRT".encodeUtf8()
        private const val VERSION = 1
        private const val VERSION_AT = 4
        private const val PACKET_ID_AT = 5
        private const val HASH_SIZE_AT = 10
        private const val HOP_COUNT_AT = 11
        private const val SNR_AT = 12
        private const val RSSI_AT = 13
        private const val PATH_AT = 15
        private const val MAX_HASH_SIZE = 3
        private const val SNR_STEPS_PER_DB = 4f

        fun encode(packetId: Int, routeType: Int, hashSize: Int, path: ByteString, snr: Float, rssi: Int): ByteString =
            Buffer()
                .write(MAGIC)
                .writeByte(VERSION)
                .writeIntLe(packetId)
                .writeByte(routeType)
                .writeByte(hashSize)
                .writeByte(path.size / hashSize)
                .writeByte((snr * SNR_STEPS_PER_DB).toInt())
                .writeShortLe(rssi)
                .write(path)
                .readByteString()

        /** Null for any other private-port traffic, such as the radio's games. */
        fun parse(payload: ByteString): MeshCoreRouteReport? {
            if (payload.size < PATH_AT || !payload.startsWith(MAGIC) || payload.byte(VERSION_AT) != VERSION) return null
            val hashSize = payload.byte(HASH_SIZE_AT)
            val hopCount = payload.byte(HOP_COUNT_AT)
            if (hashSize !in 1..MAX_HASH_SIZE || payload.size != PATH_AT + hopCount * hashSize) return null

            val packetId = (0..3).fold(0) { id, index -> id or (payload.byte(PACKET_ID_AT + index) shl (index * 8)) }
            val relays =
                (0 until hopCount).map { hop ->
                    val start = PATH_AT + hop * hashSize
                    payload.substring(start, start + hashSize).hex()
                }
            // A radio that measured nothing leaves both at zero.
            val rssi = (payload.byte(RSSI_AT) or (payload.byte(RSSI_AT + 1) shl 8)).toShort().toInt().takeIf { it != 0 }
            val snr = measuredSnr(payload[SNR_AT] / SNR_STEPS_PER_DB, rssi)
            return MeshCoreRouteReport(packetId, MessageRoute(relays, hopCount, snr, rssi))
        }

        private fun ByteString.byte(index: Int): Int = this[index].toInt() and 0xFF
    }
}
