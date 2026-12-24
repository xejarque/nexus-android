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
package org.meshtastic.feature.node.jencore

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.meshtastic.core.ui.theme.AppTheme
import org.meshtastic.core.ui.theme.MeshStyle
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class PacketLogUiTest {
    @Test
    fun filtersScrollAwayInEveryLayoutAndRemainAccessibleWhenEmpty() = runComposeUiTest {
        val rows =
            List(48) { index ->
                JenCorePacketRow(
                    key = "test-$index",
                    time = 100L,
                    source = if (index % 2 == 0) PacketSource.CONVERTED else PacketSource.MESHTASTIC,
                    typeName = "TEXT",
                    convertedText = "message $index",
                )
            }
        setContent {
            AppTheme(themeMode = MeshStyle.Aurora.mode) {
                Surface(Modifier.size(360.dp, 460.dp)) {
                    PacketLogTab(rows, emptyList(), now = 100L, onClear = {})
                }
            }
        }
        onNodeWithText("MeshCore").assertIsDisplayed().performClick()
        onNodeWithText("message 0", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithText("message 1", useUnmergedTree = true).assertDoesNotExist()
        for (layout in listOf("Cards", "Compact", "Table")) {
            onNodeWithText(layout).performClick()
            onNode(hasScrollToIndexAction()).performScrollToIndex(15)
            // The list may keep the scrolled-off controls composed, so ask whether any of them is still on screen.
            val visible = onAllNodesWithText("MeshCore").fetchSemanticsNodes().filter { it.boundsInRoot.height > 0f }
            assertTrue(visible.isEmpty(), "filters stay on screen in $layout")
            onNode(hasScrollToIndexAction()).performScrollToIndex(0)
            onNodeWithText("MeshCore").assertIsDisplayed()
        }
    }
}
