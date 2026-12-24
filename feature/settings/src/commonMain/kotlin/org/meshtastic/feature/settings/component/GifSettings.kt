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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.gif_api_key
import org.meshtastic.core.resources.gif_api_key_get
import org.meshtastic.core.resources.gif_api_key_summary
import org.meshtastic.core.resources.gif_auto_load
import org.meshtastic.core.resources.gif_auto_load_summary
import org.meshtastic.core.ui.component.EditPasswordPreference
import org.meshtastic.core.ui.component.ListItem
import org.meshtastic.core.ui.component.SwitchListItem

private const val GIPHY_DEVELOPERS_URL = "https://developers.giphy.com"
private const val MAX_API_KEY_BYTES = 64

/** How GIF messages load, and the Giphy key the search uses. */
@Composable
fun GifSettings(modifier: Modifier = Modifier, viewModel: GifSettingsViewModel = koinViewModel()) {
    val autoLoad by viewModel.autoLoad.collectAsStateWithLifecycle()
    val savedKey by viewModel.userApiKey.collectAsStateWithLifecycle()
    // The field keeps its own text: waiting for each keystroke to come back from disk would drop characters.
    var key by rememberSaveable { mutableStateOf(savedKey) }
    val focusManager = LocalFocusManager.current
    val uriHandler = LocalUriHandler.current

    Column(modifier = modifier) {
        SwitchListItem(
            text = stringResource(Res.string.gif_auto_load),
            checked = autoLoad,
            onClick = { viewModel.setAutoLoad(!autoLoad) },
        )
        Explanation(stringResource(Res.string.gif_auto_load_summary))
        EditPasswordPreference(
            title = stringResource(Res.string.gif_api_key),
            value = key,
            maxSize = MAX_API_KEY_BYTES,
            enabled = true,
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            onValueChanged = {
                key = it
                viewModel.setUserApiKey(it)
            },
        )
        Explanation(stringResource(Res.string.gif_api_key_summary))
        ListItem(text = stringResource(Res.string.gif_api_key_get), trailingIcon = null) {
            uriHandler.openUri(GIPHY_DEVELOPERS_URL)
        }
    }
}

@Composable
private fun Explanation(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
