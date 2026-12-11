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
package org.meshtastic.core.ui.util

import org.meshtastic.proto.Channel
import org.meshtastic.proto.ChannelSettings
import kotlin.test.Test
import kotlin.test.assertEquals

class ChannelSlotTest {
    @Test
    fun freeingASecondaryLeavesOtherSlotsInPlace() {
        val primary = settings("Primary")
        val removed = settings("Removed")
        val retained = settings("Retained")
        val writes = getChannelList(listOf(primary, settings(""), retained), listOf(primary, removed, retained))
        assertEquals(1, writes.single().index)
        assertEquals(Channel.Role.DISABLED, writes.single().role)
    }

    @Test
    fun addingAtAnExplicitSlotDoesNotEnableTheGap() {
        val primary = settings("Primary")
        val writes = getChannelList(listOf(primary, settings(""), settings("New")), listOf(primary))
        assertEquals(2, writes.single().index)
        assertEquals(Channel.Role.SECONDARY, writes.single().role)
    }

    private fun settings(name: String): ChannelSettings = ChannelSettings.Builder().also { it.name = name }.build()
}
