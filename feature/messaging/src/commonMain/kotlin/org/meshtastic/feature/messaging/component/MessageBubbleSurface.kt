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
package org.meshtastic.feature.messaging.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape

/** Keep nested links and radio metadata legible on a saturated sent bubble. */
@Composable
internal fun MessageBubbleSurface(
    outgoing: Boolean,
    color: Color,
    contentColor: Color,
    shape: Shape,
    border: BorderStroke?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(modifier = modifier, color = color, contentColor = contentColor, shape = shape, border = border) {
        if (outgoing) {
            val colors = MaterialTheme.colorScheme
            val bubble =
                remember(colors) {
                    colors.copy(surface = color, onSurfaceVariant = contentColor, primary = contentColor)
                }
            MaterialTheme(colorScheme = bubble, content = content)
        } else {
            content()
        }
    }
}
