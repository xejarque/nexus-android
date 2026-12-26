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

import org.meshtastic.proto.ChannelSettings
import kotlin.test.Test
import kotlin.test.assertEquals

class ChannelSelectionTest {
    private val primary = ChannelSettings.Builder().also { it.name = "LongFast" }.build()
    private val free = ChannelSettings.Builder().build()
    private val family = ChannelSettings.Builder().also { it.name = "Family" }.build()

    @Test
    fun `a ticked free slot does not count as a channel to share`() {
        val slots = listOf(primary, free, family)

        assertEquals(listOf(primary, family), slots.selectedForSharing(listOf(true, true, true)))
        assertEquals(listOf(family), slots.selectedForSharing(listOf(false, true, true)))
    }
}
