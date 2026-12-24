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
package org.meshtastic.feature.messaging

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Button
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.common.util.MetricFormatter
import org.meshtastic.core.model.MessageRoute
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.message_routes_card_copy
import org.meshtastic.core.resources.message_routes_card_echo
import org.meshtastic.core.resources.message_routes_direct
import org.meshtastic.core.resources.message_routes_empty
import org.meshtastic.core.resources.message_routes_hops
import org.meshtastic.core.resources.message_routes_no_map
import org.meshtastic.core.resources.message_routes_title
import org.meshtastic.core.resources.message_routes_unknown_hops
import org.meshtastic.core.resources.message_routes_unknown_relays
import org.meshtastic.core.resources.message_routes_unplaced
import org.meshtastic.core.resources.traceroute
import org.meshtastic.core.ui.component.MainAppBar
import org.meshtastic.core.ui.util.LocalTracerouteMapProvider

/** The routes of one message as a list, the selected one drawn on the map above it. */
@Composable
internal fun MessageRoutesDialog(
    routes: List<MessageRoute>,
    names: RouteNames,
    plot: (MessageRoute) -> RouteMapPlot?,
    onDismiss: () -> Unit,
    onTraceroute: (() -> Unit)? = null,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                MainAppBar(
                    title = stringResource(Res.string.message_routes_title),
                    ourNode = null,
                    showNodeChip = false,
                    canNavigateUp = true,
                    onNavigateUp = onDismiss,
                    actions = {},
                    onClickChip = {},
                )
            },
            bottomBar = { onTraceroute?.let { TracerouteButton(it) } },
        ) { padding ->
            val modifier = Modifier.fillMaxSize().padding(padding)
            if (routes.isEmpty()) {
                Box(modifier = modifier, contentAlignment = Alignment.Center) {
                    Text(stringResource(Res.string.message_routes_empty), modifier = Modifier.padding(24.dp))
                }
            } else {
                RoutesWithMap(routes, names, plot, modifier)
            }
        }
    }
}

@Composable
private fun TracerouteButton(onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.navigationBarsPadding().fillMaxWidth().padding(16.dp)) {
        Text(stringResource(Res.string.traceroute))
    }
}

@Composable
private fun RoutesWithMap(
    routes: List<MessageRoute>,
    names: RouteNames,
    plot: (MessageRoute) -> RouteMapPlot?,
    modifier: Modifier = Modifier,
) {
    var picked by remember { mutableIntStateOf(0) }
    val selected = picked.coerceIn(routes.indices)
    Column(modifier = modifier) {
        RouteMap(plot(routes[selected]), Modifier.weight(1f).fillMaxWidth())
        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
            itemsIndexed(routes) { index, route ->
                RouteItem(index + 1, route, names, selected = index == selected, onClick = { picked = index })
            }
        }
    }
}

@Composable
private fun RouteMap(plot: RouteMapPlot?, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.Center) {
        if (plot == null) {
            Text(stringResource(Res.string.message_routes_no_map), modifier = Modifier.padding(16.dp))
        } else {
            // The map frames its route once, so each route gets a map of its own.
            key(plot.overlay) {
                LocalTracerouteMapProvider.current(
                    plot.overlay,
                    plot.positions,
                    { _, _ -> },
                    Modifier.weight(1f).fillMaxWidth(),
                )
            }
            if (plot.unplaced > 0) {
                Text(
                    text = stringResource(Res.string.message_routes_unplaced, plot.unplaced),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun RouteItem(number: Int, route: MessageRoute, names: RouteNames, selected: Boolean, onClick: () -> Unit) {
    val container = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface
    val signal =
        listOfNotNull(route.rssi?.let { MetricFormatter.rssi(it) }, route.snr?.let { MetricFormatter.snr(it, 1) })
            .joinToString(" · ")
    ListItem(
        headlineContent = {
            val card = if (names.isEcho) Res.string.message_routes_card_echo else Res.string.message_routes_card_copy
            Text(stringResource(card, number) + " · " + routeTitle(route))
        },
        supportingContent = {
            Column {
                Text(routeSteps(route, names))
                if (signal.isNotEmpty()) Text(signal, style = MaterialTheme.typography.labelMedium)
            }
        },
        colors = ListItemDefaults.colors(containerColor = container),
        modifier = Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
    )
}

@Composable
private fun routeTitle(route: MessageRoute): String = when (route.hopCount) {
    MessageRoute.UNKNOWN_HOPS -> stringResource(Res.string.message_routes_unknown_hops)
    0 -> stringResource(Res.string.message_routes_direct)
    else -> stringResource(Res.string.message_routes_hops, route.hopCount)
}

/** One line per step from the origin to the end. The relays nobody named are the oldest, so they come first. */
@Composable
private fun routeSteps(route: MessageRoute, names: RouteNames): String {
    val unknown =
        route.unknownRelays.takeIf { it > 0 }?.let { stringResource(Res.string.message_routes_unknown_relays, it) }
    return (listOf(names.origin) + listOfNotNull(unknown) + route.relays.map(names.relay) + names.destination)
        .joinToString("\n↓ ")
}
