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

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.model.MeshCoreHashNames
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.jencore_type_count
import org.meshtastic.core.resources.packets_pause
import org.meshtastic.core.resources.packets_paused
import org.meshtastic.core.resources.packets_repeater
import org.meshtastic.core.resources.packets_repeaters_picked

private const val MENU_HEIGHT = 360

/** Freezes the list so it can be read while traffic keeps arriving; paused, it counts what is waiting. */
@Composable
internal fun PauseChip(paused: Boolean, waiting: Int, onToggle: () -> Unit) {
    FilterChip(
        selected = paused,
        onClick = onToggle,
        label = {
            Text(
                if (paused) {
                    stringResource(Res.string.packets_paused, waiting)
                } else {
                    stringResource(Res.string.packets_pause)
                },
            )
        },
    )
}

/** Picks the repeaters to follow from those in the log. */
@Composable
internal fun RepeaterFilterChip(
    repeaters: List<Pair<String, Int>>,
    names: MeshCoreHashNames,
    picked: Set<String>,
    onPick: (Set<String>) -> Unit,
) {
    if (repeaters.isEmpty() && picked.isEmpty()) return
    var open by remember { mutableStateOf(false) }
    FilterChip(
        selected = picked.isNotEmpty(),
        onClick = { open = true },
        label = {
            Text(
                if (picked.isEmpty()) {
                    stringResource(Res.string.packets_repeater)
                } else {
                    stringResource(Res.string.packets_repeaters_picked, picked.size)
                },
            )
        },
    )
    DropdownMenu(
        expanded = open,
        onDismissRequest = { open = false },
        modifier = Modifier.heightIn(max = MENU_HEIGHT.dp),
    ) {
        repeaters.forEach { (hash, count) ->
            val name = names.nameOf(hash)?.let { "$it ($hash)" } ?: hash
            DropdownMenuItem(
                text = {
                    Text(
                        (if (hash in picked) "✓ " else "") + stringResource(Res.string.jencore_type_count, name, count),
                    )
                },
                onClick = { onPick(if (hash in picked) picked - hash else picked + hash) },
            )
        }
    }
}
