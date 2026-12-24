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

import org.meshtastic.core.model.MeshProfile
import org.meshtastic.core.model.PhoneChannel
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
    fun aSharedLinkReadsBackAsTheSameChannel() {
        for (profile in MeshProfile.entries) {
            val made = newPhoneChannels(profile, "club", "").single()
            val number = if (profile == MeshProfile.MESHCORE) 100 else 1000
            val link = phoneChannelLink(PhoneChannel(number, made.name, made.keyHex))

            assertEquals(listOf(made), newPhoneChannels(MeshProfile.MESHCORE, "", link))
        }
    }
}
