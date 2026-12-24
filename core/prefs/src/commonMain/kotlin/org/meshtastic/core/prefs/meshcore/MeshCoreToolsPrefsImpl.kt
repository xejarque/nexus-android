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

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.koin.core.annotation.Single
import org.meshtastic.core.common.di.ApplicationCoroutineScope
import org.meshtastic.core.model.MeshCoreManualRoute
import org.meshtastic.core.model.RepeaterHistory
import org.meshtastic.core.model.RepeaterSample
import org.meshtastic.core.prefs.di.UiDataStore
import org.meshtastic.core.prefs.store.booleanPrefsKey
import org.meshtastic.core.prefs.store.stringPrefsKey
import org.meshtastic.core.prefs.store.stringSetPrefsKey
import org.meshtastic.core.repository.MeshCoreToolsPrefs

@Single
class MeshCoreToolsPrefsImpl(private val dataStore: UiDataStore, private val scope: ApplicationCoroutineScope) :
    MeshCoreToolsPrefs {
    override val manualRoutes: StateFlow<Map<String, MeshCoreManualRoute>> =
        dataStore.data.map { decodeRoutes(it[KEY_ROUTES].orEmpty()) }.stateIn(scope, SharingStarted.Eagerly, emptyMap())

    override val ignoredChannels: StateFlow<Set<String>> =
        dataStore.data.map { it[KEY_IGNORED].orEmpty() }.stateIn(scope, SharingStarted.Eagerly, emptySet())

    override val sosEnabled: StateFlow<Boolean> =
        dataStore.data.map { it[KEY_SOS] ?: false }.stateIn(scope, SharingStarted.Eagerly, false)

    override fun setManualRoute(keyHex: String, route: MeshCoreManualRoute?) {
        scope.launch {
            dataStore.edit { prefs ->
                val routes = decodeRoutes(prefs[KEY_ROUTES].orEmpty())
                prefs[KEY_ROUTES] = encodeRoutes(if (route == null) routes - keyHex else routes + (keyHex to route))
            }
        }
    }

    override fun ignoreChannel(name: String) {
        scope.launch { dataStore.edit { prefs -> prefs[KEY_IGNORED] = prefs[KEY_IGNORED].orEmpty() + name } }
    }

    override fun setSosEnabled(enabled: Boolean) {
        scope.launch { dataStore.edit { prefs -> prefs[KEY_SOS] = enabled } }
    }

    override fun history(keyHex: String): Flow<List<RepeaterSample>> =
        dataStore.data.map { RepeaterHistory.decode(it[historyKey(keyHex)].orEmpty()) }

    override fun addSample(keyHex: String, sample: RepeaterSample) {
        scope.launch {
            dataStore.edit { prefs ->
                val history = RepeaterHistory.decode(prefs[historyKey(keyHex)].orEmpty())
                prefs[historyKey(keyHex)] = RepeaterHistory.encode(RepeaterHistory.adding(history, sample))
            }
        }
    }

    private fun encodeRoutes(routes: Map<String, MeshCoreManualRoute>): String =
        routes.entries.joinToString("\n") { "${it.key}=${it.value.text()}" }

    private fun decodeRoutes(text: String): Map<String, MeshCoreManualRoute> = text
        .lines()
        .filter { "=" in it }
        .mapNotNull { line ->
            MeshCoreManualRoute.parse(line.substringAfter("="))?.let { line.substringBefore("=") to it }
        }
        .toMap()

    private fun historyKey(keyHex: String) = stringPrefsKey("meshcore-repeater-history-$keyHex")

    private companion object {
        val KEY_ROUTES = stringPrefsKey("meshcore-manual-routes")
        val KEY_IGNORED = stringSetPrefsKey("meshcore-ignored-channels")
        val KEY_SOS = booleanPrefsKey("sos-enabled")
    }
}
