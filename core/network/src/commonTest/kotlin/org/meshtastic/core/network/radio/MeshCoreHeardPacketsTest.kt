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
import okio.ByteString.Companion.toByteString
import org.meshtastic.core.model.MeshCoreChannel
import org.meshtastic.core.model.MeshCoreCipher
import org.meshtastic.core.model.MeshCoreRouteReport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MeshCoreHeardPacketsTest {
    private val channel = MeshCoreChannel.hashtag("#test")
    private val carrier = channelTextCarrier(channel, TIMESTAMP, "Ana: hola")
    private val packets = MeshCoreHeardPackets()

    @Test
    fun `every copy heard before the text arrives is a route of it`() {
        packets.heard(groupText("Ana: hola", 0x11))
        packets.heard(groupText("Ana: adiós", 0x22))
        packets.heard(groupText("Ana: hola", 0x33, 0x44))

        val routes = packets.followReceived(PACKET_ID, carrier)

        assertEquals(listOf(listOf("11"), listOf("33", "44")), routes.map { it.relays() })
    }

    @Test
    fun `a copy heard after the text arrives is reported as it comes`() {
        packets.heard(groupText("Ana: hola", 0x11))
        packets.followReceived(PACKET_ID, carrier)

        val later = packets.heard(groupText("Ana: hola", 0x55))

        assertEquals(listOf("55"), later?.relays())
    }

    @Test
    fun `the repeats of a sent text are its routes`() {
        packets.followSent(PACKET_ID, carrier)

        assertNull(packets.heard(groupText("Ana: otra", 0x11)))
        assertEquals(PACKET_ID, packets.heard(groupText("Ana: hola", 0x22))?.packetId)
        assertEquals(PACKET_ID, packets.heard(groupText("Ana: hola", 0x33))?.packetId)
    }

    @Test
    fun `a direct-routed copy does not tell the way it came`() {
        packets.followSent(PACKET_ID, carrier)

        assertNull(packets.heard(groupText("Ana: hola", 0x11, route = DIRECT_ROUTE)))
    }

    @Test
    fun `a repeat between the same two ends belongs to the newest direct text`() {
        val direct = directTextCarrier(FROM, TO)
        packets.followSent(PACKET_ID, direct)
        packets.followSent(PACKET_ID + 1, direct)

        assertEquals(PACKET_ID + 1, packets.heard(directText(0x11, body = 1))?.packetId)
        // The older one is given up: a later packet between those ends is not its repeat.
        assertNull(packets.heard(directText(0x22, body = 2)))
    }

    @Test
    fun `a sent text stops being awaited`() {
        var clock = 0L
        val timed = MeshCoreHeardPackets { clock }
        timed.followSent(PACKET_ID, carrier)

        clock = 60_000L

        assertNull(timed.heard(groupText("Ana: hola", 0x11)))
    }

    private fun directText(relay: Int, body: Int): HeardPacket {
        val header = byteArrayOf(((TXT_MSG shl 2) or FLOOD_ROUTE).toByte(), 1, relay.toByte(), TO, FROM)
        val push = byteArrayOf(0x88.toByte(), 20, -90) + header + ByteArray(SEALED_SIZE) { body.toByte() }
        return checkNotNull(MeshCoreCompanionCodec.heard(push))
    }

    @Test
    fun `the logged frame keeps a signal weaker than the byte can hold`() {
        val push = byteArrayOf(0x88.toByte(), -31, 126) + rawGroupText("Ana: hola", byteArrayOf(0x11), FLOOD_ROUTE)

        val heard = MeshCoreCompanionCodec.heard(push)

        assertEquals(-130, heard?.rssi)
        assertEquals(-7.75f, heard?.snr)
    }

    private fun HeardRoute.relays() = MeshCoreRouteReport.parse(report())?.route?.relays

    private fun groupText(body: String, vararg path: Int, route: Int = FLOOD_ROUTE): HeardPacket {
        val raw = rawGroupText(body, ByteArray(path.size) { path[it].toByte() }, route)
        val push = byteArrayOf(0x88.toByte(), 20, -90) + raw
        return checkNotNull(MeshCoreCompanionCodec.heard(push))
    }

    private fun rawGroupText(body: String, path: ByteArray, route: Int): ByteArray {
        val plain = Buffer().writeIntLe(TIMESTAMP).writeByte(0).writeUtf8(body).readByteArray()
        val sealed = MeshCoreCipher.encryptThenMac(channel.key.zeroFilled(), plain)
        return Buffer()
            .writeByte((GRP_TXT shl 2) or route)
            .writeByte(path.size)
            .write(path)
            .writeByte(channel.hash)
            .write(sealed)
            .readByteArray()
    }

    private fun ByteString.zeroFilled(): ByteString = toByteArray().copyOf(SECRET_SIZE).toByteString()

    private companion object {
        const val PACKET_ID = 42
        const val TIMESTAMP = 1_790_000_000
        const val GRP_TXT = 0x05
        const val TXT_MSG = 0x02
        const val FROM: Byte = 0x0A
        const val TO: Byte = 0x0B
        const val SEALED_SIZE = 18
        const val FLOOD_ROUTE = 1
        const val DIRECT_ROUTE = 2
        const val SECRET_SIZE = 32
    }
}
