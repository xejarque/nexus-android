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

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.annotation.KoinViewModel
import org.meshtastic.core.network.service.AnalyzerMessage
import org.meshtastic.core.network.service.AnalyzerObservation
import org.meshtastic.core.network.service.MeshCoreAnalyzerService
import kotlin.math.abs

/** What identifies one channel message to the analyzer. */
data class AnalyzerQuery(
    val channel: String,
    val text: String,
    /** The name written in front of the text on air. */
    val sender: String?,
    val fromLocal: Boolean,
    val atMillis: Long,
    /** The packet hash, when this radio heard the frame itself. */
    val packetHash: String?,
)

sealed interface AnalyzerState {
    data object Loading : AnalyzerState

    data object Unreachable : AnalyzerState

    data object NotFound : AnalyzerState

    data class Found(val packetHash: String, val observations: List<AnalyzerObservation>) : AnalyzerState
}

/** Finds a channel message on the analyzer and reads who heard it. */
@KoinViewModel
class MessageAnalyzerViewModel(private val analyzer: MeshCoreAnalyzerService) : ViewModel() {
    private val _state = MutableStateFlow<AnalyzerState>(AnalyzerState.Loading)
    val state: StateFlow<AnalyzerState> = _state.asStateFlow()

    suspend fun load(query: AnalyzerQuery) {
        _state.value = AnalyzerState.Loading
        _state.value = look(query)
    }

    @Suppress("ReturnCount")
    private suspend fun look(query: AnalyzerQuery): AnalyzerState {
        val hash =
            query.packetHash?.takeIf { it.isNotEmpty() }
                ?: run {
                    val messages = analyzer.channelMessages(query.channel) ?: return AnalyzerState.Unreachable
                    findPacketHash(messages, query) ?: return AnalyzerState.NotFound
                }
        val observations = analyzer.observations(hash) ?: return AnalyzerState.Unreachable
        return if (observations.isEmpty()) AnalyzerState.NotFound else AnalyzerState.Found(hash, observations)
    }
}

/** How far the analyzer's time of a message may be from this phone's. */
private const val MATCH_WINDOW_MILLIS = 120_000L

/**
 * The packet hash of the message in [messages] with the same text around the same time, or null unless exactly one
 * fits: a route on the wrong message is worse than none. The sender must match too, except for our own text, whose name
 * on air the radio may write differently; then the text alone must be the only one.
 */
internal fun findPacketHash(messages: List<AnalyzerMessage>, query: AnalyzerQuery): String? {
    val alike =
        messages
            .filter {
                it.text.trim() == query.text.trim() && abs(it.heardAtMillis - query.atMillis) <= MATCH_WINDOW_MILLIS
            }
            .distinctBy { it.packetHash }
    val bySender = alike.filter { it.sender == query.sender }
    val match = if (bySender.isEmpty() && query.fromLocal) alike else bySender
    return match.singleOrNull()?.packetHash
}
