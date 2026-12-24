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

import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class MeshtaPanelUiTest {
    @Test
    fun hidingPacketsKeepsFilesDestination() = runComposeUiTest {
        var opened = -1
        setContent {
            var options by remember { mutableStateOf(emptySet<String>()) }
            MaterialTheme {
                Surface(Modifier.width(360.dp)) {
                    PanelBody(12, listOf(1, 2, 0, 3, 5, 1, 2, 7, 3, 1, 4, 5, 8, 3, 2), options, { options = it }) {
                        opened = it
                    }
                }
            }
        }
        onNodeWithText("Customize").performScrollTo().performClick()
        onNodeWithText("Packets").performScrollTo().performClick()
        onNodeWithText("Done").performScrollTo().performClick()
        onNodeWithText("Packets").assertDoesNotExist()
        onNodeWithText("Files").performScrollTo().performClick()
        assertEquals(2, opened)
    }
}
