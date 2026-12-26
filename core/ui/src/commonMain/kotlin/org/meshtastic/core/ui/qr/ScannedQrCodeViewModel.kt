/*
 * Copyright (c) 2026 Meshtastic LLC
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
/*
 * Modified by Jentastic contributors in 2026; the git history has the details.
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
package org.meshtastic.core.ui.qr

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.KoinViewModel
import org.meshtastic.core.model.util.ChannelIdentity
import org.meshtastic.core.model.util.channelIdentity
import org.meshtastic.core.model.util.isChannelPlaceholder
import org.meshtastic.core.model.util.keepingSlots
import org.meshtastic.core.repository.NodeRepository
import org.meshtastic.core.repository.RadioConfigRepository
import org.meshtastic.core.repository.RadioController
import org.meshtastic.core.ui.util.SnackbarManager
import org.meshtastic.core.ui.util.importChannelSet
import org.meshtastic.core.ui.util.writeChannelSlots
import org.meshtastic.core.ui.viewmodel.safeLaunch
import org.meshtastic.core.ui.viewmodel.stateInWhileSubscribed
import org.meshtastic.proto.ChannelSet
import org.meshtastic.proto.ChannelSettings
import org.meshtastic.proto.Config

internal const val DEFAULT_MAX_CHANNELS = 8

@KoinViewModel
class ScannedQrCodeViewModel(
    private val radioConfigRepository: RadioConfigRepository,
    private val radioController: RadioController,
    nodeRepository: NodeRepository,
    private val snackbarManager: SnackbarManager,
) : ViewModel() {

    val channels =
        radioConfigRepository.channelSetFlow.stateInWhileSubscribed(initialValue = ChannelSet.Builder().build())

    val maxChannels =
        nodeRepository.myNodeInfo
            .map { it?.maxChannels?.takeIf { max -> max > 0 } ?: DEFAULT_MAX_CHANNELS }
            .stateInWhileSubscribed(
                initialValue = nodeRepository.myNodeInfo.value?.maxChannels?.takeIf { it > 0 } ?: DEFAULT_MAX_CHANNELS,
            )

    /** Adds the chosen channels into the free slots, leaving every other channel on its number. */
    fun addChannels(channelSet: ChannelSet) {
        safeLaunch(tag = "addChannels") {
            snackbarManager.reportingChannelUpdateFailure(retry = { addChannels(channelSet) }) {
                val current = radioConfigRepository.channelSetFlow.first()
                val slots = current.slotsAdding(channelSet.settings, maxChannels.value)
                writeChannelSlots(slots, radioController, radioConfigRepository)
            }
        }
    }

    /**
     * Set the radio config (also updates our saved copy in preferences). The dialog has closed by now, so a failure is
     * reported with a snackbar that offers to retry the same import.
     */
    fun setChannels(channelSet: ChannelSet) {
        safeLaunch(tag = "setChannels") {
            snackbarManager.reportingChannelUpdateFailure(retry = { setChannels(channelSet) }) {
                importChannelSet(channelSet, radioController, radioConfigRepository)
            }
        }
    }
}

/**
 * The slots that end up holding [wanted]. The import dialog counts a channel the radio has in two slots once, so when
 * the new channels would not all fit, the repeats are freed for them.
 */
private fun ChannelSet.slotsAdding(wanted: List<ChannelSettings>, capacity: Int): List<ChannelSettings> {
    val lora = lora_config ?: Config.LoRaConfig.Builder().build()
    val kept = settings.keepingSlots(wanted, lora_config, capacity)
    val written = kept.filterNot { it.isChannelPlaceholder() }.map { it.channelIdentity(lora) }.toSet()
    if (wanted.all { it.isChannelPlaceholder() || it.channelIdentity(lora) in written }) return kept

    val seen = mutableSetOf<ChannelIdentity>()
    return settings
        .map { slot ->
            val repeated = !slot.isChannelPlaceholder() && !seen.add(slot.channelIdentity(lora))
            if (repeated) ChannelSettings.Builder().build() else slot
        }
        .keepingSlots(wanted, lora_config, capacity)
}
