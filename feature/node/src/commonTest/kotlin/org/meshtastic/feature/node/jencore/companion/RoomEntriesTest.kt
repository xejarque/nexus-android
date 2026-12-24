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
package org.meshtastic.feature.node.jencore.companion

import okio.ByteString.Companion.decodeHex
import org.meshtastic.core.model.CompanionContact
import org.meshtastic.core.model.CompanionData
import org.meshtastic.core.model.MeshCoreNodeType
import org.meshtastic.core.model.RawTunnelContact
import kotlin.test.Test
import kotlin.test.assertEquals

class RoomEntriesTest {
    private fun heard(key: String, name: String, type: Int) = RawTunnelContact(
        publicKey = key.decodeHex(),
        name = name,
        nodeType = type,
        lastHeard = 0,
        senderHash = null,
        pathHashes = emptyList(),
        rssi = null,
        snr = null,
    )

    @Test
    fun `saved rooms come first then the ones only heard and nothing else`() {
        val data =
            CompanionData(
                contacts =
                listOf(
                    CompanionContact(publicKeyHex = "aa", name = "Zulu", nodeType = MeshCoreNodeType.ROOM),
                    CompanionContact(publicKeyHex = "bb", name = "Ana", nodeType = MeshCoreNodeType.CHAT),
                ),
            )
        val onAir =
            listOf(
                heard("aa", "Zulu", MeshCoreNodeType.ROOM),
                heard("cc", "Alpha", MeshCoreNodeType.ROOM),
                heard("dd", "Hill", MeshCoreNodeType.REPEATER),
            )

        assertEquals(listOf("Zulu", "Alpha"), roomEntries(data, onAir).map { it.name })
    }
}
