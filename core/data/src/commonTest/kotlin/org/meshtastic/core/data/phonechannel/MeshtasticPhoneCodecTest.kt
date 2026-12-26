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
package org.meshtastic.core.data.phonechannel

import org.meshtastic.core.model.DataPacket
import org.meshtastic.core.model.NodeAddress
import org.meshtastic.core.model.PhoneChannel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MeshtasticPhoneCodecTest {
    private val channel = PhoneChannel(number = 1000, name = "extra", keyHex = "2a".repeat(32))

    private fun packet(text: String) = DataPacket(NodeAddress.ID_BROADCAST, channel.number, text).also { it.id = 77 }

    private fun onAir(text: String) =
        MeshtasticPhoneCodec.encrypt(packet(text), channel, myNodeNum = 5, hopLimit = 3)!!.newBuilder()
            .also { it.from = 5 }
            .build()

    @Test
    fun aTextComesBackUnderTheChannelsNumber() {
        val sent = onAir("hello")

        val read = assertNotNull(MeshtasticPhoneCodec.decrypt(sent, channel))

        assertEquals("hello", read.decoded?.payload?.utf8())
        assertEquals(channel.number, read.channel)
        assertNull(read.encrypted)
    }

    @Test
    fun anotherKeyReadsNothing() {
        assertNull(MeshtasticPhoneCodec.decrypt(onAir("hello"), channel.copy(keyHex = "2b".repeat(32))))
    }

    @Test
    fun reservedSizesNeverGoOnAir() {
        val sizes = (0..80).map { onAir("x".repeat(it)).encrypted!!.size }

        assertTrue(sizes.none { it in setOf(1, 3, 8, 11, 67, 70) })
    }

    @Test
    fun nothingGoesOutInClearForAnEmptyPsk() {
        val empty = channel.copy(keyHex = "")

        assertNull(MeshtasticPhoneCodec.encrypt(packet("hello"), empty, myNodeNum = 5, hopLimit = 3))
        assertNotNull(MeshtasticPhoneCodec.encrypt(packet("hello"), empty.copy(keyHex = "00"), 5, hopLimit = 3))
    }

    @Test
    fun aTextTooLongForTheAirIsRefused() {
        assertNull(MeshtasticPhoneCodec.encrypt(packet("x".repeat(240)), channel, myNodeNum = 5, hopLimit = 3))
    }
}
