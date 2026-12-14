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
package org.meshtastic.core.model

import okio.ByteString.Companion.encodeUtf8
import org.meshtastic.proto.ChannelSet
import org.meshtastic.proto.ChannelSettings
import org.meshtastic.proto.HardwareModel
import org.meshtastic.proto.User
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MeshProfileTest {
    @Test
    fun `multi-digit channels and retired lives stay in the correct network`() {
        val channels =
            ChannelSet.Builder()
                .also { set ->
                    set.settings =
                        List(12) { index ->
                            ChannelSettings.Builder()
                                .also { it.name = if (index == 11) "MC:Public" else "LongFast" }
                                .build()
                        }
                }
                .build()
        val live = ContactKey.broadcast(11)
        assertEquals(11, live.channelOrNull)
        assertEquals(NodeAddress.Broadcast, live.address)
        assertEquals(MeshProfile.MESHCORE, channels.conversationProfile(live))
        val retired = ContactKey.retiredBroadcast("saved")
        assertEquals(MeshProfile.MESHCORE, channels.conversationProfile(retired, retiredName = "MC:Public"))
        assertEquals(MeshProfile.MESHTASTIC, channels.conversationProfile(retired))
    }

    @Test
    fun `a name heard on a channel stays off the node list unless the user marked it`() {
        val user =
            User.Builder()
                .also {
                    it.long_name = "Hill (MC)"
                    it.is_unmessagable = true
                }
                .build()
        val sender = Node(num = 0x4D100000, user = user)
        val repeater = sender.copy(user = user.newBuilder().also { it.public_key = "key".encodeUtf8() }.build())
        assertFalse(sender.isListed)
        assertTrue(sender.copy(isIgnored = true).isListed)
        assertTrue(repeater.isListed)
    }

    @Test
    fun `a real Meshtastic node sharing the synthetic range and suffix stays in Meshtastic`() {
        val user = User.Builder().also { it.long_name = "Hill (MC)" }.build()
        val synthetic = Node(num = 0x4D100000, user = user)
        val physical = synthetic.copy(user = user.newBuilder().also { it.hw_model = HardwareModel.TBEAM }.build())
        assertEquals(MeshProfile.MESHCORE, synthetic.meshProfile)
        assertEquals(MeshProfile.MESHTASTIC, physical.meshProfile)
    }
}
