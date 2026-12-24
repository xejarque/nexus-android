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
package org.meshtastic.feature.node.jencore.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.meshtastic.core.common.util.MetricFormatter
import org.meshtastic.core.model.MeshCoreManualRoute
import org.meshtastic.core.model.RawTunnelContact
import org.meshtastic.core.model.RepeaterPing
import org.meshtastic.core.model.RepeaterPingSummary
import org.meshtastic.core.repository.MeshCoreToolsPrefs
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.cancel
import org.meshtastic.core.resources.close
import org.meshtastic.core.resources.meshcore_ping
import org.meshtastic.core.resources.meshcore_ping_again
import org.meshtastic.core.resources.meshcore_ping_line
import org.meshtastic.core.resources.meshcore_ping_lost
import org.meshtastic.core.resources.meshcore_ping_not_sent
import org.meshtastic.core.resources.meshcore_ping_running
import org.meshtastic.core.resources.meshcore_ping_summary
import org.meshtastic.core.resources.meshcore_ping_title
import org.meshtastic.core.resources.meshcore_route
import org.meshtastic.core.resources.meshcore_route_automatic
import org.meshtastic.core.resources.meshcore_route_help
import org.meshtastic.core.resources.meshcore_route_invalid
import org.meshtastic.core.resources.meshcore_route_manual
import org.meshtastic.core.resources.meshcore_route_title
import org.meshtastic.core.resources.save

/** The route and, for repeaters, ping buttons of a MeshCore contact, with their dialogs. */
@Composable
internal fun ContactToolsButtons(contact: RawTunnelContact, canPing: Boolean) {
    var editingRoute by rememberSaveable { mutableStateOf(false) }
    var pinging by rememberSaveable { mutableStateOf(false) }
    val prefs = koinInject<MeshCoreToolsPrefs>()
    val routes by prefs.manualRoutes.collectAsStateWithLifecycle()
    val route = routes[contact.publicKey.hex()]
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { editingRoute = true }) {
            val label = if (route == null) Res.string.meshcore_route else Res.string.meshcore_route_manual
            Text(stringResource(label))
        }
        if (canPing) {
            OutlinedButton(onClick = { pinging = true }) { Text(stringResource(Res.string.meshcore_ping)) }
        }
    }
    if (editingRoute) {
        RouteDialog(
            contact = contact,
            current = route,
            onSave = {
                prefs.setManualRoute(contact.publicKey.hex(), it)
                editingRoute = false
            },
            onDismiss = { editingRoute = false },
        )
    }
    if (pinging) PingDialog(contact, onDismiss = { pinging = false })
}

/** Types the repeaters to cross, or goes back to the route the mesh teaches. */
@Composable
private fun RouteDialog(
    contact: RawTunnelContact,
    current: MeshCoreManualRoute?,
    onSave: (MeshCoreManualRoute?) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf((current?.hashes ?: contact.pathHashes.asReversed()).let(::routeText)) }
    val parsed = MeshCoreManualRoute.parse(text)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.meshcore_route_title, contact.name)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(Res.string.meshcore_route_help), style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth(),
                    isError = parsed == null,
                    supportingText = {
                        if (parsed == null) Text(stringResource(Res.string.meshcore_route_invalid))
                    },
                )
                TextButton(onClick = { onSave(null) }) { Text(stringResource(Res.string.meshcore_route_automatic)) }
            }
        },
        confirmButton = {
            TextButton(enabled = parsed != null, onClick = { onSave(parsed) }) {
                Text(stringResource(Res.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

private fun routeText(hashes: List<okio.ByteString>): String = MeshCoreManualRoute(hashes).text()

@Composable
private fun PingDialog(contact: RawTunnelContact, onDismiss: () -> Unit) {
    val viewModel: PingViewModel = koinViewModel()
    val run by viewModel.run.collectAsStateWithLifecycle()
    val close = {
        viewModel.stop()
        onDismiss()
    }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(stringResource(Res.string.meshcore_ping_title, contact.name)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                run.pings.forEachIndexed { index, ping -> PingLine(index + 1, ping) }
                if (run.running) Text(stringResource(Res.string.meshcore_ping_running))
                if (run.notSent) {
                    Text(
                        stringResource(Res.string.meshcore_ping_not_sent),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (run.pings.isNotEmpty()) PingSummary(RepeaterPingSummary.of(run.pings))
            }
        },
        confirmButton = {
            TextButton(enabled = !run.running, onClick = { viewModel.start(contact) }) {
                Text(
                    stringResource(
                        if (run.pings.isEmpty()) Res.string.meshcore_ping else Res.string.meshcore_ping_again,
                    ),
                )
            }
        },
        dismissButton = { TextButton(onClick = close) { Text(stringResource(Res.string.close)) } },
    )
}

private fun snrText(snr: Float?): String = snr?.let { MetricFormatter.snr(it) } ?: "?"

@Composable
private fun PingLine(number: Int, ping: RepeaterPing) {
    val millis = ping.roundTripMillis
    val text =
        if (millis == null) {
            stringResource(Res.string.meshcore_ping_lost, number)
        } else {
            stringResource(
                Res.string.meshcore_ping_line,
                number,
                millis.toString(),
                snrText(ping.snrThere),
                snrText(ping.snrBack),
            )
        }
    Text(text, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun PingSummary(summary: RepeaterPingSummary) {
    Text(
        stringResource(
            Res.string.meshcore_ping_summary,
            summary.received,
            summary.sent,
            summary.lossPercent,
            summary.averageMillis?.toString() ?: "?",
            snrText(summary.averageSnrThere),
            snrText(summary.averageSnrBack),
        ),
        style = MaterialTheme.typography.titleSmall,
    )
}
