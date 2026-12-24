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

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.meshtastic.core.repository.PanelPreferences
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.companion
import org.meshtastic.core.resources.done
import org.meshtastic.core.resources.jencore_files
import org.meshtastic.core.resources.jencore_packets
import org.meshtastic.core.resources.mc_panel_contacts
import org.meshtastic.core.resources.mc_panel_edit
import org.meshtastic.core.resources.mc_panel_packets
import org.meshtastic.core.resources.mc_panel_show
import org.meshtastic.core.resources.mc_panel_tabs
import org.meshtastic.core.resources.mc_panel_title
import org.meshtastic.core.resources.mc_panel_traffic
import org.meshtastic.core.resources.meshtacore_mark
import org.meshtastic.core.resources.nexus
import org.meshtastic.core.resources.reset
import org.meshtastic.core.ui.icon.ChevronRight
import org.meshtastic.core.ui.icon.MeshtasticIcons

private const val BAR_WIDTH = 0.7f
private const val EMPTY_ALPHA = 0.3f
private const val PANEL = -1
private const val MINUTE = 60_000L
private const val WINDOW = 15
private const val HIDE_GRAPH = "hideGraph"
private val tabs = listOf("contacts", "packets", "files", "nexus")

private val titles
    get() = listOf(Res.string.companion, Res.string.jencore_packets, Res.string.jencore_files, Res.string.nexus)

internal fun trafficBins(times: List<Long>, now: Long): List<Int> {
    val counts = IntArray(WINDOW)
    for (time in times) {
        val age = now - time
        if (age in 0 until WINDOW * MINUTE) counts[WINDOW - 1 - (age / MINUTE).toInt()]++
    }
    return counts.toList()
}

internal fun visiblePanelTabs(options: Set<String>) = listOf(PANEL) + tabs.indices.filter { tabs[it] !in options }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PanelLayout(contacts: Int, rows: List<JenCorePacketRow>, now: Long, content: @Composable (Int) -> Unit) {
    val prefs = koinInject<PanelPreferences>()
    val stored by prefs.options.collectAsStateWithLifecycle(null)
    val options = stored ?: return
    val visible = visiblePanelTabs(options)
    var selected by rememberSaveable { mutableIntStateOf(if (0 in visible) 0 else PANEL) }
    val current = selected.takeIf { it in visible } ?: PANEL
    Column {
        PrimaryScrollableTabRow(selectedTabIndex = visible.indexOf(current), edgePadding = 0.dp) {
            visible.forEach { id ->
                Tab(
                    selected = current == id,
                    onClick = { selected = id },
                    text = {
                        Text(stringResource(if (id == PANEL) Res.string.mc_panel_title else titles[id]))
                    },
                )
            }
        }
        if (current == PANEL) {
            val bins = remember(rows, now) { trafficBins(rows.map { it.time }, now) }
            PanelBody(contacts, bins, options, prefs::save) { selected = it }
        } else {
            content(current)
        }
    }
}

@Composable
internal fun PanelBody(
    contacts: Int,
    bins: List<Int>,
    options: Set<String>,
    save: (Set<String>) -> Unit,
    open: (Int) -> Unit,
) {
    var editing by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = MaterialTheme.shapes.extraLarge,
            ) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(painterResource(Res.drawable.meshtacore_mark), null, Modifier.size(48.dp))
                        Text("MeshtaCore", style = MaterialTheme.typography.headlineSmall)
                    }
                    if (HIDE_GRAPH !in options) TrafficGraph(bins)
                }
            }
            if (editing) {
                PanelEditor(options, save)
            } else {
                tabs.forEachIndexed { index, key ->
                    if (key !in options) {
                        Card(onClick = { open(index) }) {
                            ListItem(
                                headlineContent = { Text(stringResource(titles[index])) },
                                trailingContent = { Icon(MeshtasticIcons.ChevronRight, null) },
                                supportingContent =
                                when (index) {
                                    0 -> {
                                        { Text(stringResource(Res.string.mc_panel_contacts) + " · $contacts") }
                                    }

                                    1 -> {
                                        { Text(stringResource(Res.string.mc_panel_packets) + " · ${bins.sum()}") }
                                    }

                                    else -> null
                                },
                            )
                        }
                    }
                }
            }
            Button(onClick = { editing = !editing }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(if (editing) Res.string.done else Res.string.mc_panel_edit))
            }
        }
    }
}

@Composable
private fun TrafficGraph(bins: List<Int>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(Res.string.mc_panel_traffic) + " · ${bins.sum()}",
            style = MaterialTheme.typography.titleMedium,
        )
        val accent = MaterialTheme.colorScheme.primary
        Canvas(Modifier.fillMaxWidth().height(64.dp)) {
            val step = size.width / bins.size
            val peak = bins.max().coerceAtLeast(1)
            bins.forEachIndexed { index, value ->
                val height = (size.height * value / peak).coerceAtLeast(2.dp.toPx())
                drawRoundRect(
                    color =
                    if (value == 0) {
                        accent.copy(alpha = EMPTY_ALPHA)
                    } else {
                        accent
                    },
                    topLeft = Offset(step * index, size.height - height),
                    size = Size(step * BAR_WIDTH, height),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                )
            }
        }
    }
}

@Composable
private fun PanelEditor(options: Set<String>, save: (Set<String>) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PanelToggle(stringResource(Res.string.mc_panel_show), HIDE_GRAPH, options, save)
        Text(stringResource(Res.string.mc_panel_tabs), style = MaterialTheme.typography.titleMedium)
        tabs.forEachIndexed { index, key -> PanelToggle(stringResource(titles[index]), key, options, save) }
        TextButton(onClick = { save(emptySet()) }) { Text(stringResource(Res.string.reset)) }
    }
}

@Composable
private fun PanelToggle(label: String, key: String, options: Set<String>, save: (Set<String>) -> Unit) {
    val enabled = key !in options
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(enabled, role = Role.Switch) {
            save(if (it) options - key else options + key)
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f))
        Switch(checked = enabled, onCheckedChange = null)
    }
}
