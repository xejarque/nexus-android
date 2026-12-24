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

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.meshtacore_mark
import org.meshtastic.core.ui.theme.LocalMeshThemeMode
import org.meshtastic.core.ui.theme.MeshStyle

private val logoBackground = Color(0xFF19253D)

@Composable
internal fun MeshBrand(modifier: Modifier = Modifier) {
    Image(
        painterResource(Res.drawable.meshtacore_mark),
        null,
        modifier.padding(start = 8.dp).size(38.dp).background(logoBackground, RoundedCornerShape(12.dp)).padding(5.dp),
    )
}

@Composable
internal fun Modifier.meshHeader(): Modifier {
    val style = MeshStyle.forMode(LocalMeshThemeMode.current)
    val colors = MaterialTheme.colorScheme
    return if (style == null || style == MeshStyle.Kiekr || style.minimal) {
        background(colors.surface)
    } else {
        background(Brush.horizontalGradient(listOf(colors.primaryContainer, colors.surface, colors.secondaryContainer)))
    }
}
