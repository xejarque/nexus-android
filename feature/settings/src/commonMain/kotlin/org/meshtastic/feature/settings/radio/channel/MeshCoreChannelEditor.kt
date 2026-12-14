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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.launch
import okio.ByteString
import org.meshtastic.core.model.MeshCoreShare
import org.meshtastic.core.model.parseMeshCoreShare
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.channel_invalid
import org.meshtastic.core.resources.meshcore_channel_exists
import org.meshtastic.core.resources.meshcore_channels_full
import org.meshtastic.core.ui.util.rememberShowToastResource
import org.meshtastic.proto.ChannelSet
import org.meshtastic.proto.ChannelSettings

/** Writes MeshCore channels into the radio's channel slots. */
internal class MeshCoreChannelEditor(
    val channels: List<ChannelSettings>,
    private val write: (List<ChannelSettings>) -> Unit,
    private val refuse: (MeshCoreChannelRefusal) -> Unit,
) {
    fun add(name: String, key: ByteString = meshCoreKeyFor(name)) {
        when (val result = channels.adding(meshCoreChannelSettings(name, key))) {
            is MeshCoreChannelAdd.Write -> write(result.settings)
            MeshCoreChannelAdd.AlreadyOnRadio -> refuse(MeshCoreChannelRefusal.ALREADY_ON_RADIO)
            MeshCoreChannelAdd.NoFreeSlot -> refuse(MeshCoreChannelRefusal.NO_FREE_SLOT)
        }
    }

    /** Adds the channel of a `meshcore://channel/add` link, however it was typed or scanned. */
    fun addFromLink(link: String) {
        val shared = parseMeshCoreShare(link) as? MeshCoreShare.Channel
        if (shared == null) refuse(MeshCoreChannelRefusal.NOT_A_CHANNEL_LINK) else add(shared.name, shared.secret)
    }

    /** The first slot is the radio's primary channel, which cannot be removed. */
    fun remove(index: Int) {
        if (index > 0) write(channels.filterIndexed { slot, _ -> slot != index })
    }
}

internal enum class MeshCoreChannelRefusal {
    ALREADY_ON_RADIO,
    NO_FREE_SLOT,
    NOT_A_CHANNEL_LINK,
}

@Composable
internal fun rememberMeshCoreChannelEditor(
    channelSet: ChannelSet,
    write: (ChannelSet) -> Unit,
): MeshCoreChannelEditor {
    val scope = rememberCoroutineScope()
    val showToast = rememberShowToastResource()
    val currentWrite by rememberUpdatedState(write)
    return remember(channelSet) {
        MeshCoreChannelEditor(
            channels = channelSet.settings,
            write = { settings ->
                // Without a LoRa config the write leaves the radio's own one alone.
                currentWrite(
                    channelSet
                        .newBuilder()
                        .also {
                            it.settings = settings
                            it.lora_config = null
                        }
                        .build(),
                )
            },
            refuse = { refusal ->
                val message =
                    when (refusal) {
                        MeshCoreChannelRefusal.ALREADY_ON_RADIO -> Res.string.meshcore_channel_exists
                        MeshCoreChannelRefusal.NO_FREE_SLOT -> Res.string.meshcore_channels_full
                        MeshCoreChannelRefusal.NOT_A_CHANNEL_LINK -> Res.string.channel_invalid
                    }
                scope.launch { showToast(message) }
            },
        )
    }
}
