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
package org.meshtastic.core.prefs.gif

import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.koin.core.annotation.Single
import org.meshtastic.core.common.di.ApplicationCoroutineScope
import org.meshtastic.core.prefs.di.UiDataStore
import org.meshtastic.core.prefs.store.booleanPrefsKey
import org.meshtastic.core.prefs.store.stringPrefsKey
import org.meshtastic.core.repository.GifPrefs

@Single
class GifPrefsImpl(private val dataStore: UiDataStore, private val scope: ApplicationCoroutineScope) : GifPrefs {
    override val autoLoadEnabled: StateFlow<Boolean> =
        dataStore.data
            .map { it[KEY_AUTO_LOAD] ?: AUTO_LOAD_BY_DEFAULT }
            .stateIn(scope, SharingStarted.Eagerly, false) // Nothing is fetched before the saved choice is read.

    override val userApiKey: StateFlow<String> =
        dataStore.data.map { it[KEY_USER_API_KEY].orEmpty() }.stateIn(scope, SharingStarted.Eagerly, "")

    override fun setAutoLoadEnabled(enabled: Boolean) {
        scope.launch { dataStore.edit { prefs -> prefs[KEY_AUTO_LOAD] = enabled } }
    }

    override fun setUserApiKey(key: String) {
        scope.launch { dataStore.edit { prefs -> prefs[KEY_USER_API_KEY] = key.trim() } }
    }

    private companion object {
        // Loading a GIF shows Giphy the phone's address, and anyone on a channel can send one; the setting turns it
        // off.
        const val AUTO_LOAD_BY_DEFAULT = true
        val KEY_AUTO_LOAD = booleanPrefsKey("gif-auto-load")
        val KEY_USER_API_KEY = stringPrefsKey("giphy-user-api-key")
    }
}
