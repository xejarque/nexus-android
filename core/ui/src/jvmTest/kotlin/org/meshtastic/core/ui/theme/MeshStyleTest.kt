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
package org.meshtastic.core.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.meshtastic.core.repository.DEFAULT_THEME
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MeshStyleTest {
    @Test
    fun defaultsAndExistingModesHaveDistinctIds() {
        assertEquals(MeshStyle.Kiekr, MeshStyle.forMode(DEFAULT_THEME))
        // Stored by everyone who picked Minimal, so it must not move with the default.
        assertEquals(MeshStyle.Minimal, MeshStyle.forMode(106))
        assertEquals(MeshStyle.Aurora, MeshStyle.forMode(101))
        listOf(-1, MODE_LIGHT, MODE_DARK, MODE_DYNAMIC).forEach { assertNull(MeshStyle.forMode(it)) }
        MeshStyle.entries.forEach { assertEquals(it, MeshStyle.forMode(it.mode)) }
    }

    @Test
    fun textRemainsLegibleOnBubblesAndSurfaces() {
        MeshStyle.entries.forEach { style ->
            with(style.colors) {
                contrast(primary, onPrimary)
                contrast(surface, onSurface)
                contrast(surfaceContainerHigh, onSurface)
                contrast(surfaceContainerHigh, onSurfaceVariant)
                contrast(primaryContainer, onPrimaryContainer)
                contrast(secondaryContainer, onSecondaryContainer)
                contrast(surface, primary)
            }
        }
    }

    private fun contrast(background: Color, foreground: Color) {
        val a = foreground.luminance()
        val b = background.luminance()
        assertTrue((maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f) >= 4.5f, "$background / $foreground")
    }
}
