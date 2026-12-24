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
package org.meshtastic.feature.node.list

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.hop_histogram_title
import org.meshtastic.core.resources.node_list_help_title
import org.meshtastic.core.resources.overflow_menu
import org.meshtastic.core.resources.traceroutes
import org.meshtastic.core.resources.traffic_stats
import org.meshtastic.core.ui.icon.BarChart
import org.meshtastic.core.ui.icon.Chart
import org.meshtastic.core.ui.icon.Info
import org.meshtastic.core.ui.icon.MeshtasticIcons
import org.meshtastic.core.ui.icon.More
import org.meshtastic.core.ui.icon.Route

@Composable
internal fun NodeToolsMenu(onRoutes: () -> Unit, onTraffic: () -> Unit, onHistogram: () -> Unit, onHelp: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(MeshtasticIcons.More, stringResource(Res.string.overflow_menu))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            listOf(
                Triple(Res.string.traceroutes, MeshtasticIcons.Route, onRoutes),
                Triple(Res.string.traffic_stats, MeshtasticIcons.Chart, onTraffic),
                Triple(Res.string.hop_histogram_title, MeshtasticIcons.BarChart, onHistogram),
                Triple(Res.string.node_list_help_title, MeshtasticIcons.Info, onHelp),
            )
                .forEach { (label, icon, action) ->
                    DropdownMenuItem(
                        text = { Text(stringResource(label)) },
                        leadingIcon = { Icon(icon, null) },
                        onClick = {
                            expanded = false
                            action()
                        },
                    )
                }
        }
    }
}
