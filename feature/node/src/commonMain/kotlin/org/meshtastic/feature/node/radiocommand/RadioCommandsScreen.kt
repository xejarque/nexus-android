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
package org.meshtastic.feature.node.radiocommand

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.model.radiocommand.RADIO_COMMANDS
import org.meshtastic.core.model.radiocommand.RadioCommand
import org.meshtastic.core.model.radiocommand.RadioCommandCategory
import org.meshtastic.core.model.radiocommand.RadioFirmware
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.radio_commands_count
import org.meshtastic.core.resources.radio_commands_mtc_channel
import org.meshtastic.core.resources.radio_commands_offline
import org.meshtastic.core.resources.radio_commands_primary_channel
import org.meshtastic.core.resources.radio_commands_search
import org.meshtastic.core.resources.radio_commands_title
import org.meshtastic.core.resources.radio_commands_wrong_firmware
import org.meshtastic.core.resources.radio_commands_ztc_note
import org.meshtastic.core.ui.component.MainAppBar

private val CATEGORY_WIDTH = 156.dp
private val COMMAND_WIDTH = 340.dp

private val RadioFirmware.displayName: String
    get() =
        when (this) {
            RadioFirmware.MESHTACORE -> "Meshtacore"
            RadioFirmware.ZEPHTACORE -> "ZephtaCore"
        }

/** The menus of every command of the connected radio's firmware: a grid of categories, then one card per command. */
@Composable
fun RadioCommandsScreen(viewModel: RadioCommandsViewModel, onNavigateUp: () -> Unit, modifier: Modifier = Modifier) {
    val target by viewModel.target.collectAsStateWithLifecycle()
    var chosenFirmware by rememberSaveable { mutableStateOf<String?>(null) }
    var openCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    val results by viewModel.results.collectAsStateWithLifecycle()
    val currentValues by viewModel.currentValues.collectAsStateWithLifecycle()
    val meshtacoreConfirmed by viewModel.meshtacoreConfirmed.collectAsStateWithLifecycle()
    val actions = remember(viewModel) { CardActions(viewModel::read, viewModel::run, viewModel::confirmMeshtacore) }

    val firmware = chosenFirmware?.let(RadioFirmware::valueOf) ?: target.firmware
    val category = openCategory?.let(RadioCommandCategory::valueOf)

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = category != null,
        onBackCompleted = { openCategory = null },
    )
    SideEffect(category, target.connected, target.firmware) {
        if (category != null && target.connected && target.firmware == category.firmware) {
            viewModel.readAll(category, RADIO_COMMANDS)
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            MainAppBar(
                title = stringResource(category?.titleRes ?: Res.string.radio_commands_title),
                subtitle = firmware.displayName,
                ourNode = null,
                showNodeChip = false,
                canNavigateUp = true,
                onNavigateUp = { if (category != null) openCategory = null else onNavigateUp() },
                onClickChip = {},
                actions = {},
            )
        },
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(if (category == null && query.isBlank()) CATEGORY_WIDTH else COMMAND_WIDTH),
            modifier = Modifier.fillMaxSize().padding(padding).imePadding(),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (category == null) {
                fullWidth("firmware") { FirmwareSelector(firmware) { chosenFirmware = it.name } }
            }
            fullWidth("status") { TargetBanner(target, firmware) }
            if (category == null) {
                fullWidth("search") { SearchField(query) { query = it } }
            }
            val commands = visibleCommands(firmware, category, query)
            if (category == null && query.isBlank()) {
                categoryCards(firmware) { openCategory = it.name }
            } else {
                items(commands, key = { it.id }) { command ->
                    val state = CardState(target, results[command.id], currentValues[command.id], meshtacoreConfirmed)
                    RadioCommandCard(command, state, actions)
                }
            }
        }
    }
}

private fun visibleCommands(firmware: RadioFirmware, category: RadioCommandCategory?, query: String) =
    RADIO_COMMANDS.filter { command ->
        when {
            category != null -> command.category == category
            else -> command.category.firmware == firmware && command.matches(query)
        }
    }

private fun RadioCommand.matches(query: String) =
    name.contains(query.trim(), ignoreCase = true) || id.contains(query.trim().replace(' ', '_'), ignoreCase = true)

private fun LazyGridScope.fullWidth(key: String, content: @Composable () -> Unit) =
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }

private fun LazyGridScope.categoryCards(firmware: RadioFirmware, onOpen: (RadioCommandCategory) -> Unit) = items(
    RadioCommandCategory.entries.filter { it.firmware == firmware },
    key = { it.name },
) { category ->
    CategoryCard(category, RADIO_COMMANDS.count { it.category == category }) { onOpen(category) }
}

@Composable
private fun FirmwareSelector(selected: RadioFirmware, onSelect: (RadioFirmware) -> Unit) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        RadioFirmware.entries.forEachIndexed { index, firmware ->
            SegmentedButton(
                selected = firmware == selected,
                onClick = { onSelect(firmware) },
                shape = SegmentedButtonDefaults.itemShape(index, RadioFirmware.entries.size),
            ) {
                Text(firmware.displayName)
            }
        }
    }
}

@Composable
private fun TargetBanner(target: RadioTarget, shown: RadioFirmware) {
    val usable = target.connected && target.firmware == shown
    val text =
        when {
            !target.connected -> stringResource(Res.string.radio_commands_offline)

            !usable -> stringResource(Res.string.radio_commands_wrong_firmware)

            shown == RadioFirmware.ZEPHTACORE -> stringResource(Res.string.radio_commands_ztc_note)

            else -> {
                val channel = target.channelName.ifBlank { stringResource(Res.string.radio_commands_primary_channel) }
                stringResource(Res.string.radio_commands_mtc_channel, channel)
            }
        }
    Surface(
        color =
        if (usable) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.errorContainer
        },
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(text = text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onChange,
        label = { Text(stringResource(Res.string.radio_commands_search)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun CategoryCard(category: RadioCommandCategory, count: Int, onClick: () -> Unit) {
    ElevatedCard(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 132.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier.size(48.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(category.icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Text(
                text = stringResource(category.titleRes),
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(Res.string.radio_commands_count, count),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
