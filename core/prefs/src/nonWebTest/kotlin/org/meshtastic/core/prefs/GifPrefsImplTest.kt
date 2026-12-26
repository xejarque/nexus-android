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
package org.meshtastic.core.prefs

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path
import org.meshtastic.core.common.di.ApplicationCoroutineScope
import org.meshtastic.core.prefs.di.asUiDataStore
import org.meshtastic.core.prefs.gif.GifPrefsImpl
import org.meshtastic.core.prefs.store.PrefsStore
import org.meshtastic.core.prefs.store.asPrefsStore
import org.meshtastic.core.prefs.store.booleanPrefsKey
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class GifPrefsImplTest {
    private lateinit var tmpDir: Path
    private lateinit var testScope: TestScope

    @BeforeTest
    fun setup() {
        testScope = TestScope(StandardTestDispatcher())
        tmpDir = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "gifPrefsTest-${Uuid.random()}"
        FileSystem.SYSTEM.createDirectories(tmpDir)
    }

    @AfterTest
    fun tearDown() {
        testScope.cancel()
        FileSystem.SYSTEM.deleteRecursively(tmpDir)
    }

    private fun store(): PrefsStore = PreferenceDataStoreFactory.createWithPath(
        scope = testScope,
        produceFile = { tmpDir / "ui.preferences_pb" },
    )
        .asPrefsStore()

    private fun applicationScope(scope: CoroutineScope): ApplicationCoroutineScope =
        object : ApplicationCoroutineScope, CoroutineScope by scope {}

    @Test
    fun `a received gif waits for a tap until the user says otherwise`() = testScope.runTest {
        val prefs = GifPrefsImpl(store().asUiDataStore(), applicationScope(backgroundScope))
        runCurrent()

        assertEquals(false, prefs.autoLoadEnabled.value)
    }

    @Test
    fun `a saved choice to load gifs by itself is kept`() = testScope.runTest {
        val dataStore = store()
        dataStore.edit { it[booleanPrefsKey("gif-auto-load")] = true }

        val prefs = GifPrefsImpl(dataStore.asUiDataStore(), applicationScope(backgroundScope))

        assertEquals(true, prefs.autoLoadEnabled.first { it })
    }
}
