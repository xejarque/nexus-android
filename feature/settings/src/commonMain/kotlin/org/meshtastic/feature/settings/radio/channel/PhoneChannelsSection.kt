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
package org.meshtastic.feature.settings.radio.channel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.meshtastic.core.model.MeshProfile
import org.meshtastic.core.model.PhoneChannel
import org.meshtastic.core.repository.PhoneChannelRadio
import org.meshtastic.core.repository.PhoneChannelRadioCommand
import org.meshtastic.core.repository.PhoneChannelsState
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.add
import org.meshtastic.core.resources.cancel
import org.meshtastic.core.resources.channel_name
import org.meshtastic.core.resources.jencore_source_meshcore
import org.meshtastic.core.resources.phone_channels_check_radio
import org.meshtastic.core.resources.phone_channels_enable_opaque
import org.meshtastic.core.resources.phone_channels_enable_raw
import org.meshtastic.core.resources.phone_channels_in_slot
import org.meshtastic.core.resources.phone_channels_key_hint
import org.meshtastic.core.resources.phone_channels_not_on_this_radio
import org.meshtastic.core.resources.phone_channels_notice
import org.meshtastic.core.resources.phone_channels_number
import org.meshtastic.core.resources.phone_channels_radio_companion
import org.meshtastic.core.resources.phone_channels_radio_nexus
import org.meshtastic.core.resources.phone_channels_radio_standard
import org.meshtastic.core.resources.protocol_tab_meshtastic
import org.meshtastic.core.resources.remove
import org.meshtastic.core.resources.share_channels
import org.meshtastic.core.ui.component.QrDialog
import org.meshtastic.core.ui.icon.Delete
import org.meshtastic.core.ui.icon.MeshtasticIcons
import org.meshtastic.core.ui.icon.Share

/** The channel screen's tab for the channels kept on the phone, beyond the radio's slots. */
@Composable
internal fun PhoneChannelsSection(viewModel: PhoneChannelsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showAdd by rememberSaveable { mutableStateOf(false) }
    var sharedNumber by rememberSaveable { mutableStateOf<Int?>(null) }

    sharedNumber?.let(state::channel)?.let { channel ->
        QrDialog(
            title = stringResource(Res.string.share_channels),
            uriString = phoneChannelLink(channel),
            subtitle = channel.name,
            onDismiss = { sharedNumber = null },
        )
    }
    if (showAdd) {
        AddPhoneChannelDialog(
            onAdd = {
                viewModel.add(it)
                showAdd = false
            },
            onDismiss = { showAdd = false },
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { PhoneChannelsNotice() }
        item { RadioStatus(state, onCommand = viewModel::run) }
        items(state.channels, key = { it.number }) { channel ->
            PhoneChannelRow(
                channel = channel,
                onShare = { sharedNumber = channel.number },
                onRemove = { viewModel.remove(channel.number) },
            )
        }
        item {
            Button(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.add))
            }
        }
    }
}

@Composable
private fun PhoneChannelsNotice() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Text(
            text = stringResource(Res.string.phone_channels_notice),
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** What the connected radio can carry, and the features it still needs for the channels listed. */
@Composable
private fun RadioStatus(state: PhoneChannelsState, onCommand: (PhoneChannelRadioCommand) -> Unit) {
    val text =
        when (state.radio) {
            PhoneChannelRadio.COMPANION -> Res.string.phone_channels_radio_companion
            PhoneChannelRadio.NEXUS -> Res.string.phone_channels_radio_nexus
            PhoneChannelRadio.STANDARD -> Res.string.phone_channels_radio_standard
        }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(text), style = MaterialTheme.typography.bodySmall)
        val needsRaw = state.channels.any { it.profile == MeshProfile.MESHCORE && it.listed }
        val needsOpaque = state.channels.any { it.profile == MeshProfile.MESHTASTIC && it.listed }
        if (state.radio == PhoneChannelRadio.NEXUS && needsRaw && state.rawOn != true) {
            CommandButton(Res.string.phone_channels_enable_raw) { onCommand(PhoneChannelRadioCommand.ENABLE_RAW) }
        }
        if (state.radio == PhoneChannelRadio.NEXUS && needsOpaque && state.opaqueOn != true) {
            CommandButton(Res.string.phone_channels_enable_opaque) {
                onCommand(PhoneChannelRadioCommand.ENABLE_OPAQUE)
            }
        }
        // A Nexus radio is only known once it has answered, and says what is on only when asked.
        if (state.radio != PhoneChannelRadio.COMPANION && (state.rawOn == null || state.opaqueOn == null)) {
            CommandButton(Res.string.phone_channels_check_radio) { onCommand(PhoneChannelRadioCommand.CHECK) }
        }
    }
}

@Composable
private fun CommandButton(label: StringResource, onClick: () -> Unit) {
    TextButton(onClick = onClick) { Text(stringResource(label)) }
}

@Composable
private fun PhoneChannelRow(channel: PhoneChannel, onShare: () -> Unit, onRemove: () -> Unit) {
    val network =
        stringResource(
            if (channel.profile == MeshProfile.MESHCORE) {
                Res.string.jencore_source_meshcore
            } else {
                Res.string.protocol_tab_meshtastic
            },
        )
    val slot = channel.radioSlot
    val detail =
        when {
            slot != null -> stringResource(Res.string.phone_channels_in_slot, slot)
            !channel.usable -> stringResource(Res.string.phone_channels_not_on_this_radio)
            else -> stringResource(Res.string.phone_channels_number, channel.number)
        }
    ListItem(
        headlineContent = { Text(channel.name) },
        supportingContent = { Text("$network · $detail") },
        trailingContent = {
            Row {
                IconButton(onClick = onShare) {
                    Icon(MeshtasticIcons.Share, contentDescription = stringResource(Res.string.share_channels))
                }
                IconButton(onClick = onRemove) {
                    Icon(MeshtasticIcons.Delete, contentDescription = stringResource(Res.string.remove))
                }
            }
        },
    )
}

@Composable
private fun AddPhoneChannelDialog(onAdd: (List<NewPhoneChannel>) -> Unit, onDismiss: () -> Unit) {
    var meshCore by rememberSaveable { mutableStateOf(true) }
    var name by rememberSaveable { mutableStateOf("") }
    var key by rememberSaveable { mutableStateOf("") }
    val profile = if (meshCore) MeshProfile.MESHCORE else MeshProfile.MESHTASTIC
    val channels = newPhoneChannels(profile, name, key)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.add)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NetworkSelector(meshCore, onSelect = { meshCore = it })
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(Res.string.channel_name)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it },
                    label = { Text(stringResource(Res.string.phone_channels_key_hint)) },
                )
            }
        },
        confirmButton = {
            // A generated key is drawn again on every change, so what is added is what the fields say on confirm.
            TextButton(onClick = { onAdd(channels) }, enabled = channels.isNotEmpty()) {
                Text(stringResource(Res.string.add))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Composable
private fun NetworkSelector(meshCore: Boolean, onSelect: (Boolean) -> Unit) {
    val networks = listOf(true to Res.string.jencore_source_meshcore, false to Res.string.protocol_tab_meshtastic)
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        networks.forEachIndexed { index, (isMeshCore, label) ->
            SegmentedButton(
                selected = meshCore == isMeshCore,
                onClick = { onSelect(isMeshCore) },
                shape = SegmentedButtonDefaults.itemShape(index, networks.size),
                label = { Text(stringResource(label)) },
            )
        }
    }
}
