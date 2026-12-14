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

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.meshtastic.core.model.MeshProfile
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class MeshProfileSelectorUiTest {
    @Test
    fun profilesExposeSelectionAndKeepLargeCountsCompact() = runComposeUiTest {
        val selected = mutableStateOf(MeshProfile.MESHTASTIC)
        setContent {
            MeshProfileSelector(selected.value, mapOf(MeshProfile.MESHCORE to 123), { selected.value = it })
        }
        val tabs = onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
        tabs.assertCountEquals(2)
        tabs[0].assertIsSelected().assertHeightIsAtLeast(48.dp)
        tabs[1].assertHeightIsAtLeast(48.dp).performClick()
        tabs[1].assertIsSelected()
        onNodeWithText("99+", useUnmergedTree = true).assertExists()
    }
}
