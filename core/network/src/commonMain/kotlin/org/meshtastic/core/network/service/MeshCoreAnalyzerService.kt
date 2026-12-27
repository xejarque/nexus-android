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
package org.meshtastic.core.network.service

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.koin.core.annotation.Single
import org.meshtastic.core.common.util.MeshCoreAnalyzer
import kotlin.time.Instant

/** A message of a channel the analyzer can read. */
data class AnalyzerMessage(val sender: String?, val text: String, val heardAtMillis: Long, val packetHash: String)

/** One copy of a packet as one observer heard it; [path] holds the repeater hashes it crossed, oldest first. */
data class AnalyzerObservation(val observer: String, val region: String?, val path: List<String>)

@Serializable private data class ChannelMessagesAnswer(val messages: List<ChannelMessageAnswer> = emptyList())

@Serializable
private data class ChannelMessageAnswer(
    val sender: String? = null,
    val text: String? = null,
    val timestamp: String? = null,
    val packetHash: String? = null,
)

@Serializable private data class PacketAnswer(val observations: List<ObservationAnswer>? = null)

@Serializable
private data class ObservationAnswer(
    @SerialName("observer_name") val observerName: String? = null,
    @SerialName("observer_iata") val observerIata: String? = null,
    /** A JSON array written as a string. */
    @SerialName("path_json") val pathJson: String? = null,
)

private val analyzerJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
}

/** The messages in a channel answer that have a packet hash and a time; null when [body] is not one. */
fun parseAnalyzerMessages(body: String): List<AnalyzerMessage>? = runCatching {
    analyzerJson.decodeFromString<ChannelMessagesAnswer>(body).messages.mapNotNull { message ->
        val heardAt = message.timestamp?.let(Instant::parseOrNull) ?: return@mapNotNull null
        val hash = message.packetHash?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        AnalyzerMessage(message.sender, message.text.orEmpty(), heardAt.toEpochMilliseconds(), hash)
    }
}
    .getOrNull()

/** The observations in a packet answer; null when [body] is not one. */
fun parseAnalyzerObservations(body: String): List<AnalyzerObservation>? = runCatching {
    analyzerJson.decodeFromString<PacketAnswer>(body).observations.orEmpty().map { observation ->
        AnalyzerObservation(
            observer = observation.observerName.orEmpty(),
            region = observation.observerIata,
            path = observation.pathJson?.let { analyzerJson.decodeFromString<List<String>?>(it) }.orEmpty(),
        )
    }
}
    .getOrNull()

/** Reads MeshCore Catalunya's analyzer. Only the channel name or the packet hash leaves the phone. */
@Single
class MeshCoreAnalyzerService(private val client: HttpClient) {
    /** The newest messages of [channel], empty when the analyzer does not read it; null when unreachable. */
    suspend fun channelMessages(channel: String): List<AnalyzerMessage>? =
        read(MeshCoreAnalyzer.channelMessagesUrl(channel, MESSAGE_LIMIT), ::parseAnalyzerMessages)

    /** Every copy of the packet [hash] the observers heard, empty when none did; null when unreachable. */
    suspend fun observations(hash: String): List<AnalyzerObservation>? =
        read(MeshCoreAnalyzer.packetApiUrl(hash), ::parseAnalyzerObservations)

    @Suppress("TooGenericExceptionCaught") // Any transport failure means the same here: no answer.
    private suspend fun <T> read(url: String, parse: (String) -> List<T>?): List<T>? =
        try {
            val response = client.get(url)
            when {
                response.status == HttpStatusCode.NotFound -> emptyList()
                response.status.isSuccess() -> parse(response.bodyAsText())
                else -> null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }

    private companion object {
        const val MESSAGE_LIMIT = 500
    }
}
