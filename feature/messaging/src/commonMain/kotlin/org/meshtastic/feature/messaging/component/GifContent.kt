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
package org.meshtastic.feature.messaging.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.model.GifLink
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.gif_load
import org.meshtastic.core.resources.gif_load_failed
import org.meshtastic.core.resources.retry
import org.meshtastic.core.ui.component.AutoLinkText
import org.meshtastic.core.ui.util.isGifAnimationSupported

private val GIF_WIDTH = 200.dp
private val GIF_CORNER = 8.dp
private const val PLACEHOLDER_ASPECT_RATIO = 4f / 3f

private enum class GifLoadState {
    LOADING,
    LOADED,
    FAILED,
}

/** The address worth downloading here: the animation, or its first frame where GIFs cannot play. */
internal val GifLink.displayUrl: String
    get() = if (isGifAnimationSupported) animatedUrl else stillUrl

/**
 * A GIF message. Only its own buttons take touches, so the gestures of the bubble around it keep working.
 *
 * @param autoLoad false to download nothing until the user asks for it.
 */
@Composable
internal fun GifContent(gif: GifLink, autoLoad: Boolean, modifier: Modifier = Modifier) {
    var requested by rememberSaveable(gif.id) { mutableStateOf(false) }
    var attempt by rememberSaveable(gif.id) { mutableIntStateOf(0) }
    var loadState by remember(gif.id, attempt) { mutableStateOf(GifLoadState.LOADING) }
    var aspectRatio by rememberSaveable(gif.id) { mutableFloatStateOf(PLACEHOLDER_ASPECT_RATIO) }
    val load = autoLoad || requested

    Column(modifier = modifier.width(GIF_WIDTH), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier =
            Modifier.width(GIF_WIDTH)
                .aspectRatio(aspectRatio)
                .clip(RoundedCornerShape(GIF_CORNER))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            if (load) {
                key(attempt) {
                    AsyncImage(
                        model = gif.displayUrl,
                        contentDescription = GifLink.previewText(GifLink.wireText(gif.id)),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit,
                        onSuccess = { success ->
                            val image = success.result.image
                            if (image.width > 0 && image.height > 0) {
                                aspectRatio = image.width.toFloat() / image.height
                            }
                            loadState = GifLoadState.LOADED
                        },
                        onError = { loadState = GifLoadState.FAILED },
                    )
                }
            }
            when {
                !load -> TextButton(onClick = { requested = true }) { Text(stringResource(Res.string.gif_load)) }

                loadState == GifLoadState.LOADING -> CircularProgressIndicator()

                loadState == GifLoadState.FAILED ->
                    TextButton(onClick = { attempt++ }) { Text(stringResource(Res.string.retry)) }
            }
        }
        if (loadState == GifLoadState.FAILED) {
            Text(stringResource(Res.string.gif_load_failed), style = MaterialTheme.typography.bodySmall)
            AutoLinkText(text = GifLink.wireText(gif.id), style = MaterialTheme.typography.bodySmall)
        }
    }
}
