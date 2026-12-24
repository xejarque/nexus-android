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

import app.cash.turbine.test
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.meshtastic.core.common.BuildConfigProvider
import org.meshtastic.core.repository.GifPrefs
import org.meshtastic.core.testing.FakeBuildConfigProvider
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class GifViewModelTest {

    private val prefs = FakeGifPrefs()
    private val sentKeys = mutableListOf<String?>()
    private var status = HttpStatusCode.OK

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(buildKey: String): GifViewModel {
        val engine = MockEngine { request ->
            sentKeys += request.url.parameters["api_key"]
            respond("""{"data":[{"id":"JgWZYoIgjzsIQO8joZ"}]}""", status)
        }
        val buildConfig =
            object : BuildConfigProvider by FakeBuildConfigProvider() {
                override val giphyApiKey: String = buildKey
            }
        return GifViewModel(prefs, buildConfig, GiphyClient(HttpClient(engine)))
    }

    private val loaded = GifPickerState.Loaded(GiphySearchResult.Found(listOf("JgWZYoIgjzsIQO8joZ")))

    @Test
    fun withoutAnyKeyNothingIsRequested() = runTest {
        val viewModel = viewModel(buildKey = "")

        viewModel.pickerState.test {
            assertEquals(GifPickerState.Loading, awaitItem())
            viewModel.search("", "en")
            assertEquals(GifPickerState.MissingKey, awaitItem())
        }
        assertEquals(emptyList(), sentKeys)
    }

    @Test
    fun theUsersKeyReplacesTheBuildKey() = runTest {
        prefs.setUserApiKey("mine")
        val viewModel = viewModel(buildKey = "bundled")

        viewModel.pickerState.test {
            viewModel.search("", "en")
            while (awaitItem() != loaded) Unit
        }
        assertEquals(listOf<String?>("mine"), sentKeys)
    }

    @Test
    fun aSearchAlreadyAnsweredIsNotRepeated() = runTest {
        val viewModel = viewModel(buildKey = "bundled")

        viewModel.pickerState.test {
            viewModel.search("", "en")
            while (awaitItem() != loaded) Unit
            viewModel.search("cat", "en")
            while (awaitItem() != loaded) Unit
            viewModel.search("", "en")
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(2, sentKeys.size)
    }

    @Test
    fun retryAsksAgainAfterAFailure() = runTest {
        status = HttpStatusCode.TooManyRequests
        val viewModel = viewModel(buildKey = "bundled")

        viewModel.pickerState.test {
            viewModel.search("", "en")
            val limited = GifPickerState.Loaded(GiphySearchResult.RateLimited)
            while (awaitItem() != limited) Unit

            status = HttpStatusCode.OK
            viewModel.retry()
            while (awaitItem() != loaded) Unit
        }
        assertEquals(2, sentKeys.size)
    }

    private class FakeGifPrefs : GifPrefs {
        override val autoLoadEnabled = MutableStateFlow(true)
        override val userApiKey = MutableStateFlow("")

        override fun setAutoLoadEnabled(enabled: Boolean) {
            autoLoadEnabled.value = enabled
        }

        override fun setUserApiKey(key: String) {
            userApiKey.value = key
        }
    }
}
