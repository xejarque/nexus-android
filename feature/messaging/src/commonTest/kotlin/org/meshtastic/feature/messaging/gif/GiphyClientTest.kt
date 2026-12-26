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
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GiphyClientTest {

    private val requests = mutableListOf<HttpRequestData>()

    private fun client(status: HttpStatusCode = HttpStatusCode.OK, body: String = RESULTS) = GiphyClient(
        HttpClient(
            MockEngine { request ->
                requests += request
                respond(body, status)
            },
        ),
    )

    @Test
    fun aBlankQueryAsksForTheTrendingGifs() = runTest {
        val result = client().search("  ", apiKey = "key", language = "es")

        assertEquals(GiphySearchResult.Found(listOf("JgWZYoIgjzsIQO8joZ", "3o7abKhOpu0NwenH3O")), result)
        val url = requests.single().url
        assertEquals("/v1/gifs/trending", url.encodedPath)
        assertEquals("key", url.parameters["api_key"])
        assertEquals("g", url.parameters["rating"])
        assertNull(url.parameters["q"])
    }

    @Test
    fun aQueryIsSentWithItsLanguage() = runTest {
        client().search("gato", apiKey = "key", language = "es")

        val url = requests.single().url
        assertEquals("/v1/gifs/search", url.encodedPath)
        assertEquals("gato", url.parameters["q"])
        assertEquals("es", url.parameters["lang"])
    }

    @Test
    fun failuresAreToldApart() = runTest {
        val outcomes =
            mapOf(
                HttpStatusCode.TooManyRequests to GiphySearchResult.RateLimited,
                HttpStatusCode.Unauthorized to GiphySearchResult.KeyRejected,
                HttpStatusCode.Forbidden to GiphySearchResult.KeyRejected,
                HttpStatusCode.InternalServerError to GiphySearchResult.Unreachable,
            )

        outcomes.forEach { (status, expected) ->
            assertEquals(expected, client(status).search("", apiKey = "key", language = "en"), "$status")
        }
    }

    @Test
    fun aRepeatedResultIsOfferedOnce() = runTest {
        val body = """{"data":[{"id":"JgWZYoIgjzsIQO8joZ"},{"id":"JgWZYoIgjzsIQO8joZ"}],"meta":{}}"""

        val result = client(body = body).search("gato", apiKey = "key", language = "es")

        assertEquals(GiphySearchResult.Found(listOf("JgWZYoIgjzsIQO8joZ")), result)
    }

    @Test
    fun anUnreadableAnswerIsUnreachable() = runTest {
        val result = client(body = "<html>").search("", apiKey = "key", language = "en")

        assertEquals(GiphySearchResult.Unreachable, result)
    }

    private companion object {
        const val RESULTS =
            """{"data":[{"id":"JgWZYoIgjzsIQO8joZ"},{"id":"not an id"},{"id":"3o7abKhOpu0NwenH3O"}],"meta":{}}"""
    }
}
