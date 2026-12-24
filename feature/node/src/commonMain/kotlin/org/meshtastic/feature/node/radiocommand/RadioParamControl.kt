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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.model.radiocommand.CommandParam
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.radio_commands_optional
import org.meshtastic.core.resources.radio_commands_range
import org.meshtastic.core.ui.icon.MeshtasticIcons
import org.meshtastic.core.ui.icon.Visibility
import org.meshtastic.core.ui.icon.VisibilityOff

/** Choices up to this many are shown side by side; longer lists open a menu. */
private const val MAX_CHIPS = 6

/** The control that fits the type of [param]. */
@Composable
internal fun ParamControl(param: CommandParam, value: String, onChange: (String) -> Unit) {
    val name = stringResource(RADIO_PARAM_LABELS.getValue(param.key))
    val label = if (param.optional) "$name (${stringResource(Res.string.radio_commands_optional)})" else name
    when (param) {
        is CommandParam.Toggle -> ToggleControl(label, value == param.on) { onChange(if (it) param.on else param.off) }

        is CommandParam.Choice ->
            if (param.options.size <= MAX_CHIPS) {
                ChipControl(label, param.options, value, onChange)
            } else {
                MenuControl(label, param.options, value, onChange)
            }

        is CommandParam.Integer ->
            NumberControl(label, value, "${param.min}", "${param.max}", param.accepts(value), onChange)

        is CommandParam.Decimal ->
            NumberControl(label, value, "${param.min}", "${param.max}", param.accepts(value), onChange)

        is CommandParam.Text -> TextControl(label, value, param.secret, onChange)
    }
}

@Composable
private fun ToggleControl(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun ChipControl(label: String, options: List<String>, value: String, onChange: (String) -> Unit) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                FilterChip(selected = option == value, onClick = { onChange(option) }, label = { Text(option) })
            }
        }
    }
}

@Composable
private fun MenuControl(label: String, options: List<String>, value: String, onChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(if (value.isEmpty()) label else "$label: $value")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onChange(option)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun NumberControl(
    label: String,
    value: String,
    min: String,
    max: String,
    valid: Boolean,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        supportingText = { Text(stringResource(Res.string.radio_commands_range, min, max)) },
        isError = value.isNotEmpty() && !valid,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun TextControl(label: String, value: String, secret: Boolean, onChange: (String) -> Unit) {
    var visible by remember { mutableStateOf(!secret) }
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = if (secret) KeyboardType.Password else KeyboardType.Text),
        trailingIcon =
        if (secret) {
            {
                IconButton(onClick = { visible = !visible }) {
                    val icon = if (visible) MeshtasticIcons.VisibilityOff else MeshtasticIcons.Visibility
                    Icon(icon, contentDescription = null)
                }
            }
        } else {
            null
        },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}
