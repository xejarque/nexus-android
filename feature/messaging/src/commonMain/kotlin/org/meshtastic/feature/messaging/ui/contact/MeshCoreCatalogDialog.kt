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
package org.meshtastic.feature.messaging.ui.contact

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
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
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.meshtastic.core.repository.UiPrefs
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.add
import org.meshtastic.core.resources.channel_name
import org.meshtastic.core.resources.close
import org.meshtastic.core.resources.meshcore_catalog
import org.meshtastic.core.resources.meshcore_catalog_description
import org.meshtastic.core.resources.meshcore_catalog_remove

@Composable
internal fun MeshCoreCatalogButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) { Text(stringResource(Res.string.meshcore_catalog)) }
}

@Composable
internal fun MeshCoreCatalogDialog(onDismiss: () -> Unit) {
    val preferences = koinInject<UiPrefs>()
    val names by preferences.meshCoreCatalog.collectAsStateWithLifecycle()
    var input by rememberSaveable { mutableStateOf("") }
    val name = input.trim().removePrefix("MC:").trim()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.meshcore_catalog)) },
        text = {
            Column {
                Text(stringResource(Res.string.meshcore_catalog_description))
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    singleLine = true,
                    label = { Text(stringResource(Res.string.channel_name)) },
                )
                TextButton(
                    enabled = name.isNotEmpty() && name !in names,
                    onClick = {
                        preferences.setMeshCoreCatalogEntry(name, saved = true)
                        input = ""
                    },
                ) {
                    Text(stringResource(Res.string.add))
                }
                LazyColumn(Modifier.heightIn(max = 240.dp)) {
                    items(names.sorted(), key = { it }) { saved ->
                        Row {
                            Text(saved, Modifier.weight(1f))
                            TextButton(onClick = { preferences.setMeshCoreCatalogEntry(saved, saved = false) }) {
                                Text(stringResource(Res.string.meshcore_catalog_remove))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.close)) } },
    )
}
