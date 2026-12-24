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

package org.meshtastic.core.model

import okio.Buffer
import okio.ByteString
import okio.ByteString.Companion.encodeUtf8
import okio.ByteString.Companion.toByteString

/**
 * A Meshtastic channel's cryptography as the firmware does it (`Channels.cpp`, `CryptoEngine.cpp`), for the channels
 * the phone keeps because the radio has no slot left for them.
 */
object MeshtasticChannelCrypto {
    private val DEFAULT_PSK =
        byteArrayOf(
            0xd4.toByte(),
            0xf1.toByte(),
            0xbb.toByte(),
            0x3a,
            0x20,
            0x29,
            0x07,
            0x59,
            0xf0.toByte(),
            0xbc.toByte(),
            0xff.toByte(),
            0xab.toByte(),
            0xcf.toByte(),
            0x4e,
            0x69,
            0x01,
        )
    private const val AES128_SIZE = 16
    private const val AES256_SIZE = 32

    /**
     * The key the firmware really uses for `psk`: empty for no encryption, the default key (or a neighbour of it) for a
     * one byte index, and short keys padded with zeros.
     */
    fun expandedKey(psk: ByteString): ByteString = when {
        psk.size == 0 -> ByteString.EMPTY
        psk.size == 1 -> indexedKey(psk[0].toInt() and 0xFF)
        psk.size <= AES128_SIZE -> psk.toByteArray().copyOf(AES128_SIZE).toByteString()
        else -> psk.toByteArray().copyOf(AES256_SIZE).toByteString()
    }

    private fun indexedKey(index: Int): ByteString = if (index == 0) {
        ByteString.EMPTY
    } else {
        DEFAULT_PSK.copyOf().also { it[it.lastIndex] = (it.last() + index - 1).toByte() }.toByteString()
    }

    /** The one byte that tags a channel's packets on air. */
    fun channelHash(name: String, psk: ByteString): Int = xor(name.encodeUtf8()) xor xor(expandedKey(psk))

    private fun xor(bytes: ByteString): Int =
        bytes.toByteArray().fold(0) { acc, byte -> acc xor (byte.toInt() and 0xFF) }

    /** Packet id (8 bytes) and sender (4 bytes), little endian; the last four bytes are CTR's block counter. */
    fun nonce(fromNode: Int, packetId: Int): ByteArray =
        Buffer().writeLongLe(packetId.toLong() and 0xFFFFFFFFL).writeIntLe(fromNode).writeIntLe(0).readByteArray()

    /** Encrypts or decrypts a packet payload; CTR does both the same way. */
    fun crypt(psk: ByteString, fromNode: Int, packetId: Int, payload: ByteString): ByteString {
        val key = expandedKey(psk)
        if (key.size == 0) return payload
        return requireNotNull(Aes.ctr(key.toByteArray(), nonce(fromNode, packetId), payload.toByteArray()))
            .toByteString()
    }
}
