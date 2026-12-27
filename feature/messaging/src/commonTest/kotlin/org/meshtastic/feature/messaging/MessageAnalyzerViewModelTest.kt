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
package org.meshtastic.feature.messaging

import org.meshtastic.core.network.service.AnalyzerMessage
import org.meshtastic.core.network.service.AnalyzerObservation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MessageAnalyzerViewModelTest {
    private fun query(sender: String?, fromLocal: Boolean = false, text: String = "ok") =
        AnalyzerQuery("#bot", text, sender, fromLocal, AT, packetHash = null)

    private fun message(sender: String, hash: String, text: String = "ok", at: Long = AT) =
        AnalyzerMessage(sender, text, at, hash)

    @Test
    fun theSenderPicksBetweenEqualTexts() {
        val messages = listOf(message("Hill", "a"), message("Lake", "b"))

        assertEquals("b", findPacketHash(messages, query("Lake")))
    }

    @Test
    fun aReceivedTextIsNotGivenSomeoneElsesPacket() {
        assertNull(findPacketHash(listOf(message("Hill", "a")), query("Lake")))
    }

    @Test
    fun ourOwnTextIsFoundUnderAnotherNameWhenItIsTheOnlyOne() {
        assertEquals("a", findPacketHash(listOf(message("Radio", "a")), query("Phone", fromLocal = true)))
        assertNull(
            findPacketHash(listOf(message("Radio", "a"), message("Hill", "b")), query("Phone", fromLocal = true)),
        )
    }

    @Test
    fun twoCopiesOfTheSameWordsAreNotGuessedAndOldOnesDoNotCount() {
        val twice = listOf(message("Hill", "a"), message("Hill", "b", at = AT + 1_000))
        val old = listOf(message("Hill", "a", at = AT - 600_000))

        assertNull(findPacketHash(twice, query("Hill")))
        assertNull(findPacketHash(old, query("Hill")))
    }

    @Test
    fun eachObserverIsListedOnceWithItsLongestPathFarthestFirst() {
        val observations =
            listOf(
                AnalyzerObservation("Near", "BCN", emptyList()),
                AnalyzerObservation("Far", "REU", listOf("A1")),
                AnalyzerObservation("Far", "REU", listOf("A1", "B2")),
            )

        assertEquals(
            listOf("Far" to 2, "Near" to 0),
            longestPathPerObserver(observations).map { it.observer to it.path.size },
        )
    }

    private companion object {
        const val AT = 1_798_313_736_000L
    }
}
