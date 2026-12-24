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

import okio.ByteString.Companion.toByteString
import org.meshtastic.core.model.RawTunnelKind
import org.meshtastic.core.model.encodeRawTunnelChunks
import org.meshtastic.core.model.parseRawTunnelChunk
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MeshCoreRawTunnelTest {
    private val tunnel = MeshCoreRawTunnel()

    @Test
    fun aLoggedPacketBecomesATunnelPacketOfOurOwnNode() {
        val log = byteArrayOf(0x88.toByte(), 20, -90, 0x15, 0x00, 0x42)

        val packet = tunnel.heard(log, ownNum = 9, rxTime = 1).single()

        assertEquals(9, packet.from)
        assertEquals(-90, packet.rx_rssi)
        assertEquals(5f, packet.rx_snr)
        assertEquals("150042", parseRawTunnelChunk(packet.encrypted)?.bytes?.hex())
    }

    @Test
    fun aTunnelPacketBecomesSendRawPacket() {
        val frame = byteArrayOf(0x15, 0x00, 0x42).toByteString()
        val chunk = encodeRawTunnelChunks(RawTunnelKind.MESHCORE, 1, frame).single()

        assertContentEquals(byteArrayOf(0x41, 1, 0x15, 0x00, 0x42), tunnel.command(chunk))
    }

    @Test
    fun aFrameLongerThanTheRadioTakesIsDropped() {
        val long = ByteArray(MeshCoreRawTunnel.MAX_PACKET_BYTES + 1).toByteString()

        assertNull(tunnel.command(encodeRawTunnelChunks(RawTunnelKind.MESHCORE, 1, long).single()))
    }
}
