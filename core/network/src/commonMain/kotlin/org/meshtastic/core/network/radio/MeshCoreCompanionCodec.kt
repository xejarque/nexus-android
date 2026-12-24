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
import okio.ByteString.Companion.encodeUtf8
import okio.ByteString.Companion.toByteString
import org.meshtastic.core.model.MeshCoreFrameParser

/** The BLE Companion frames implemented by ZephtaCore's CompanionProtocol.h and CompanionMesh.cpp. */
@Suppress("MagicNumber", "TooManyFunctions")
internal object MeshCoreCompanionCodec {
    const val OK = 0x00
    const val ERROR = 0x01
    const val CONTACT_START = 0x02
    const val CONTACT = 0x03
    const val CONTACT_END = 0x04
    const val SELF_INFO = 0x05
    const val SENT = 0x06
    const val DEVICE_TIME = 0x09
    const val NO_MORE_MESSAGES = 0x0A
    const val DEVICE_INFO = 0x0D
    const val DIRECT_TEXT = 0x10
    const val CHANNEL_TEXT = 0x11
    const val CHANNEL_INFO = 0x12
    const val CHANNEL_DATA = 0x1B
    const val CLI_REPLY = 0x1D
    const val ADVERT = 0x80
    const val SEND_CONFIRMED = 0x82
    const val MESSAGE_WAITING = 0x83
    const val LOG_RX_DATA = 0x88
    const val NEW_ADVERT = 0x8A
    const val CONTACT_DELETED = 0x8F

    const val GET_CONTACTS = 0x04
    const val GET_DEVICE_TIME = 0x05
    const val SYNC_NEXT_MESSAGE = 0x0A
    const val RUN_CLI_COMMAND = 0x42

    /** ZephtaCore's MAX_FRAME_SIZE: the command byte and the line share one frame. */
    const val MAX_CLI_LINE_BYTES = 175
    const val MAX_TEXT_BYTES = 160
    const val KEY_PREFIX_SIZE = 6
    private const val PUBLIC_KEY_SIZE = 32
    private const val LOG_PACKET_AT = 3
    private const val NAME_SIZE = 32
    private const val SECRET_SIZE = 16
    private const val PATH_SIZE = 64
    private const val CHAT = 1
    const val REPEATER = 2

    class Peer(
        val key: ByteString,
        val type: Int,
        val name: String,
        val advertisedAt: Int,
        val latitude: Int,
        val longitude: Int,
    ) {
        val canChat
            get() = type == CHAT

        val isMeshtastic
            get() = name.endsWith(" (MT)") || name.startsWith("MT:")
    }

    class Group(val index: Int, val name: String, val secret: ByteString) {
        val isMeshtastic: Boolean
            get() = name.startsWith("#mt-") && secret == Buffer().writeUtf8(name).sha256().substring(0, SECRET_SIZE)
    }

    class Text(
        val senderPrefix: ByteString?,
        val channel: Int,
        val timestamp: Int,
        val snr: Float,
        val hops: Int?,
        val body: String,
    )

    class Device(val channelCount: Int, val firmwareVersion: String)

    fun queryDevice(): ByteArray = byteArrayOf(0x16, 3) // V3 text frames supply SNR and reserved bytes.

    fun startApp(): ByteArray = Buffer().writeByte(0x01).write(ByteArray(7)).writeUtf8("Nexus").readByteArray()

    fun getChannel(index: Int): ByteArray = byteArrayOf(0x1F, index.toByte())

    /** Writes a slot; an empty name with a zero key frees it. */
    fun setChannel(index: Int, name: String, secret: ByteString): ByteArray {
        val nameBytes = name.encodeUtf8()
        require(nameBytes.size < NAME_SIZE) { "MeshCore channel name too long" }
        require(secret.size == SECRET_SIZE) { "MeshCore Companion channels take a 16 byte key" }
        return Buffer()
            .writeByte(0x20)
            .writeByte(index)
            .write(nameBytes)
            .write(ByteArray(NAME_SIZE - nameBytes.size))
            .write(secret)
            .readByteArray()
    }

    /** A CLI line behind a two digit `NN|` tag, which the firmware echoes at the start of its reply. */
    fun runCli(tag: Int, line: String): ByteArray =
        Buffer().writeByte(RUN_CLI_COMMAND).writeUtf8(cliTag(tag)).writeUtf8(line).readByteArray()

    /** The text of a `CLI_REPLY` to the command sent with [tag]; null when the frame answers another one. */
    fun cliReply(frame: ByteArray, tag: Int): String? {
        val text = frame.decodeToString(1, frame.size).substringBefore('\u0000')
        return text.takeIf { it.startsWith(cliTag(tag)) }?.removePrefix(cliTag(tag))
    }

    private fun cliTag(tag: Int) = "${tag % 100}".padStart(2, '0') + "|"

    fun getContact(key: ByteString): ByteArray = Buffer().writeByte(0x1E).write(key).readByteArray()

