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
package org.meshtastic.feature.settings.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.sos_setting
import org.meshtastic.core.resources.sos_setting_summary
import org.meshtastic.core.ui.component.SwitchListItem

/** Turns on the SOS button and the alarm for a received SOS; off by default. */
@Composable
fun SosSettings(modifier: Modifier = Modifier, viewModel: SosSettingsViewModel = koinViewModel()) {
    val enabled by viewModel.enabled.collectAsStateWithLifecycle()
    Column(modifier = modifier) {
        SwitchListItem(
            text = stringResource(Res.string.sos_setting),
            checked = enabled,
            onClick = { viewModel.setEnabled(!enabled) },
        )
        Text(
            text = stringResource(Res.string.sos_setting_summary),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
    }
}
