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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PhoneChannelDataTest {
    private val first = CompanionChannel("one", "11")
    private val second = CompanionChannel("two", "22")

    @Test
    fun eachNetworkCountsFromItsOwnStart() {
        val data = PhoneChannelData(meshtastic = listOf(second)).numbered(listOf(first))

        assertEquals(100, data.meshCoreNumber(first))
        assertEquals(1000, data.meshtasticNumber(second))
    }

    @Test
    fun aNumberIsNeverGivenToAnotherChannel() {
        val data = PhoneChannelData().numbered(listOf(first))

        val later = data.numbered(listOf(second))

        assertEquals(101, later.meshCoreNumber(second))
        assertEquals(100, later.numbered(listOf(first)).meshCoreNumber(first))
        assertNull(later.meshtasticNumber(first))
    }

    @Test
    fun theNumberSaysTheNetwork() {
        assertEquals(MeshProfile.MESHCORE, PhoneChannelNumbers.profileOf(100))
        assertEquals(MeshProfile.MESHTASTIC, PhoneChannelNumbers.profileOf(1000))
    }

    @Test
    fun featureRepliesAreRead() {
        val status = NexusFeatureMask.parse("JT FEATURES: 0x0000000000000011")!!
        val change = NexusFeatureMask.parse("MESHTACORE FEATURES: RAW_TUNNEL_TO_PHONE ON (mask=0x0000000000000010)")!!

        assertTrue(status.forwardsOpaque && status.rawTunnel)
        assertTrue(change.rawTunnel && !change.forwardsOpaque)
        assertNull(NexusFeatureMask.parse("/nexus-local FEATURES"))
    }
}
