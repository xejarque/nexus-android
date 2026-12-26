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

package org.meshtastic.core.data.phonechannel

import okio.ByteString
import okio.ByteString.Companion.toByteString
import org.meshtastic.core.model.DataPacket
import org.meshtastic.core.model.MeshtasticChannelCrypto
import org.meshtastic.core.model.NodeAddress
import org.meshtastic.core.model.PhoneChannel
import org.meshtastic.proto.Data
import org.meshtastic.proto.MeshPacket
import org.meshtastic.proto.PortNum

/** The text packets of a Meshtastic phone channel, encrypted and decrypted here instead of on the radio. */
internal object MeshtasticPhoneCodec {
    /** Encrypted lengths that firmware and relays give a meaning of their own, so a channel packet must avoid them. */
    private val RESERVED_SIZES = setOf(1, 3, 8, 11, 67, 70)

    /** An unknown varint field (15, value 0): two bytes every protobuf reader skips. */
    private val PADDING = byteArrayOf(0x78, 0x00)

    /** A LoRa frame holds 255 bytes, 16 of them the header. */
    private const val MAX_PAYLOAD = 233

    /** Null when the packet does not fit on air. [channel]'s key is its PSK as configured. */
    @Suppress("ReturnCount")
    fun encrypt(packet: DataPacket, channel: PhoneChannel, myNodeNum: Int, hopLimit: Int): MeshPacket? {
        // An empty PSK was never chosen as "no encryption" (that is "00"), so nothing goes out in clear for it.
        val psk = channel.keyHex.decodeHexOrNull()?.takeIf { it.size > 0 } ?: return null
        val data =
            Data.Builder()
                .also {
                    it.portnum = PortNum.fromValue(packet.dataType) ?: PortNum.UNKNOWN_APP
                    it.payload = packet.bytes ?: ByteString.EMPTY
                    it.reply_id = packet.replyId ?: 0
                    it.emoji = packet.emoji
                    // Not for MQTT: nobody asked the other side of a phone channel.
                    it.bitfield = 0
                }
                .build()
        val plain = padded(data.encode()).takeIf { it.size <= MAX_PAYLOAD } ?: return null
        return MeshPacket.Builder()
            .also {
                it.to = NodeAddress.NODENUM_BROADCAST
                it.id = packet.id
                it.channel = MeshtasticChannelCrypto.channelHash(channel.name, psk)
                it.hop_limit = hopLimit
                it.hop_start = hopLimit
                it.encrypted = MeshtasticChannelCrypto.crypt(psk, myNodeNum, packet.id, plain.toByteString())
            }
            .build()
    }

    private fun padded(encoded: ByteArray): ByteArray {
        var result = encoded
        while (result.size in RESERVED_SIZES) result += PADDING
        return result
    }

    /** [packet] decoded and filed under [channel]'s number; null when it is not a text of that channel. */
    @Suppress("ReturnCount")
    fun decrypt(packet: MeshPacket, channel: PhoneChannel): MeshPacket? {
        val psk = channel.keyHex.decodeHexOrNull() ?: return null
        val encrypted = packet.encrypted ?: return null
        if (packet.channel != MeshtasticChannelCrypto.channelHash(channel.name, psk)) return null
        val plain = MeshtasticChannelCrypto.crypt(psk, packet.from, packet.id, encrypted)
        // The hash is one byte, so another channel's packet can match: a wrong key leaves no readable text.
        val data = runCatching { Data.ADAPTER.decode(plain) }.getOrNull()?.takeIf(::isText) ?: return null
        return packet
            .newBuilder()
            .also {
                it.encrypted = null
                it.decoded = data
                it.channel = channel.number
            }
            .build()
    }

    private fun isText(data: Data): Boolean = data.portnum == PortNum.TEXT_MESSAGE_APP &&
        data.payload.size > 0 &&
        data.payload.utf8().encodeToByteArray().toByteString() == data.payload
}
