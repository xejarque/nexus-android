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
import org.meshtastic.core.model.util.CHANNEL_REPLACEMENT_SLOT_COUNT
import org.meshtastic.core.model.util.freeingSlot
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.channel_invalid
import org.meshtastic.core.resources.meshcore_channel_exists
import org.meshtastic.core.resources.meshcore_channels_full
import org.meshtastic.core.ui.util.rememberShowToastResource
import org.meshtastic.feature.settings.channel.ChannelSlotsEdit
import org.meshtastic.proto.ChannelSet
import org.meshtastic.proto.ChannelSettings

/**
 * Writes MeshCore channels into the radio's channel slots. [channels] is what the screen shows; each change is worked
 * out by [edit] on the slots as they are when its turn comes, so two quick ones never take the same slot.
 */
internal class MeshCoreChannelEditor(
    val channels: List<ChannelSettings>,
    private val edit: (ChannelSlotsEdit) -> Unit,
    private val refuse: (MeshCoreChannelRefusal) -> Unit,
    private val capacity: Int = CHANNEL_REPLACEMENT_SLOT_COUNT,
    private val maxNameBytes: Int = SHORT_NAME_BYTES,
) {
    /** Whether the radio shown already has the channel called [name]. */
    fun holds(name: String): Boolean = channels.holds(name, maxNameBytes)

    /** Without a [key], [name] gets its own; a private channel is not made again under a name the radio has. */
    fun add(name: String, key: ByteString? = null) {
        val channel = meshCoreChannelSettings(name, key ?: meshCoreKeyFor(name), maxNameBytes)
        edit { slots ->
            val taken = key == null && slots.holds(name, maxNameBytes)
            when (val result = if (taken) MeshCoreChannelAdd.AlreadyOnRadio else slots.adding(channel, capacity)) {
                is MeshCoreChannelAdd.Write -> result.settings
                MeshCoreChannelAdd.AlreadyOnRadio -> refused(MeshCoreChannelRefusal.ALREADY_ON_RADIO)
                MeshCoreChannelAdd.NoFreeSlot -> refused(MeshCoreChannelRefusal.NO_FREE_SLOT)
            }
        }
    }

    private fun refused(reason: MeshCoreChannelRefusal): List<ChannelSettings>? {
        refuse(reason)
        return null
    }

    /** Adds the channel of a `meshcore://channel/add` link, however it was typed or scanned. */
    fun addFromLink(link: String) {
        val shared = parseMeshCoreShare(link) as? MeshCoreShare.Channel
        if (shared == null) refuse(MeshCoreChannelRefusal.NOT_A_CHANNEL_LINK) else add(shared.name, shared.secret)
    }

    /** The first slot is the radio's primary channel, which cannot be removed. */
    fun remove(index: Int) {
        val shown = channels.getOrNull(index)
        if (index > 0 && shown != null) {
            edit { slots -> if (slots.getOrNull(index) == shown) slots.freeingSlot(index) else null }
        }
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
    capacity: Int,
    maxNameBytes: Int,
    edit: (ChannelSlotsEdit) -> Unit,
): MeshCoreChannelEditor {
    val scope = rememberCoroutineScope()
    val showToast = rememberShowToastResource()
    val currentEdit by rememberUpdatedState(edit)
    return remember(channelSet, capacity, maxNameBytes) {
        MeshCoreChannelEditor(
            channels = channelSet.settings,
            capacity = capacity,
            maxNameBytes = maxNameBytes,
            edit = { change -> currentEdit(change) },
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
