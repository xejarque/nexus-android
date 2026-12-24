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
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.meshtastic.core.model.MeshProfile
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class MeshProfileSelectorUiTest {
    @Test
    fun eachNetworkOwnsItsUnreadCountAndSelectedState() = runComposeUiTest {
        val selected = mutableStateOf(MeshProfile.MESHTASTIC)
        setContent {
            MeshProfileSelector(
                selected.value,
                mapOf(MeshProfile.MESHCORE to 123, MeshProfile.MESHTASTIC to 3),
                { selected.value = it },
            )
        }
        val mt = onNodeWithText("MT")
        val mc = onNodeWithText("MC")
        mt.assertIsSelected().assertHeightIsAtLeast(48.dp)
        mc.assertIsNotSelected().assertHeightIsAtLeast(48.dp)
        onNode(hasText("MT") and hasText("3")).assertExists()
        onNode(hasText("MC") and hasText("99+")).assertExists()
        mc.performClick()
        mc.assertIsSelected()
        mt.assertIsNotSelected()
        assertEquals(MeshProfile.MESHCORE, selected.value)
        mt.performClick()
        assertEquals(MeshProfile.MESHTASTIC, selected.value)
    }
}
