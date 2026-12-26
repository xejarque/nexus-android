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
package org.meshtastic.feature.messaging.gif

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.meshtastic.core.common.util.safeCatching
import org.meshtastic.core.model.GifLink

/** What a Giphy search ended in. */
sealed interface GiphySearchResult {
    data class Found(val ids: List<String>) : GiphySearchResult

    /** The key has used up its hourly or daily calls. */
    data object RateLimited : GiphySearchResult

    data object KeyRejected : GiphySearchResult

    data object Unreachable : GiphySearchResult
}

/**
 * The two Giphy calls the picker needs.
 *
 * Its [httpClient] must not log or report requests: every address carries the API key and what the user typed.
 */
class GiphyClient(private val httpClient: HttpClient) {

    /** GIF ids matching [query], or the trending ones when it is blank. */
    suspend fun search(query: String, apiKey: String, language: String): GiphySearchResult = safeCatching {
        val endpoint = if (query.isBlank()) "trending" else "search"
        val response =
            httpClient.get("$API_URL/$endpoint") {
                parameter("api_key", apiKey)
                parameter("limit", RESULT_LIMIT)
                parameter("rating", CONTENT_RATING)
                if (query.isNotBlank()) {
                    parameter("q", query.take(MAX_QUERY_LENGTH))
                    parameter("lang", language)
                }
            }
        response.toResult()
    }
        .getOrDefault(GiphySearchResult.Unreachable)

    private suspend fun HttpResponse.toResult(): GiphySearchResult = when {
        status == HttpStatusCode.TooManyRequests -> GiphySearchResult.RateLimited
        status == HttpStatusCode.Unauthorized || status == HttpStatusCode.Forbidden -> GiphySearchResult.KeyRejected
        !status.isSuccess() -> GiphySearchResult.Unreachable
        else -> GiphySearchResult.Found(parseIds(bodyAsText()))
    }

    /**
     * Only ids that would be recognized again as a GIF are offered for sending. Each once: a page of results can repeat
     * one, and the picker's grid keys its cells by id.
     */
    private fun parseIds(body: String): List<String> = Json.parseToJsonElement(body)
        .jsonObject
        .getValue("data")
        .jsonArray
        .map { it.jsonObject.getValue("id").jsonPrimitive.content }
        .filter { GifLink.parse(GifLink.wireText(it)) != null }
        .distinct()

    private companion object {
        const val API_URL = "https://api.giphy.com/v1/gifs"
        const val RESULT_LIMIT = 24
        const val CONTENT_RATING = "g"
        const val MAX_QUERY_LENGTH = 50
    }
}
