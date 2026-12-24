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
package org.meshtastic.core.prefs.meshcore

import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.core.annotation.Single
import org.meshtastic.core.common.di.ApplicationCoroutineScope
import org.meshtastic.core.prefs.di.UiDataStore
import org.meshtastic.core.prefs.store.stringSetPrefsKey
import org.meshtastic.core.repository.PanelPreferences

@Single
class PanelPreferencesImpl(private val store: UiDataStore, private val scope: ApplicationCoroutineScope) :
    PanelPreferences {
    private val key = stringSetPrefsKey("meshtacore_panel")
    override val options = store.data.map { it[key].orEmpty() }

    override fun save(options: Set<String>) {
        scope.launch { store.edit { it[key] = options } }
    }
}
