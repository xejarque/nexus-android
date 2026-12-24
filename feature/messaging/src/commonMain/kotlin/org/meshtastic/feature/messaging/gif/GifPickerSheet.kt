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
package org.meshtastic.feature.messaging.gif

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.model.GifLink
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.cancel
import org.meshtastic.core.resources.gif_no_results
import org.meshtastic.core.resources.gif_powered_by
import org.meshtastic.core.resources.gif_search
import org.meshtastic.core.resources.gif_search_key_rejected
import org.meshtastic.core.resources.gif_search_no_key
import org.meshtastic.core.resources.gif_search_offline
import org.meshtastic.core.resources.gif_search_rate_limited
import org.meshtastic.core.resources.retry
import org.meshtastic.core.resources.send
import org.meshtastic.core.ui.icon.MeshtasticIcons
import org.meshtastic.core.ui.icon.Search
import org.meshtastic.core.ui.util.isGifAnimationSupported
import org.meshtastic.feature.messaging.component.GifContent

private val PICKER_HEIGHT = 360.dp
private val THUMBNAIL_MIN_WIDTH = 104.dp

/**
 * Search Giphy and send one GIF. The chosen GIF is confirmed before it goes out, and the text being written is left
 * alone.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GifPickerSheet(
    state: GifPickerState,
    onSearch: (query: String, language: String) -> Unit,
    onRetry: () -> Unit,
    onSend: (gifId: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val language = Locale.current.language

    SideEffect(query, language) { onSearch(query, language) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val chosen = selectedId
            if (chosen == null) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text(stringResource(Res.string.gif_search)) },
                    leadingIcon = { Icon(MeshtasticIcons.Search, contentDescription = null) },
                )
                GifResults(state = state, onSelect = { selectedId = it }, onRetry = onRetry)
            } else {
                GifConfirmation(gifId = chosen, onCancel = { selectedId = null }, onSend = { onSend(chosen) })
            }
            Text(
                text = stringResource(Res.string.gif_powered_by),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GifResults(state: GifPickerState, onSelect: (String) -> Unit, onRetry: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().height(PICKER_HEIGHT), contentAlignment = Alignment.Center) {
        when (state) {
            GifPickerState.Loading -> CircularProgressIndicator()

            GifPickerState.MissingKey -> GifMessage(stringResource(Res.string.gif_search_no_key))

            is GifPickerState.Loaded ->
                when (val result = state.result) {
                    is GiphySearchResult.Found ->
                        if (result.ids.isEmpty()) {
                            GifMessage(stringResource(Res.string.gif_no_results))
                        } else {
                            GifGrid(ids = result.ids, onSelect = onSelect)
                        }

                    GiphySearchResult.KeyRejected -> GifMessage(stringResource(Res.string.gif_search_key_rejected))

                    GiphySearchResult.RateLimited ->
                        GifMessage(stringResource(Res.string.gif_search_rate_limited), onRetry)

                    GiphySearchResult.Unreachable -> GifMessage(stringResource(Res.string.gif_search_offline), onRetry)
                }
        }
    }
}

@Composable
private fun GifGrid(ids: List<String>, onSelect: (String) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(THUMBNAIL_MIN_WIDTH),
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        itemsIndexed(ids, key = { _, id -> id }) { index, id ->
            val gif = GifLink(id)
            AsyncImage(
                model = if (isGifAnimationSupported) gif.animatedThumbnailUrl else gif.stillUrl,
                contentDescription = "GIF ${index + 1}",
                modifier = Modifier.aspectRatio(1f).clickable { onSelect(id) },
                contentScale = ContentScale.Crop,
            )
        }
    }
}

@Composable
private fun GifMessage(text: String, onRetry: (() -> Unit)? = null) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = text, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
        onRetry?.let { TextButton(onClick = it) { Text(stringResource(Res.string.retry)) } }
    }
}

@Composable
private fun GifConfirmation(gifId: String, onCancel: () -> Unit, onSend: () -> Unit) {
    GifContent(gif = GifLink(gifId), autoLoad = true)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = onCancel) { Text(stringResource(Res.string.cancel)) }
        Button(onClick = onSend) { Text(stringResource(Res.string.send)) }
    }
}
