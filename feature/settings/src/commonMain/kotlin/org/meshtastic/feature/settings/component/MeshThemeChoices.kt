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
package org.meshtastic.feature.settings.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.mc_style_modes
import org.meshtastic.core.resources.mc_style_title
import org.meshtastic.core.ui.icon.Check
import org.meshtastic.core.ui.icon.MeshtasticIcons
import org.meshtastic.core.ui.theme.LocalMeshThemeMode
import org.meshtastic.core.ui.theme.MeshStyle

@Composable
internal fun MeshThemeChoices(onChoose: (Int) -> Unit) {
    val current = LocalMeshThemeMode.current
    Column(
        Modifier.verticalScroll(rememberScrollState()).selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(stringResource(Res.string.mc_style_title), style = MaterialTheme.typography.labelLarge)
        MeshStyle.entries.forEach { style ->
            StyleSample(style, current == style.mode) { onChoose(style.mode) }
        }
        Text(
            stringResource(Res.string.mc_style_modes),
            Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.labelLarge,
        )
        ThemeOption.entries.forEach { option ->
            val selected = option.mode == current
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(selected, role = Role.RadioButton) {
                    onChoose(option.mode)
                },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RadioButton(selected, onClick = null)
                Text(stringResource(option.label))
            }
        }
    }
}

@Composable
private fun StyleSample(style: MeshStyle, selected: Boolean, onSelect: () -> Unit) {
    val colors = style.colors
    val shape = MaterialTheme.shapes.large
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(
                Brush.horizontalGradient(listOf(colors.surface, colors.primaryContainer, colors.secondaryContainer)),
            )
            .then(if (selected) Modifier.border(2.dp, colors.primary, shape) else Modifier)
            .selectable(selected, role = Role.RadioButton, onClick = onSelect)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            stringResource(style.label),
            Modifier.weight(1f),
            color = colors.onSurface,
            style = MaterialTheme.typography.titleMedium,
        )
        listOf(colors.tertiary, colors.secondary, colors.primary).forEach { color ->
            Box(Modifier.size(20.dp).background(color, CircleShape), contentAlignment = Alignment.Center) {
                if (selected && color == colors.primary) {
                    Icon(MeshtasticIcons.Check, null, Modifier.size(16.dp), colors.onPrimary)
                }
            }
        }
    }
}
