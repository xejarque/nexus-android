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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.model.radiocommand.RadioCommandRisk
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.cancel
import org.meshtastic.core.resources.radio_commands_confirm_title
import org.meshtastic.core.resources.radio_commands_danger_ack
import org.meshtastic.core.resources.radio_commands_danger_text
import org.meshtastic.core.resources.radio_commands_danger_title
import org.meshtastic.core.resources.radio_commands_primary_channel
import org.meshtastic.core.resources.radio_commands_probe_confirm
import org.meshtastic.core.resources.radio_commands_probe_text
import org.meshtastic.core.resources.radio_commands_probe_title
import org.meshtastic.core.resources.radio_commands_run
import org.meshtastic.core.ui.component.MeshtasticDialog

/**
 * A send waiting for the user. [confirmLine] is what will run, as it may be shown, and null when nothing needs
 * confirming; [askFirmware] is set while the user has not said the radio is Meshtacore.
 */
internal class PendingSend(val confirmLine: String?, val askFirmware: Boolean, val send: () -> Unit)

/** Holds a send back until the questions about it are answered. */
internal class CommandGate {
    var pending by mutableStateOf<PendingSend?>(null)
        private set

    fun submit(request: PendingSend) {
        if (request.askFirmware || request.confirmLine != null) pending = request else request.send()
    }

    fun firmwareAnswered() {
        val request = pending ?: return
        pending = null
        submit(PendingSend(request.confirmLine, askFirmware = false, send = request.send))
    }

    fun confirm() {
        val request = pending ?: return
        pending = null
        request.send()
    }

    fun dismiss() {
        pending = null
    }
}

/**
 * Asks first whether the radio is Meshtacore, since the app cannot tell and other firmware would transmit the text, and
 * then confirms any command that changes something.
 */
@Composable
internal fun CommandGateDialogs(
    gate: CommandGate,
    risk: RadioCommandRisk,
    channelName: String,
    onConfirmMeshtacore: () -> Unit,
) {
    val request = gate.pending ?: return
    when {
        request.askFirmware -> FirmwareQuestion(gate, channelName, onConfirmMeshtacore)

        risk == RadioCommandRisk.DANGER -> DangerDialog(gate, request.confirmLine.orEmpty())

        else ->
            MeshtasticDialog(
                titleRes = Res.string.radio_commands_confirm_title,
                message = request.confirmLine,
                confirmTextRes = Res.string.radio_commands_run,
                onConfirm = gate::confirm,
                dismissTextRes = Res.string.cancel,
                onDismiss = gate::dismiss,
            )
    }
}

@Composable
private fun FirmwareQuestion(gate: CommandGate, channelName: String, onConfirmMeshtacore: () -> Unit) {
    val channel = channelName.ifBlank { stringResource(Res.string.radio_commands_primary_channel) }
    MeshtasticDialog(
        titleRes = Res.string.radio_commands_probe_title,
        message = stringResource(Res.string.radio_commands_probe_text, channel),
        confirmTextRes = Res.string.radio_commands_probe_confirm,
        onConfirm = {
            onConfirmMeshtacore()
            gate.firmwareAnswered()
        },
        dismissTextRes = Res.string.cancel,
        onDismiss = gate::dismiss,
    )
}

@Composable
private fun DangerDialog(gate: CommandGate, line: String) {
    var acknowledged by remember { mutableStateOf(false) }
    MeshtasticDialog(
        titleRes = Res.string.radio_commands_danger_title,
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(Res.string.radio_commands_danger_text), color = MaterialTheme.colorScheme.error)
                Text(line, fontFamily = FontFamily.Monospace)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = acknowledged, onCheckedChange = { acknowledged = it })
                    Text(stringResource(Res.string.radio_commands_danger_ack))
                }
            }
        },
        confirmTextRes = Res.string.radio_commands_run,
        onConfirm = { if (acknowledged) gate.confirm() },
        dismissTextRes = Res.string.cancel,
        onDismiss = gate::dismiss,
    )
}
