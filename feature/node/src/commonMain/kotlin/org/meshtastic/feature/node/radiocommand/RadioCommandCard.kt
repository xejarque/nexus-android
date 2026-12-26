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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.model.radiocommand.CommandParam
import org.meshtastic.core.model.radiocommand.RadioCommand
import org.meshtastic.core.model.radiocommand.RadioCommandRisk
import org.meshtastic.core.model.radiocommand.RadioFirmware
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.radio_commands_apply
import org.meshtastic.core.resources.radio_commands_current
import org.meshtastic.core.resources.radio_commands_current_unknown
import org.meshtastic.core.resources.radio_commands_fill_in_order
import org.meshtastic.core.resources.radio_commands_hide
import org.meshtastic.core.resources.radio_commands_no_answer
import org.meshtastic.core.resources.radio_commands_not_sent
import org.meshtastic.core.resources.radio_commands_read
import org.meshtastic.core.resources.radio_commands_reply
import org.meshtastic.core.resources.radio_commands_risk_change
import org.meshtastic.core.resources.radio_commands_risk_danger
import org.meshtastic.core.resources.radio_commands_risk_read
import org.meshtastic.core.resources.radio_commands_run
import org.meshtastic.core.resources.radio_commands_secret_note
import org.meshtastic.core.resources.radio_commands_show
import org.meshtastic.core.resources.radio_commands_waiting
import org.meshtastic.core.ui.icon.MeshtasticIcons
import org.meshtastic.core.ui.icon.Refresh

private const val MASK = "••••"
private val STRIPE_WIDTH = 6.dp

private val RadioCommandRisk.color: Color
    @Composable
    @ReadOnlyComposable
    get() =
        when (this) {
            RadioCommandRisk.READ -> MaterialTheme.colorScheme.primary
            RadioCommandRisk.CHANGE -> MaterialTheme.colorScheme.tertiary
            RadioCommandRisk.DANGER -> MaterialTheme.colorScheme.error
        }

private val RadioCommandRisk.label
    get() =
        when (this) {
            RadioCommandRisk.READ -> Res.string.radio_commands_risk_read
            RadioCommandRisk.CHANGE -> Res.string.radio_commands_risk_change
            RadioCommandRisk.DANGER -> Res.string.radio_commands_risk_danger
        }

/** What a control shows before the user touches it: the radio's current value when it fits, else a safe default. */
internal fun initialValue(command: RadioCommand, param: CommandParam, current: String?): String {
    val reported = current?.takeIf { command.params.size == 1 }
    return when (param) {
        is CommandParam.Toggle -> if (reported.equals(param.on, ignoreCase = true)) param.on else param.off
        is CommandParam.Choice -> param.options.firstOrNull { it.equals(reported, ignoreCase = true) }.orEmpty()
        else -> reported?.takeIf(param::accepts).orEmpty()
    }
}

/** The line as it may be shown on screen: secret arguments are replaced by dots. */
internal fun displayLine(command: RadioCommand, values: Map<String, String>): String? {
    val masked =
        command.params
            .filter { it is CommandParam.Text && it.secret && !values[it.key].isNullOrBlank() }
            .associate { it.key to MASK }
    return command.line(values + masked)
}

/** What one card needs to know beyond its command. */
internal data class CardState(
    val target: RadioTarget,
    val result: RadioCommandResult?,
    val current: String?,
    val meshtacoreConfirmed: Boolean,
)

internal class CardActions(
    val read: (RadioCommand) -> Unit,
    val run: (RadioCommand, String) -> Unit,
    val confirmMeshtacore: () -> Unit,
)

