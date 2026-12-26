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
package org.meshtastic.feature.node.jencore.tools

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.annotation.KoinViewModel
import org.meshtastic.core.model.MeshCoreTrace
import org.meshtastic.core.model.RawTunnelContact
import org.meshtastic.core.model.RawTunnelKind
import org.meshtastic.core.model.RepeaterPing
import org.meshtastic.core.repository.JenCoreRawRepository
import org.meshtastic.core.repository.MeshCoreToolsPrefs
import org.meshtastic.core.repository.PacketHandler
import org.meshtastic.feature.node.jencore.RawFrameSender
import kotlin.random.Random
import kotlin.time.TimeSource

data class PingRun(
    val pings: List<RepeaterPing> = emptyList(),
    val running: Boolean = false,
    val notSent: Boolean = false,
)

/** Pings a repeater with a few there-and-back traces, one after another. Sends only when the user asks. */
@KoinViewModel
class PingViewModel(
    private val rawRepository: JenCoreRawRepository,
    packetHandler: PacketHandler,
    private val toolsPrefs: MeshCoreToolsPrefs,
    private val timeSource: TimeSource = TimeSource.Monotonic,
) : ViewModel() {
    private val sender = RawFrameSender(packetHandler)
    private val _run = MutableStateFlow(PingRun())
    private var job: Job? = null

    val run: StateFlow<PingRun> = _run.asStateFlow()

    fun start(contact: RawTunnelContact) {
        job?.cancel()
        job = viewModelScope.launch {
            _run.value = PingRun(running = true)
            // The route the user typed lists the repeaters from us outwards; a trace wants them as an advert does.
            val manual = toolsPrefs.manualRoutes.value[contact.publicKey.hex()]
            val advertPath = manual?.hashes?.asReversed() ?: contact.pathHashes
            val traceHashes = MeshCoreTrace.roundTrip(contact.publicKey, advertPath)
            repeat(PING_COUNT) { _ ->
                val ping = pingOnce(traceHashes, targetHop = advertPath.size)
                if (ping == null) {
                    _run.update { it.copy(running = false, notSent = true) }
                    return@launch
                }
                _run.update { it.copy(pings = it.pings + ping) }
            }
            _run.update { it.copy(running = false) }
        }
    }

    fun stop() {
        job?.cancel()
        _run.value = PingRun()
    }

    /** One trace and its answer; null when the radio did not take the frame. */
    @Suppress("ReturnCount")
    private suspend fun pingOnce(hashes: List<okio.ByteString>, targetHop: Int): RepeaterPing? {
        val tag = Random.nextLong(1, TAG_LIMIT)
        val frame = MeshCoreTrace.frame(tag, hashes) ?: return null
        // Timed on the phone's own clock from start to end: the received date is the radio's, in whole seconds.
        val sentAt = timeSource.markNow()
        // Listening starts before sending, so a quick answer is not missed.
        val answer =
            viewModelScope.async(start = CoroutineStart.UNDISPATCHED) {
                withTimeoutOrNull(BASE_TIMEOUT_MS + hashes.size * PER_HOP_TIMEOUT_MS) {
                    rawRepository.incomingFrames
                        .mapNotNull { packet ->
                            val echo =
                                packet
                                    .takeIf { it.kind == RawTunnelKind.MESHCORE }
                                    ?.let { MeshCoreTrace.read(it.frame) }
                            echo
                                ?.takeIf { it.tag == tag && it.complete }
                                ?.let { Triple(it, packet, sentAt.elapsedNow()) }
                        }
                        .first()
                }
            }
        if (!sender.send(frame)) {
            answer.cancel()
            return null
        }
        val heard = answer.await() ?: return RepeaterPing(roundTripMillis = null)
        val (echo, packet, roundTrip) = heard
        return RepeaterPing(roundTrip.inWholeMilliseconds, echo.snrs.getOrNull(targetHop), packet.snr)
    }

    private companion object {
        const val PING_COUNT = 5
        const val TAG_LIMIT = 0xFFFFFFFFL
        const val BASE_TIMEOUT_MS = 10_000L
        const val PER_HOP_TIMEOUT_MS = 4_000L
    }
}
