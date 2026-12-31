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
package org.meshtastic.core.ui.component

import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.meshtastic.core.ui.theme.AppTheme
import org.meshtastic.core.ui.theme.MeshStyle
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class MeshThemeChoicesTest {
    @Test
    fun choosingKiekrUpdatesTheHostScheme() = runComposeUiTest {
        var primary = MeshStyle.Aurora.colors.primary
        setContent {
            var mode by remember { mutableIntStateOf(MeshStyle.Aurora.mode) }
            AppTheme(themeMode = mode) {
                primary = MaterialTheme.colorScheme.primary
                Surface(Modifier.width(288.dp)) { MeshThemeChoices(onChoose = { mode = it }) }
            }
        }
        onNodeWithText("Aurora").assertIsSelected()
        onNodeWithText("Kiekr").performClick().assertIsSelected()
        runOnIdle { assertEquals(MeshStyle.Kiekr.colors.primary, primary) }
    }
}