    fun sendText(peer: Peer, timestamp: Int, body: ByteString): ByteArray = Buffer()
        .writeByte(0x02)
        .writeByte(0) // Plain text
        .writeByte(0) // First attempt
        .writeIntLe(timestamp)
        .write(peer.key.substring(0, KEY_PREFIX_SIZE))
        .write(body)
        .readByteArray()

    fun sendText(group: Group, timestamp: Int, body: ByteString): ByteArray =
        Buffer().writeByte(0x03).writeByte(0).writeByte(group.index).writeIntLe(timestamp).write(body).readByteArray()

    fun device(frame: ByteArray): Device {
        require(frame.size >= 4) { "Short MeshCore DeviceInfo" }
        val version = if (frame.size >= 80) frame.decodeToString(60, 80).substringBefore('\u0000') else ""
        return Device(frame[3].toInt() and 0xFF, version)
    }

    fun selfInfo(frame: ByteArray): Peer {
        require(frame.size >= 58) { "Short MeshCore SelfInfo" }
        val buffer = Buffer().write(frame).apply { skip(4) }
        val key = buffer.readByteString(PUBLIC_KEY_SIZE.toLong())
        val latitude = buffer.readIntLe()
        val longitude = buffer.readIntLe()
        buffer.skip(14)
        return Peer(key, CHAT, buffer.readUtf8().substringBefore('\u0000'), 0, latitude, longitude)
    }

    fun contact(frame: ByteArray): Peer {
        require(frame.size >= 1 + PUBLIC_KEY_SIZE + 3 + PATH_SIZE + NAME_SIZE + 16) { "Short MeshCore contact" }
        val buffer = Buffer().write(frame).apply { skip(1) }
        val key = buffer.readByteString(PUBLIC_KEY_SIZE.toLong())
        val type = buffer.readByte().toInt() and 0xFF
        buffer.skip(2L + PATH_SIZE)
        val name = buffer.readUtf8(NAME_SIZE.toLong()).substringBefore('\u0000')
        return Peer(key, type, name, buffer.readIntLe(), buffer.readIntLe(), buffer.readIntLe())
    }

    fun channel(frame: ByteArray): Group {
        require(frame.size >= 2 + NAME_SIZE + SECRET_SIZE) { "Short MeshCore channel" }
        val buffer = Buffer().write(frame).apply { skip(1) }
        val index = buffer.readByte().toInt() and 0xFF
        val name = buffer.readUtf8(NAME_SIZE.toLong()).substringBefore('\u0000')
        return Group(index, name, buffer.readByteString(SECRET_SIZE.toLong()))
    }

    fun text(frame: ByteArray): Text? {
        val direct = frame[0].toInt() == DIRECT_TEXT
        val addressSize = if (direct) KEY_PREFIX_SIZE else 1
        require(frame.size >= 10 + addressSize) { "Short MeshCore text" }
        val buffer = Buffer().write(frame).apply { skip(1) }
        val snr = buffer.readByte() / 4f
        buffer.skip(2)
        val prefix = if (direct) buffer.readByteString(KEY_PREFIX_SIZE.toLong()) else null
        val channel = if (direct) 0 else buffer.readByte().toInt() and 0xFF
        val hops = (buffer.readByte().toInt() and 0xFF).takeUnless { it >= 0xFE }?.and(0x3F)
        val type = buffer.readByte().toInt()
        val timestamp = buffer.readIntLe()
        val body =
            when (type) {
                0 -> buffer.readUtf8()
                2 -> if (buffer.size >= 4) buffer.apply { skip(4) }.readUtf8() else null
                else -> null
            }
        return body?.let { Text(prefix, channel, timestamp, snr, hops, it.substringBefore('\u0000')) }
    }

    /** `LOG_RX_DATA`: SNR in quarter dB, RSSI as a signed byte, then the packet as it came off the air. */
    fun heard(frame: ByteArray): HeardPacket? {
        val info =
            frame
                .takeIf { it.size > LOG_PACKET_AT }
                ?.let { MeshCoreFrameParser.parse(it.toByteString(LOG_PACKET_AT, it.size - LOG_PACKET_AT)) }
        return info?.let {
            // The byte wraps below -128 dBm, and a received signal is never positive.
            val rssi = frame[2].toInt().let { raw -> if (raw > 0) raw - 256 else raw }
            HeardPacket(it, frame[1] / 4f, rssi)
        }
    }

    fun ackCode(frame: ByteArray, offset: Int): Int {
        require(frame.size >= offset + 4) { "Short MeshCore acknowledgment" }
        return Buffer().write(frame).apply { skip(offset.toLong()) }.readIntLe()
    }

    fun contactKey(frame: ByteArray): ByteString? = if (frame.size >= 1 + PUBLIC_KEY_SIZE) {
        frame.toByteString(1, PUBLIC_KEY_SIZE)
    } else {
        null
    }
}
