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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class MeshCoreChannelSenderTest {
    @Test
    fun `each name is its own node in the MeshCore number range`() {
        val amadeusi = assertNotNull(MeshCoreChannelSender.named("Amadeusi", isMeshtastic = false))
        val other = assertNotNull(MeshCoreChannelSender.named("Observer", isMeshtastic = false))

        assertEquals(0x4D, amadeusi.num ushr 24)
        assertNotEquals(amadeusi.num, other.num)
        assertEquals("Amadeusi (MC)", amadeusi.user().long_name)
        assertEquals("Amad", amadeusi.user().short_name)
    }

    @Test
    fun `a Meshtastic sender carries no MeshCore suffix`() {
        assertEquals("Alice", MeshCoreChannelSender.named("Alice", isMeshtastic = true)?.user()?.long_name)
    }

    @Test
    fun `words that cannot be a node name stay part of the message`() {
        assertNull(MeshCoreChannelSender.named("", isMeshtastic = false))
        assertNull(MeshCoreChannelSender.named("a sentence far too long to be anyone's name", isMeshtastic = false))
    }
}
