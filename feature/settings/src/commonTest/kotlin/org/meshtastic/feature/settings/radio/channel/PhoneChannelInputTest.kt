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
package org.meshtastic.feature.settings.radio.channel

import okio.ByteString.Companion.decodeHex
import org.meshtastic.core.model.MeshProfile
import org.meshtastic.core.model.PhoneChannel
import org.meshtastic.core.model.util.getChannelUrl
import org.meshtastic.proto.ChannelSet
import org.meshtastic.proto.ChannelSettings
import org.meshtastic.proto.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PhoneChannelInputTest {
    @Test
    fun aMeshtasticChannelWithoutAKeyGetsA256BitOne() {
        val channel = newPhoneChannels(MeshProfile.MESHTASTIC, " club ", "").single()

        assertEquals("club", channel.name)
        assertEquals(64, channel.keyHex.length)
    }

    @Test
    fun aKeyOfTheWrongSizeMakesNoChannel() {
        assertTrue(newPhoneChannels(MeshProfile.MESHCORE, "club", "abcd").isEmpty())
        assertTrue(newPhoneChannels(MeshProfile.MESHTASTIC, "club", "YWJj").isEmpty())
        assertTrue(newPhoneChannels(MeshProfile.MESHCORE, "", "").isEmpty())
    }

    @Test
    fun aSecondaryWithoutAKeyTakesThePrimarysFromALinkThatNamesIt() {
        val primary = settings("", "11".repeat(16))
        val link = link(listOf(primary, settings("club", "")), shouldAdd = false)

        assertEquals("11".repeat(16), newPhoneChannels(MeshProfile.MESHTASTIC, "", link).single().keyHex)
    }

    @Test
    fun aChannelUnderAnUnencryptedPrimaryStaysUnencryptedOnPurpose() {
        val link = link(listOf(settings("", ""), settings("club", "")), shouldAdd = false)

        assertEquals("00", newPhoneChannels(MeshProfile.MESHTASTIC, "", link).single().keyHex)
    }

    @Test
    fun aChannelWithoutAKeyIsRefusedWhenThePrimaryIsNotKnown() {
        val link = link(listOf(settings("club", "")), shouldAdd = true)

        assertTrue(newPhoneChannels(MeshProfile.MESHTASTIC, "", link).isEmpty())
    }

    private fun settings(name: String, pskHex: String) = ChannelSettings.Builder()
        .also {
            it.name = name
            it.psk = pskHex.decodeHex()
        }
        .build()

    private fun link(settings: List<ChannelSettings>, shouldAdd: Boolean) = ChannelSet.Builder()
        .also {
            it.settings = settings
            it.lora_config = Config.LoRaConfig.Builder().build()
        }
        .build()
        .getChannelUrl(shouldAdd = shouldAdd)
        .toString()

    @Test
    fun aSharedLinkReadsBackAsTheSameChannel() {
        for (profile in MeshProfile.entries) {
            val made = newPhoneChannels(profile, "club", "").single()
            val number = if (profile == MeshProfile.MESHCORE) 100 else 1000
            val link = phoneChannelLink(PhoneChannel(number, made.name, made.keyHex))

            assertEquals(listOf(made), newPhoneChannels(MeshProfile.MESHCORE, "", link))
        }
    }
}
