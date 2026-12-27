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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.meshtastic.core.common.util.MeshCoreAnalyzer
import org.meshtastic.core.model.MeshCoreHashNames
import org.meshtastic.core.network.service.AnalyzerObservation
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.analyzer_direct
import org.meshtastic.core.resources.analyzer_hops
import org.meshtastic.core.resources.analyzer_loading
import org.meshtastic.core.resources.analyzer_not_found
import org.meshtastic.core.resources.analyzer_observers
import org.meshtastic.core.resources.analyzer_offline
import org.meshtastic.core.resources.analyzer_open_browser
import org.meshtastic.core.resources.analyzer_open_channel
import org.meshtastic.core.resources.analyzer_open_map
import org.meshtastic.core.resources.analyzer_open_map_hint
import org.meshtastic.core.resources.analyzer_open_packet
import org.meshtastic.core.resources.analyzer_open_trace
import org.meshtastic.core.resources.analyzer_reach
import org.meshtastic.core.resources.analyzer_replay
import org.meshtastic.core.resources.analyzer_totals
import org.meshtastic.core.resources.analyzer_view
import org.meshtastic.core.resources.close
import org.meshtastic.core.resources.retry
import org.meshtastic.core.ui.icon.Close
import org.meshtastic.core.ui.icon.MeshtasticIcons
import org.meshtastic.core.ui.util.EmbeddedWebPage
import org.meshtastic.core.ui.util.isEmbeddedWebSupported
import org.meshtastic.core.ui.util.rememberOpenUrl

/** An analyzer page shown inside the app, with what has to be clicked on it. */
private data class Page(val url: String, val click: String)

/** How far the message [query] went according to the analyzer, with links to what it can show of it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MessageAnalyzerSheet(
    query: AnalyzerQuery,
    names: MeshCoreHashNames,
    onDismiss: () -> Unit,
    viewModel: MessageAnalyzerViewModel = koinViewModel(),
) {
    // Counts the retries, so that each one looks again.
    var attempt by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(query, attempt) { viewModel.load(query) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val openUrl = rememberOpenUrl()
    // Saved as two strings so the page survives a rotation.
    var pageUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var pageClick by rememberSaveable { mutableStateOf("") }
    val openPage: (Page) -> Unit = { page ->
        if (isEmbeddedWebSupported) {
            pageClick = page.click
            pageUrl = page.url
        } else {
            openUrl(page.url)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        AnalyzerContent(
            state = state,
            channel = query.channel,
            names = names,
            onRetry = { attempt++ },
            onOpenUrl = openUrl,
            onOpenPage = openPage,
        )
    }
    pageUrl?.let { url -> PageDialog(Page(url, pageClick), onOpenUrl = openUrl, onDismiss = { pageUrl = null }) }
}

@Composable
private fun AnalyzerContent(
    state: AnalyzerState,
    channel: String,
    names: MeshCoreHashNames,
    onRetry: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenPage: (Page) -> Unit,
) {
    LazyColumn(modifier = Modifier.fillMaxWidth()) {
        item {
            Text(
                stringResource(Res.string.analyzer_view),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        when (state) {
            AnalyzerState.Loading -> item { Waiting() }

            AnalyzerState.Unreachable,
            AnalyzerState.NotFound,
            ->
                item {
                    val reason =
                        if (state == AnalyzerState.NotFound) {
                            Res.string.analyzer_not_found
                        } else {
                            Res.string.analyzer_offline
                        }
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Text(stringResource(reason))
                        TextButton(onClick = onRetry) { Text(stringResource(Res.string.retry)) }
                    }
                }

            is AnalyzerState.Found -> {
                item { Summary(state.observations) }
                item { Links(state.packetHash, onOpenUrl, onOpenPage) }
            }
        }
        item {
            Link(stringResource(Res.string.analyzer_open_channel)) { onOpenUrl(MeshCoreAnalyzer.channelUrl(channel)) }
        }
        if (state is AnalyzerState.Found) {
            item {
                Text(
                    stringResource(Res.string.analyzer_observers),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            items(longestPathPerObserver(state.observations)) { observation -> ObserverRow(observation, names) }
        }
    }
}

@Composable
private fun Waiting() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator()
        Text(stringResource(Res.string.analyzer_loading))
    }
}

@Composable
private fun Summary(observations: List<AnalyzerObservation>) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(
            stringResource(
                Res.string.analyzer_totals,
                observations.size,
                observations.distinctBy { it.observer }.size,
            ),
        )
        Text(
            stringResource(
                Res.string.analyzer_reach,
                observations.distinctBy { it.path }.size,
                observations.maxOf { it.path.size },
            ),
        )
    }
}

@Composable
private fun Links(hash: String, onOpenUrl: (String) -> Unit, onOpenPage: (Page) -> Unit) {
    Column {
        Link(stringResource(Res.string.analyzer_replay)) {
            onOpenPage(Page(MeshCoreAnalyzer.packetUrl(hash), MeshCoreAnalyzer.REPLAY_SELECTOR))
        }
        Link(
            stringResource(Res.string.analyzer_open_map),
            hint = if (isEmbeddedWebSupported) null else stringResource(Res.string.analyzer_open_map_hint),
        ) {
            onOpenPage(Page(MeshCoreAnalyzer.mapUrl(hash), MeshCoreAnalyzer.SHOW_ALL_ROUTES_SELECTOR))
        }
        Link(stringResource(Res.string.analyzer_open_packet)) { onOpenUrl(MeshCoreAnalyzer.packetUrl(hash)) }
        Link(stringResource(Res.string.analyzer_open_trace)) { onOpenUrl(MeshCoreAnalyzer.traceUrl(hash)) }
    }
}

@Composable
private fun Link(label: String, hint: String? = null, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(label) },
        supportingContent = hint?.let { { Text(it) } },
        modifier = Modifier.clickable(onClickLabel = label, role = Role.Button, onClick = onClick),
    )
}

/** One row per observer, with the longest way a copy reached it; the farthest first. */
internal fun longestPathPerObserver(observations: List<AnalyzerObservation>): List<AnalyzerObservation> = observations
    .groupBy { it.observer }
    .map { (_, copies) -> copies.maxBy { it.path.size } }
    .sortedByDescending { it.path.size }

@Composable
private fun ObserverRow(observation: AnalyzerObservation, names: MeshCoreHashNames) {
    val hops =
        if (observation.path.isEmpty()) {
            stringResource(Res.string.analyzer_direct)
        } else {
            stringResource(Res.string.analyzer_hops, observation.path.size)
        }
    ListItem(
        overlineContent = { Text(listOfNotNull(observation.region, hops).joinToString(" · ")) },
        headlineContent = { Text(observation.observer) },
        supportingContent =
        observation.path
            .takeIf { it.isNotEmpty() }
            ?.let { path -> { Text(path.joinToString(" → ") { names.label(it.lowercase()) }) } },
    )
}

@Composable
private fun PageDialog(page: Page, onOpenUrl: (String) -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) {
                        Icon(MeshtasticIcons.Close, contentDescription = stringResource(Res.string.close))
                    }
                    Box(modifier = Modifier.weight(1f))
                    TextButton(onClick = { onOpenUrl(page.url) }) {
                        Text(stringResource(Res.string.analyzer_open_browser))
                    }
                }
                EmbeddedWebPage(url = page.url, clickOnLoad = page.click, modifier = Modifier.fillMaxSize())
            }
        }
    }
}
