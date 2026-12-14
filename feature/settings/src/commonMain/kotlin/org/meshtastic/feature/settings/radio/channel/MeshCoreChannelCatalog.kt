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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import org.koin.compose.koinInject
import org.meshtastic.core.model.meshCoreChannelLink
import org.meshtastic.core.repository.UiPrefs
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.add
import org.meshtastic.core.resources.channel_name
import org.meshtastic.core.resources.meshcore_catalog_remove
import org.meshtastic.core.resources.meshcore_channel_add_to_radio
import org.meshtastic.core.resources.meshcore_channel_name_hint
import org.meshtastic.core.resources.meshcore_channel_remove_confirm
import org.meshtastic.core.resources.meshcore_channels_companion
import org.meshtastic.core.resources.meshcore_channels_description
import org.meshtastic.core.resources.meshcore_channels_saved
import org.meshtastic.core.resources.remove
import org.meshtastic.core.resources.share
import org.meshtastic.core.ui.component.MeshtasticDialog
import org.meshtastic.core.ui.component.QrDialog
import org.meshtastic.proto.ChannelSettings

/**
 * The MeshCore channels of the radio, and the names saved on this phone before they could be written to it.
 *
 * @param readOnlyRadio a companion radio only lets the app read its channels.
 * @param enabled whether channels can be written right now.
 */
@Composable
internal fun MeshCoreChannelCatalog(
    editor: MeshCoreChannelEditor,
    enabled: Boolean,
    readOnlyRadio: Boolean,
    modifier: Modifier = Modifier,
) {
    var sharing by remember { mutableStateOf<ChannelSettings?>(null) }
    var removing by remember { mutableStateOf<Int?>(null) }
    val onRadio = editor.channels.withIndex().filter { it.value.meshCoreName != null }
    val description =
        if (readOnlyRadio) Res.string.meshcore_channels_companion else Res.string.meshcore_channels_description

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { Text(stringResource(description), style = MaterialTheme.typography.bodyMedium) }
        if (!readOnlyRadio) item { NewChannelField(enabled = enabled, onAdd = { editor.add(it) }) }
        items(onRadio, key = { it.index }) { (index, settings) ->
            RadioChannelRow(
                settings = settings,
                onShare = { sharing = settings },
                onRemove = { removing = index }.takeIf { enabled && !readOnlyRadio && index > 0 },
            )
        }
        if (!readOnlyRadio) item { SavedNames(editor, enabled) }
    }

    sharing?.let { settings -> ShareChannelDialog(settings, onDismiss = { sharing = null }) }
    removing?.let { index ->
        MeshtasticDialog(
            titleRes = Res.string.remove,
            message =
            stringResource(
                Res.string.meshcore_channel_remove_confirm,
                editor.channels.getOrNull(index)?.meshCoreName.orEmpty(),
            ),
            confirmTextRes = Res.string.remove,
            onConfirm = {
                editor.remove(index)
                removing = null
            },
            onDismiss = { removing = null },
        )
    }
}

@Composable
private fun NewChannelField(enabled: Boolean, onAdd: (String) -> Unit) {
    var input by rememberSaveable { mutableStateOf("") }
    val name = input.trim().removePrefix("MC:").trim()
    Column {
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            singleLine = true,
            label = { Text(stringResource(Res.string.channel_name)) },
            supportingText = { Text(stringResource(Res.string.meshcore_channel_name_hint)) },
            modifier = Modifier.fillMaxWidth(),
        )
        TextButton(
            enabled = enabled && name.isNotEmpty() && name != "#",
            onClick = {
                onAdd(name)
                input = ""
            },
        ) {
            Text(stringResource(Res.string.add))
        }
    }
}

@Composable
private fun RadioChannelRow(settings: ChannelSettings, onShare: () -> Unit, onRemove: (() -> Unit)?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(settings.meshCoreName.orEmpty(), Modifier.weight(1f))
        if (settings.meshCoreShareKey != null) {
            TextButton(onClick = onShare) { Text(stringResource(Res.string.share)) }
        }
        onRemove?.let { TextButton(onClick = it) { Text(stringResource(Res.string.meshcore_catalog_remove)) } }
    }
}

@Composable
private fun ShareChannelDialog(settings: ChannelSettings, onDismiss: () -> Unit) {
    val name = settings.meshCoreName
    val key = settings.meshCoreShareKey
    if (name == null || key == null) return
    QrDialog(title = name, uriString = meshCoreChannelLink(name, key), onDismiss = onDismiss)
}

/** Names kept on this phone that the radio does not carry yet. */
@Composable
private fun SavedNames(editor: MeshCoreChannelEditor, enabled: Boolean) {
    val preferences = koinInject<UiPrefs>()
    val saved by preferences.meshCoreCatalog.collectAsStateWithLifecycle()
    val onRadio = editor.channels.mapNotNull { it.meshCoreName }.toSet()
    val pending = saved.filterNot { it in onRadio }.sorted()
    if (pending.isEmpty()) return
    Column {
        Text(stringResource(Res.string.meshcore_channels_saved), style = MaterialTheme.typography.titleSmall)
        pending.forEach { name ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, Modifier.weight(1f))
                TextButton(enabled = enabled, onClick = { editor.add(name) }) {
                    Text(stringResource(Res.string.meshcore_channel_add_to_radio))
                }
                TextButton(onClick = { preferences.setMeshCoreCatalogEntry(name, saved = false) }) {
                    Text(stringResource(Res.string.meshcore_catalog_remove))
                }
            }
        }
    }
}
