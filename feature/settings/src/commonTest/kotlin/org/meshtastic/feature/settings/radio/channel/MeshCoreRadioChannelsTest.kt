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
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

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
    fun `a private channel whose name was cut is not made a second time`() {
        var slots = listOf(primary)
        val refused = mutableListOf<MeshCoreChannelRefusal>()
        val editor = { MeshCoreChannelEditor(slots, { edit -> edit(slots)?.let { slots = it } }, refused::add) }

        editor().add("Mountains")
        editor().add("Mountains")

        assertEquals(listOf("LongFast", "MC:Mountain"), slots.map { it.name })
        assertEquals(listOf(MeshCoreChannelRefusal.ALREADY_ON_RADIO), refused)
        assertTrue(editor().holds("Mountains"))
        assertFalse(editor().holds("Valleys"))
    }

    @Test
    fun `a companion radio takes the whole name`() {
        var slots = listOf(primary)
        val editor =
            MeshCoreChannelEditor(
                slots,
                { edit -> edit(slots)?.let { slots = it } },
                {},
                maxNameBytes = COMPANION_NAME_BYTES,
            )

        editor.add("Mountains")

        assertEquals("MC:Mountains", slots.last().name)
        assertFalse(slots.holds("Mountaineers", COMPANION_NAME_BYTES))
    }

    @Test
    fun `a hashtag is known by its key however its name was cut`() {
        val slots = listOf(primary, meshCoreChannelSettings("#wardriving", meshCoreKeyFor("#wardriving")))

        assertTrue(slots.holds("#wardriving"))
        assertFalse(slots.holds("#wardriver"))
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
        val slots = listOf(primary)
        val written = mutableListOf<List<ChannelSettings>>()
        val refused = mutableListOf<MeshCoreChannelRefusal>()
        val key = meshCoreKeyFor("#madrid")
        val editor = MeshCoreChannelEditor(slots, { edit -> edit(slots)?.let { written += it } }, refused::add)

        editor.addFromLink(meshCoreChannelLink("#madrid", key))
        editor.addFromLink("https://meshtastic.org/e/#abc")
        editor.remove(0)

        assertEquals(listOf(listOf(primary, meshCoreChannelSettings("#madrid", key))), written)
        assertEquals(listOf(MeshCoreChannelRefusal.NOT_A_CHANNEL_LINK), refused)
    }

    @Test
    fun `a change works on the slots of its turn and not on the ones shown`() {
        val family = meshCoreChannelSettings("Family", meshCoreKeyFor("Family"))
        var slots = listOf(primary)
        val editor = MeshCoreChannelEditor(listOf(primary, family), { edit -> edit(slots)?.let { slots = it } }, {})

        editor.remove(1)
        assertEquals(listOf(primary), slots, "the slot no longer holds the channel shown")

        editor.add("One")
        editor.add("Two")
        assertEquals(listOf("LongFast", "MC:One", "MC:Two"), slots.map { it.name })
    }
}
