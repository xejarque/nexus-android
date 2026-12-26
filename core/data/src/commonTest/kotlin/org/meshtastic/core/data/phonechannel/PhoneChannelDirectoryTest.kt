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

import okio.ByteString.Companion.decodeHex
import org.meshtastic.core.model.CompanionChannel
import org.meshtastic.core.model.CompanionData
import org.meshtastic.core.model.MeshCoreChannel
import org.meshtastic.core.model.PhoneChannelData
import org.meshtastic.core.model.meshCoreCompanionVersion
import org.meshtastic.core.repository.PhoneChannelRadio
import org.meshtastic.proto.ChannelSet
import org.meshtastic.proto.ChannelSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PhoneChannelDirectoryTest {
    private val meshCore = CompanionChannel("club", "11".repeat(16))
    private val meshtastic = CompanionChannel("extra", "22".repeat(16))
    private val data =
        CompanionData(channels = listOf(meshCore), phone = PhoneChannelData(meshtastic = listOf(meshtastic)))

    private fun usable(radio: PhoneChannelRadio) =
        phoneChannels(data, ChannelSet.Builder().build(), radio).map { it.usable }

    @Test
    fun eachRadioCarriesWhatItCan() {
        assertEquals(listOf(false, false), usable(PhoneChannelRadio.STANDARD))
        assertEquals(listOf(true, false), usable(PhoneChannelRadio.COMPANION))
        assertEquals(listOf(true, true), usable(PhoneChannelRadio.NEXUS))
    }

    @Test
    fun aRadioIsKnownByItsVersionOrItsAnswer() {
        val answered = data.copy(phone = PhoneChannelData(nexusRadios = setOf(7)))

        assertEquals(PhoneChannelRadio.COMPANION, phoneChannelRadio(meshCoreCompanionVersion("1", 40), 7, data))
        assertEquals(PhoneChannelRadio.NEXUS, phoneChannelRadio("2.8.0", 7, answered))
        assertEquals(PhoneChannelRadio.STANDARD, phoneChannelRadio("2.8.0", 8, answered))
    }

    @Test
    fun aChannelInARadioSlotIsNotListedTwice() {
        val slot =
            ChannelSettings.Builder()
                .also {
                    it.name = "MC:club"
                    it.psk = meshCore.keyHex.decodeHex()
                }
                .build()
        val channelSet = ChannelSet.Builder().also { it.settings = listOf(slot) }.build()

        val (inSlot, extra) = phoneChannels(data, channelSet, PhoneChannelRadio.NEXUS)

        assertEquals(0, inSlot.radioSlot)
        assertNull(extra.radioSlot)
    }

    @Test
    fun aSecondarySlotWithoutAPskHoldsTheChannelWithThePrimarysKey() {
        val primary = ChannelSettings.Builder().also { it.psk = meshtastic.keyHex.decodeHex() }.build()
        val secondary = ChannelSettings.Builder().also { it.name = meshtastic.name }.build()
        val channelSet = ChannelSet.Builder().also { it.settings = listOf(primary, secondary) }.build()

        val listed = phoneChannels(data, channelSet, PhoneChannelRadio.NEXUS)

        assertEquals(1, listed.last().radioSlot)
    }

    @Test
    fun theChannelsTheFirmwareShipsAreNotListedTwice() {
        val channels =
            listOf(
                "Public" to "8b3387e9c5cdea6ac9e5edbaa115cd72",
                "#test" to MeshCoreChannel.hashtag("#test").key.hex(),
            )
        val shipped = channels.map { (name, _) ->
            ChannelSettings.Builder()
                .also {
                    it.name = "MC:$name"
                    it.psk = "01".decodeHex()
                }
                .build()
        }
        val phone = CompanionData(channels = channels.map { (name, key) -> CompanionChannel(name, key) })
        val channelSet = ChannelSet.Builder().also { it.settings = shipped }.build()

        val listed = phoneChannels(phone, channelSet, PhoneChannelRadio.NEXUS)

        assertEquals(listOf<Int?>(0, 1), listed.map { it.radioSlot })
        assertEquals(listOf(false, false), listed.map { it.listed })
    }
}
