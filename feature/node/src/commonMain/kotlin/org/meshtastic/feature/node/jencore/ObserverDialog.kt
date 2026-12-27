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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.meshtastic.core.model.ObserverAuth
import org.meshtastic.core.model.ObserverSettings
import org.meshtastic.core.model.ObserverState
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.cancel
import org.meshtastic.core.resources.observer_auth_password
import org.meshtastic.core.resources.observer_auth_token
import org.meshtastic.core.resources.observer_enable
import org.meshtastic.core.resources.observer_host
import org.meshtastic.core.resources.observer_iata
import org.meshtastic.core.resources.observer_iata_auto
import org.meshtastic.core.resources.observer_iata_detected
import org.meshtastic.core.resources.observer_password
import org.meshtastic.core.resources.observer_password_bundled
import org.meshtastic.core.resources.observer_port
import org.meshtastic.core.resources.observer_state_connected
import org.meshtastic.core.resources.observer_state_failed
import org.meshtastic.core.resources.observer_state_off
import org.meshtastic.core.resources.observer_state_waiting
import org.meshtastic.core.resources.observer_title
import org.meshtastic.core.resources.observer_tls
import org.meshtastic.core.resources.observer_token_note
import org.meshtastic.core.resources.observer_username
import org.meshtastic.core.resources.observer_warning
import org.meshtastic.core.resources.observer_websocket
import org.meshtastic.core.resources.save

private const val IATA_LENGTH = 3

/** The observer's state with the button that opens its settings. */
@Composable
internal fun ObserverBar(viewModel: ObserverViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var editing by rememberSaveable { mutableStateOf(false) }
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.End) {
        TextButton(onClick = { editing = true }) {
            Text("${stringResource(Res.string.observer_title)}: ${stateLabel(state)}")
        }
    }
    if (editing) {
        val saved by viewModel.settings.collectAsStateWithLifecycle()
        val region by viewModel.radioRegion.collectAsStateWithLifecycle(null)
        ObserverDialog(
            saved = saved,
            region = region,
            hasBundledPassword = viewModel.hasBundledPassword,
            onSave = {
                viewModel.save(it)
                editing = false
            },
            onDismiss = { editing = false },
        )
    }
}

@Composable
private fun stateLabel(state: ObserverState): String = stringResource(
    when (state) {
        ObserverState.OFF -> Res.string.observer_state_off
        ObserverState.WAITING -> Res.string.observer_state_waiting
        ObserverState.CONNECTED -> Res.string.observer_state_connected
        ObserverState.FAILED -> Res.string.observer_state_failed
    },
)

@Composable
private fun ObserverDialog(
    saved: ObserverSettings,
    region: String?,
    hasBundledPassword: Boolean,
    onSave: (ObserverSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    // Not saveable on purpose: the password must not end up in the saved instance state.
    var draft by remember { mutableStateOf(saved) }
    var port by remember { mutableStateOf(saved.port.toString()) }
    val edited = draft.copy(port = port.toIntOrNull() ?: 0)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.observer_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    stringResource(Res.string.observer_warning),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(Res.string.observer_enable), modifier = Modifier.weight(1f))
                    Switch(checked = draft.enabled, onCheckedChange = { draft = draft.copy(enabled = it) })
                }
                BrokerFields(
                    draft = draft,
                    port = port,
                    region = region,
                    onDraft = {
                        if (it.port != draft.port) port = it.port.toString()
                        draft = it
                    },
                    onPort = { port = it },
                )
                SignInFields(draft = draft, hasBundledPassword = hasBundledPassword, onDraft = { draft = it })
            }
        },
        confirmButton = {
            // Turning it off is always possible; turning it on needs a complete broker.
            TextButton(onClick = { onSave(edited) }, enabled = !edited.enabled || edited.isValid) {
                Text(stringResource(Res.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Composable
private fun BrokerFields(
    draft: ObserverSettings,
    port: String,
    region: String?,
    onDraft: (ObserverSettings) -> Unit,
    onPort: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = draft.host == ObserverSettings.CATMESH_HOST,
                onClick = { onDraft(draft.forCatMesh()) },
                label = { Text("MeshCore.cat") },
            )
            FilterChip(
                selected = draft.host == ObserverSettings.CATMESH_TOKEN_HOST,
                onClick = { onDraft(draft.forCatMeshToken()) },
                label = { Text("MeshCore.cat token") },
            )
            FilterChip(
                selected = draft.host == ObserverSettings.LETSMESH_EU,
                onClick = { onDraft(draft.forLetsMesh(ObserverSettings.LETSMESH_EU)) },
                label = { Text("LetsMesh EU") },
            )
            FilterChip(
                selected = draft.host == ObserverSettings.LETSMESH_US,
                onClick = { onDraft(draft.forLetsMesh(ObserverSettings.LETSMESH_US)) },
                label = { Text("LetsMesh US") },
            )
        }
        Field(stringResource(Res.string.observer_host), draft.host) { onDraft(draft.copy(host = it.trim())) }
        Field(stringResource(Res.string.observer_port), port, KeyboardType.Number) { onPort(it.filter(Char::isDigit)) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = draft.tls,
                onClick = { onDraft(draft.copy(tls = !draft.tls)) },
                label = { Text(stringResource(Res.string.observer_tls)) },
            )
            FilterChip(
                selected = draft.webSocket,
                onClick = { onDraft(draft.copy(webSocket = !draft.webSocket)) },
                label = { Text(stringResource(Res.string.observer_websocket)) },
            )
        }
        val automatic =
            region?.let { stringResource(Res.string.observer_iata_detected, it) }
                ?: stringResource(Res.string.observer_iata_auto)
        Field(stringResource(Res.string.observer_iata), draft.iata, placeholder = automatic) {
            onDraft(draft.copy(iata = it.filter(Char::isLetter).take(IATA_LENGTH).uppercase()))
        }
    }
}

@Composable
private fun SignInFields(draft: ObserverSettings, hasBundledPassword: Boolean, onDraft: (ObserverSettings) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = draft.auth == ObserverAuth.PASSWORD,
                onClick = { onDraft(draft.copy(auth = ObserverAuth.PASSWORD)) },
                label = { Text(stringResource(Res.string.observer_auth_password)) },
            )
            FilterChip(
                selected = draft.auth == ObserverAuth.TOKEN,
                onClick = { onDraft(draft.copy(auth = ObserverAuth.TOKEN)) },
                label = { Text(stringResource(Res.string.observer_auth_token)) },
            )
        }
        if (draft.auth == ObserverAuth.TOKEN) {
            Text(stringResource(Res.string.observer_token_note), style = MaterialTheme.typography.bodySmall)
        } else {
            Field(stringResource(Res.string.observer_username), draft.username) { onDraft(draft.copy(username = it)) }
            OutlinedTextField(
                value = draft.password,
                onValueChange = { onDraft(draft.copy(password = it)) },
                label = { Text(stringResource(Res.string.observer_password)) },
                placeholder =
                if (hasBundledPassword && draft.usesBundledPassword) {
                    { Text(stringResource(Res.string.observer_password_bundled)) }
                } else {
                    null
                },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    keyboard: KeyboardType = KeyboardType.Text,
    placeholder: String? = null,
    onValue: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard, autoCorrectEnabled = false),
        modifier = Modifier.fillMaxWidth(),
    )
}