@Composable
internal fun RadioCommandCard(command: RadioCommand, state: CardState, actions: CardActions) {
    var edited by remember(command.id) { mutableStateOf(emptyMap<String, String>()) }
    val values = command.params.associate { it.key to (edited[it.key] ?: initialValue(command, it, state.current)) }
    val usable = state.target.connected && state.target.firmware == command.category.firmware
    val gate = remember(command.id) { CommandGate() }
    val needsFirmwareAnswer = command.category.firmware == RadioFirmware.MESHTACORE && !state.meshtacoreConfirmed
    val stripe = command.risk.color

    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier =
            Modifier.drawBehind { drawRect(stripe, size = Size(STRIPE_WIDTH.toPx(), size.height)) }
                .padding(start = 20.dp, top = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CardHeader(command)
            if (command.readback != null) {
                CurrentValue(command, state.current, usable) {
                    gate.submit(PendingSend(null, needsFirmwareAnswer) { actions.read(command) })
                }
            }
            command.params.forEach { param ->
                ParamControl(param, values.getValue(param.key)) { edited = edited + (param.key to it) }
            }
            if (command.leavesGap(values)) {
                Text(
                    text = stringResource(Res.string.radio_commands_fill_in_order),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            RunButton(command, command.line(values).takeIf { usable }) { line ->
                val shown = displayLine(command, values).takeIf { command.risk != RadioCommandRisk.READ }
                gate.submit(PendingSend(shown, needsFirmwareAnswer) { actions.run(command, line) })
            }
            state.result?.let { ResultPanel(command, it) }
        }
    }
    CommandGateDialogs(gate, command.risk, state.target.channelName, actions.confirmMeshtacore)
}

@Composable
private fun CardHeader(command: RadioCommand) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = stringResource(RADIO_COMMAND_TITLES.getValue(command.id)),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = command.name,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(command.risk.label),
            style = MaterialTheme.typography.labelSmall,
            color = command.risk.color,
        )
        if (command.secret) {
            Text(
                text = stringResource(Res.string.radio_commands_secret_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun CurrentValue(command: RadioCommand, current: String?, enabled: Boolean, onRead: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text =
            current?.takeUnless { command.secret }?.let { stringResource(Res.string.radio_commands_current, it) }
                ?: stringResource(Res.string.radio_commands_current_unknown),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onRead, enabled = enabled) {
            Icon(MeshtasticIcons.Refresh, contentDescription = stringResource(Res.string.radio_commands_read))
        }
    }
}

@Composable
private fun RunButton(command: RadioCommand, line: String?, onRun: (String) -> Unit) {
    val label =
        when {
            command.risk == RadioCommandRisk.READ -> Res.string.radio_commands_read
            command.params.isEmpty() -> Res.string.radio_commands_run
            else -> Res.string.radio_commands_apply
        }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Button(
            onClick = { line?.let(onRun) },
            enabled = line != null,
            colors =
            if (command.risk == RadioCommandRisk.DANGER) {
                ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            } else {
                ButtonDefaults.buttonColors()
            },
        ) {
            Text(stringResource(label))
        }
    }
}

@Composable
private fun ResultPanel(command: RadioCommand, result: RadioCommandResult) {
    var revealed by remember(result.reply) { mutableStateOf(!command.secret) }
    if (result.waiting) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Text(stringResource(Res.string.radio_commands_waiting), style = MaterialTheme.typography.bodySmall)
        }
        return
    }
    Surface(
        color =
        if (result.failed) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(stringResource(Res.string.radio_commands_reply), style = MaterialTheme.typography.labelSmall)
            val text =
                when {
                    result.notSent -> stringResource(Res.string.radio_commands_not_sent)
                    result.noAnswer -> stringResource(Res.string.radio_commands_no_answer)
                    revealed -> result.reply.orEmpty()
                    else -> MASK
                }
            SelectionContainer {
                Text(text = text, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
            }
            if (command.secret && result.reply != null) {
                val toggle = if (revealed) Res.string.radio_commands_hide else Res.string.radio_commands_show
                TextButton(onClick = { revealed = !revealed }) { Text(stringResource(toggle)) }
            }
        }
    }
}
