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
package org.meshtastic.core.model.util

import okio.ByteString.Companion.encodeUtf8
import org.meshtastic.proto.ChannelSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ChannelSlotsTest {

    private val free = ChannelSettings.Builder().build()

    private fun channel(name: String) = ChannelSettings.Builder()
        .also {
            it.name = name
            it.psk = name.encodeUtf8()
        }
        .build()

    private fun List<ChannelSettings>.names() = map { it.name }

    @Test
    fun `a new channel fills the first gap`() {
        val slots = listOf(channel("a"), free, channel("c"))

        assertEquals(listOf("a", "b", "c"), slots.withInFreeSlot(channel("b"), capacity = 8)?.names())
    }

    @Test
    fun `a full radio takes no more`() {
        assertNull(listOf(channel("a"), channel("b")).withInFreeSlot(channel("c"), capacity = 2))
    }

    @Test
    fun `freeing a slot leaves the others on their numbers`() {
        val slots = listOf(channel("a"), channel("b"), channel("c"))

        assertEquals(listOf("a", "", "c"), slots.freeingSlot(1).names())
        assertEquals(listOf("a", "b"), slots.freeingSlot(2).names())
    }

    @Test
    fun `the primary is never freed`() {
        assertEquals(listOf("a", "b"), listOf(channel("a"), channel("b")).freeingSlot(0).names())
    }

    @Test
    fun `adding to a set keeps gaps and numbers`() {
        val slots = listOf(channel("a"), free, free, channel("d"))
        val wanted = listOf(channel("a"), channel("d"), channel("e"))

        assertEquals(listOf("a", "e", "", "d"), slots.keepingSlots(wanted, null, capacity = 8).names())
    }

    @Test
    fun `a channel dropped to make room frees its own slot`() {
        val slots = listOf(channel("a"), channel("b"), channel("c"))
        val wanted = listOf(channel("a"), channel("c"), channel("d"))

        assertEquals(listOf("a", "d", "c"), slots.keepingSlots(wanted, null, capacity = 3).names())
    }
}
