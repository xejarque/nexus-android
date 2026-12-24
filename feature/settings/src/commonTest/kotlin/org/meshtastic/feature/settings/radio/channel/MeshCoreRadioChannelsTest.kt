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

import okio.ByteString
import okio.ByteString.Companion.decodeHex
import org.meshtastic.core.model.MeshCoreChannel
import org.meshtastic.core.model.meshCoreChannelLink
import org.meshtastic.proto.ChannelSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class MeshCoreRadioChannelsTest {
    private val primary = ChannelSettings.Builder().also { it.name = "LongFast" }.build()

    @Test
    fun `a hashtag keeps the key of its whole name however short the slot`() {
        val settings = meshCoreChannelSettings("#wardriving", meshCoreKeyFor("#wardriving"))

        assertEquals("MC:#wardriv", settings.name)
        assertEquals(MeshCoreChannel.hashtag("#wardriving").key, settings.psk)
    }

    @Test
    fun `the public channel has its known key and a private one a new key each time`() {
        assertEquals("8b3387e9c5cdea6ac9e5edbaa115cd72".decodeHex(), meshCoreKeyFor("public"))
        assertNotEquals(meshCoreKeyFor("familia"), meshCoreKeyFor("familia"))
    }

    @Test
    fun `a name is cut between characters`() {
        assertEquals("MC:abcdefg", meshCoreChannelSettings("abcdefgñ", ByteString.EMPTY).name)
    }

    @Test
    fun `a channel goes after the ones in use`() {
        val channel = meshCoreChannelSettings("#madrid", meshCoreKeyFor("#madrid"))
        val empty = ChannelSettings.Builder().build()

        val result = listOf(primary, empty).adding(channel)

        assertEquals(MeshCoreChannelAdd.Write(listOf(primary, channel)), result)
    }

    @Test
    fun `the same key is not written twice and a full radio takes no more`() {
        val channel = meshCoreChannelSettings("#madrid", meshCoreKeyFor("#madrid"))
        val full = listOf(primary) + List(7) { meshCoreChannelSettings("#c$it", meshCoreKeyFor("#c$it")) }

        assertEquals(MeshCoreChannelAdd.AlreadyOnRadio, listOf(primary, channel).adding(channel))
        assertEquals(MeshCoreChannelAdd.NoFreeSlot, full.adding(channel))
    }

    @Test
    fun `a channel the firmware ships with a short key is already on the radio`() {
        val shipped =
            ChannelSettings.Builder()
                .also {
                    it.name = "MC:Public"
                    it.psk = "01".decodeHex()
                }
                .build()

        val result = listOf(primary, shipped).adding(meshCoreChannelSettings("Public", meshCoreKeyFor("Public")))

        assertEquals(MeshCoreChannelAdd.AlreadyOnRadio, result)
    }

    @Test
    fun `a scanned link writes its channel and removing never touches the primary`() {
        val written = mutableListOf<List<ChannelSettings>>()
        val refused = mutableListOf<MeshCoreChannelRefusal>()
        val key = meshCoreKeyFor("#madrid")
        val editor = MeshCoreChannelEditor(listOf(primary), written::add, refused::add)

        editor.addFromLink(meshCoreChannelLink("#madrid", key))
        editor.addFromLink("https://meshtastic.org/e/#abc")
        editor.remove(0)

        assertEquals(listOf(listOf(primary, meshCoreChannelSettings("#madrid", key))), written)
        assertEquals(listOf(MeshCoreChannelRefusal.NOT_A_CHANNEL_LINK), refused)
    }
}
