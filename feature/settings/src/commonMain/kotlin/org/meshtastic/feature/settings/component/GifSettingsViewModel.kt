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
package org.meshtastic.feature.settings.component

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.StateFlow
import org.koin.core.annotation.KoinViewModel
import org.meshtastic.core.repository.GifPrefs

@KoinViewModel
class GifSettingsViewModel(private val gifPrefs: GifPrefs) : ViewModel() {
    val autoLoad: StateFlow<Boolean> = gifPrefs.autoLoadEnabled

    val userApiKey: StateFlow<String> = gifPrefs.userApiKey

    fun setAutoLoad(enabled: Boolean) = gifPrefs.setAutoLoadEnabled(enabled)

    fun setUserApiKey(key: String) = gifPrefs.setUserApiKey(key)
}
