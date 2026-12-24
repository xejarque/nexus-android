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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import org.koin.core.annotation.KoinViewModel
import org.meshtastic.core.common.BuildConfigProvider
import org.meshtastic.core.repository.GifPrefs

/** What the GIF picker shows below its search box. */
sealed interface GifPickerState {
    data object Loading : GifPickerState

    /** Neither the build nor the user provides a Giphy key. */
    data object MissingKey : GifPickerState

    data class Loaded(val result: GiphySearchResult) : GifPickerState
}

private data class SearchRequest(val query: String, val language: String, val attempt: Int = 0)

private data class KeyedRequest(val request: SearchRequest, val apiKey: String)

@OptIn(ExperimentalCoroutinesApi::class)
@KoinViewModel
class GifViewModel(gifPrefs: GifPrefs, buildConfig: BuildConfigProvider, private val giphyClient: GiphyClient) :
    ViewModel() {
    private val bundledKey = buildConfig.giphyApiKey

    /** Whether received GIFs download without a tap. */
    val autoLoad: StateFlow<Boolean> = gifPrefs.autoLoadEnabled

    private val searchRequest = MutableStateFlow<SearchRequest?>(null)

    /** Successful searches, so typing back and forth does not spend the key's small allowance. */
    private val found = mutableMapOf<KeyedRequest, GiphySearchResult.Found>()

    val pickerState: StateFlow<GifPickerState> =
        combine(searchRequest.filterNotNull(), gifPrefs.userApiKey) { request, userKey ->
            KeyedRequest(request, userKey.ifBlank { bundledKey })
        }
            .distinctUntilChanged()
            .transformLatest { keyed ->
                val cached = found[keyed.copy(request = keyed.request.copy(attempt = 0))]
                when {
                    keyed.apiKey.isBlank() -> emit(GifPickerState.MissingKey)

                    cached != null -> emit(GifPickerState.Loaded(cached))

                    else -> {
                        emit(GifPickerState.Loading)
                        emit(GifPickerState.Loaded(fetch(keyed)))
                    }
                }
            }
            // Lazily, not while subscribed: reopening the picker must not repeat the last request.
            .stateIn(viewModelScope, SharingStarted.Lazily, GifPickerState.Loading)

    fun search(query: String, language: String) {
        searchRequest.value = SearchRequest(query.trim(), language)
    }

    fun retry() {
        searchRequest.value = searchRequest.value?.let { it.copy(attempt = it.attempt + 1) }
    }

    private suspend fun fetch(keyed: KeyedRequest): GiphySearchResult {
        val request = keyed.request
        if (request.query.isNotEmpty()) delay(TYPING_PAUSE_MS)
        val result = giphyClient.search(request.query, keyed.apiKey, request.language)
        if (result is GiphySearchResult.Found) found[keyed.copy(request = request.copy(attempt = 0))] = result
        return result
    }

    private companion object {
        const val TYPING_PAUSE_MS = 500L
    }
}
