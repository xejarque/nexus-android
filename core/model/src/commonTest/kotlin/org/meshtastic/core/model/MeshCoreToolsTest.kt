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

import okio.ByteString.Companion.decodeHex
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MeshCoreToolsTest {
    @Test
    fun manualRouteBuildsTheMeshCorePathLength() {
        val route = assertNotNull(MeshCoreManualRoute.parse("a1b2, c3d4")).toDirectRoute()

        assertEquals(2, route.hops)
        assertEquals(2, route.hashSize)
        assertEquals("a1b2c3d4", route.path.hex())
    }

    @Test
    fun manualRouteRejectsMixedOrNonHexHashes() {
        assertNull(MeshCoreManualRoute.parse("a1,b2c3"))
        assertNull(MeshCoreManualRoute.parse("zz"))
        assertNull(MeshCoreManualRoute.parse("a"))
        assertEquals(0, assertNotNull(MeshCoreManualRoute.parse("  ")).toDirectRoute().hops)
    }

    @Test
    fun pingSummaryCountsLossAndAverages() {
        val pings = listOf(RepeaterPing(100, 4f, 8f), RepeaterPing(null), RepeaterPing(300, 6f, 10f))

        val summary = RepeaterPingSummary.of(pings)

        assertEquals(33, summary.lossPercent)
        assertEquals(200L, summary.averageMillis)
        assertEquals(5f, summary.averageSnrThere)
        assertEquals(9f, summary.averageSnrBack)
    }

    @Test
    fun historyRoundTripsAndKeepsTheNewest() {
        val samples =
            (1..RepeaterHistory.MAX_SAMPLES + 1).fold(emptyList<RepeaterSample>()) { history, time ->
                RepeaterHistory.adding(history, RepeaterSample(time.toLong(), mapOf(RepeaterMetric.LAST_SNR to 1.5f)))
            }

        assertEquals(RepeaterHistory.MAX_SAMPLES, samples.size)
        assertEquals(2L, samples.first().time)
        assertEquals(samples, RepeaterHistory.decode(RepeaterHistory.encode(samples)))
    }

    @Test
    fun neighboursWithoutPositionSitCloserTheStrongerTheyAre() {
        val strong = MeshCoreNeighbour("a1a1a1a1a1a1".decodeHex(), 1, 10f)
        val weak = MeshCoreNeighbour("b2b2b2b2b2b2".decodeHex(), 1, -15f)

        val points = layoutNeighbours(listOf(strong, weak), center = null, contacts = emptyList())

        fun radius(point: NeighbourPoint) = point.x * point.x + point.y * point.y
        assertTrue(radius(points[0]) < radius(points[1]))
        assertFalse(points[0].geographic)
    }

    @Test
    fun sosIsRecognisedAlsoBehindAMention() {
        val text = MeshCoreSos.text(41.5 to 2.25, MeshProfile.MESHCORE)

        assertEquals("🆘 SOS 41.50000,2.25000", text)
        assertTrue(MeshCoreSos.isSos("@[Ana] $text"))
        assertFalse(MeshCoreSos.isSos("SOS"))
    }

    @Test
    fun sosCoordinatesNearZeroAreWrittenInPlainDecimals() {
        assertEquals("🆘 SOS 39.98000,0.00050", MeshCoreSos.text(39.98 to 0.0005, MeshProfile.MESHCORE))
        assertEquals("🆘 SOS -0.00001,-0.00050", MeshCoreSos.text(-0.00001 to -0.0005, MeshProfile.MESHCORE))
    }

    @Test
    fun replyIsReadInBothForms() {
        assertEquals(MeshCoreTapback.Reply("Ana", "voy", null), MeshCoreTapback.parse("@[Ana] voy"))
        assertEquals(MeshCoreTapback.Reply("Ana", "voy", "vienes"), MeshCoreTapback.parse("@[Ana]\n>vienes..\nvoy"))
        assertNull(MeshCoreTapback.parse("hola\nabcdefgh"))
    }

    @Test
    fun ownReactionTextPointsBackAtItsTarget() {
        val target = MeshCoreTapback.Target("Ana", "hola a todos", 1_700_000_000, fromLocal = false)
        val targets = listOf(target.copy(text = "otra cosa"), target)

        listOf("👍", "🦊").forEach { emoji ->
            listOf(true, false).forEach { direct ->
                val wire = MeshCoreTapback.reactionText(emoji, target, direct)
                val reaction = MeshCoreTapback.parse(wire) as MeshCoreTapback.Reaction

                assertEquals(emoji, reaction.emoji)
                assertEquals(1, MeshCoreTapback.findTarget(reaction, targets, direct))
            }
        }
    }
}
