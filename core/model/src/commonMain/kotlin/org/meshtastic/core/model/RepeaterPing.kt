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

/**
 * One ping to a repeater, sent as a there-and-back TRACE. The times and SNRs are null when no copy came home.
 *
 * @property snrThere SNR in dB the repeater heard us (or the last hop before it) with.
 * @property snrBack SNR in dB our radio heard the returning copy with.
 */
data class RepeaterPing(val roundTripMillis: Long?, val snrThere: Float? = null, val snrBack: Float? = null) {
    val lost: Boolean
        get() = roundTripMillis == null
}

/** What a run of pings adds up to; averages are null when nothing came back. */
data class RepeaterPingSummary(
    val sent: Int,
    val received: Int,
    val minMillis: Long?,
    val averageMillis: Long?,
    val maxMillis: Long?,
    val averageSnrThere: Float?,
    val averageSnrBack: Float?,
) {
    val lossPercent: Int
        get() = if (sent == 0) 0 else (sent - received) * PERCENT / sent

    companion object {
        private const val PERCENT = 100

        fun of(pings: List<RepeaterPing>): RepeaterPingSummary {
            val times = pings.mapNotNull { it.roundTripMillis }
            return RepeaterPingSummary(
                sent = pings.size,
                received = times.size,
                minMillis = times.minOrNull(),
                averageMillis = times.takeIf { it.isNotEmpty() }?.average()?.toLong(),
                maxMillis = times.maxOrNull(),
                averageSnrThere = pings.mapNotNull { it.snrThere }.averageOrNull(),
                averageSnrBack = pings.mapNotNull { it.snrBack }.averageOrNull(),
            )
        }

        private fun List<Float>.averageOrNull(): Float? = takeIf { it.isNotEmpty() }?.average()?.toFloat()
    }
}
