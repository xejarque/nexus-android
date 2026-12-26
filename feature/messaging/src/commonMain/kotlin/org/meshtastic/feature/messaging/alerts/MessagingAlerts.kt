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
package org.meshtastic.feature.messaging.alerts

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.meshtastic.core.model.ConnectionState
import org.meshtastic.core.model.MeshCoreChannel
import org.meshtastic.core.model.MeshProfile
import org.meshtastic.core.model.NearbyChannel
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.add
import org.meshtastic.core.resources.cancel
import org.meshtastic.core.resources.nearby_channel_heard
import org.meshtastic.core.resources.nearby_channel_ignore
import org.meshtastic.core.resources.sos_button
import org.meshtastic.core.resources.sos_confirm
import org.meshtastic.core.resources.sos_confirm_text
import org.meshtastic.core.resources.sos_no_position
import org.meshtastic.core.resources.sos_not_connected
import org.meshtastic.core.resources.sos_old_position
import org.meshtastic.core.resources.sos_title
import org.meshtastic.core.ui.util.LocalMeshProfile
import org.meshtastic.core.ui.util.formatPositionTime
import org.meshtastic.proto.Position

/** Above the chat list: the SOS button, when turned on, and the first channel heard nearby that the user lacks. */
@Composable
fun MessagingAlerts(modifier: Modifier = Modifier, viewModel: MessagingAlertsViewModel = koinViewModel()) {
    val profile = LocalMeshProfile.current
    val sosEnabled by viewModel.sosEnabled.collectAsStateWithLifecycle()
    Column(modifier = modifier.fillMaxWidth()) {
        if (sosEnabled) {
            val targets by viewModel.sosTargets.collectAsStateWithLifecycle()
            val connection by viewModel.connectionState.collectAsStateWithLifecycle()
            SosButton(
                targets = targets.filter { profile == null || it.profile == profile },
                connected = connection == ConnectionState.Connected,
                oldPosition = viewModel::oldPosition,
                hasPosition = viewModel.position() != null,
                preview = viewModel::sosText,
                onSend = viewModel::sendSos,
            )
        }
        if (profile != MeshProfile.MESHTASTIC) {
            val nearby by viewModel.nearbyChannels.collectAsStateWithLifecycle()
            nearby.firstOrNull()?.let {
                NearbyChannelCard(it, onAdd = viewModel::add, onIgnore = viewModel::ignore)
            }
        }
    }
}

@Composable
private fun NearbyChannelCard(
    nearby: NearbyChannel,
    onAdd: (MeshCoreChannel) -> Unit,
    onIgnore: (MeshCoreChannel) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp)) {
            Text(
                text = stringResource(Res.string.nearby_channel_heard, nearby.channel.name, nearby.heard),
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { onIgnore(nearby.channel) }) {
                    Text(stringResource(Res.string.nearby_channel_ignore))
                }
                TextButton(onClick = { onAdd(nearby.channel) }) { Text(stringResource(Res.string.add)) }
            }
        }
    }
}

@Composable
private fun SosButton(
    targets: List<SosTarget>,
    connected: Boolean,
    oldPosition: () -> Position?,
    hasPosition: Boolean,
    preview: (SosTarget) -> String,
    onSend: (SosTarget) -> Unit,
) {
    var asking by rememberSaveable { mutableStateOf(false) }
    Button(
        onClick = { asking = true },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        colors =
        ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
        ),
    ) {
        Text(stringResource(Res.string.sos_button))
    }
    if (asking) SosDialog(targets, connected, oldPosition, hasPosition, preview, onSend, onDismiss = { asking = false })
}

/** Nothing goes on the air until the user picks a channel and confirms. */
@Composable
private fun SosDialog(
    targets: List<SosTarget>,
    connected: Boolean,
    oldPosition: () -> Position?,
    hasPosition: Boolean,
    preview: (SosTarget) -> String,
    onSend: (SosTarget) -> Unit,
    onDismiss: () -> Unit,
) {
    var chosenKey by remember { mutableStateOf<String?>(null) }
    val chosen = targets.firstOrNull { it.contactKey == chosenKey }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.sos_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(Res.string.sos_confirm_text))
                if (!connected) {
                    Text(stringResource(Res.string.sos_not_connected), color = MaterialTheme.colorScheme.error)
                }
                oldPosition()?.let {
                    Text(
                        stringResource(Res.string.sos_old_position, it.formatPositionTime()),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (!hasPosition) {
                    Text(stringResource(Res.string.sos_no_position), color = MaterialTheme.colorScheme.error)
                }
                targets.forEach { target ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { chosenKey = target.contactKey },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = target.contactKey == chosenKey,
                            onClick = { chosenKey = target.contactKey },
                        )
                        Text(target.name)
                    }
                }
                chosen?.let { Text(preview(it), style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = chosen != null && connected,
                onClick = {
                    chosen?.let(onSend)
                    onDismiss()
                },
            ) {
                Text(stringResource(Res.string.sos_confirm), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}
