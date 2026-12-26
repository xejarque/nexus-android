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
package org.meshtastic.feature.settings.channel

import androidx.lifecycle.ViewModel
import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.core.annotation.KoinViewModel
import org.meshtastic.core.common.util.CommonUri
import org.meshtastic.core.model.util.toChannelSet
import org.meshtastic.core.repository.DataPair
import org.meshtastic.core.repository.PlatformAnalytics
import org.meshtastic.core.repository.RadioConfigRepository
import org.meshtastic.core.repository.RadioController
import org.meshtastic.core.ui.qr.reportingChannelUpdateFailure
import org.meshtastic.core.ui.util.SnackbarManager
import org.meshtastic.core.ui.util.importChannelSet
import org.meshtastic.core.ui.util.writeChannelSlots
import org.meshtastic.core.ui.viewmodel.safeLaunch
import org.meshtastic.core.ui.viewmodel.stateInWhileSubscribed
import org.meshtastic.proto.ChannelSet
import org.meshtastic.proto.ChannelSettings
import org.meshtastic.proto.Config
import org.meshtastic.proto.LocalConfig

/** What to change in the radio's channel slots; null when there is nothing to write. */
typealias ChannelSlotsEdit = (List<ChannelSettings>) -> List<ChannelSettings>?

@KoinViewModel
class ChannelViewModel(
    private val radioController: RadioController,
    private val radioConfigRepository: RadioConfigRepository,
    private val analytics: PlatformAnalytics,
    private val snackbarManager: SnackbarManager,
) : ViewModel() {

    val connectionState = radioController.connectionState

    val localConfig =
        radioConfigRepository.localConfigFlow.stateInWhileSubscribed(initialValue = LocalConfig.Builder().build())

    val channels =
        radioConfigRepository.channelSetFlow.stateInWhileSubscribed(initialValue = ChannelSet.Builder().build())

    // managed mode disables all access to configuration
    val isManaged: Boolean
        get() = localConfig.value.security?.is_managed == true

    var txEnabled: Boolean
        get() = localConfig.value.lora?.tx_enabled == true
        set(value) {
            updateLoraConfig { it.newBuilder().also { wb -> wb.tx_enabled = value }.build() }
        }

    var region: Config.LoRaConfig.RegionCode
        get() = localConfig.value.lora?.region ?: Config.LoRaConfig.RegionCode.UNSET
        set(value) {
            updateLoraConfig { it.newBuilder().also { wb -> wb.region = value }.build() }
        }

    private val _requestChannelSet = MutableStateFlow<ChannelSet?>(null)
    val requestChannelSet: StateFlow<ChannelSet?>
        get() = _requestChannelSet

    /**
     * Parse a channel URL string and store the resulting [ChannelSet].
     *
     * Accepts any string that [CommonUri.parse] can handle (e.g. the result of `android.net.Uri.toString()`).
     */
    fun requestChannelUrl(url: String, onError: () -> Unit) = runCatching {
        _requestChannelSet.value = CommonUri.parse(url).toChannelSet()
    }
        .onFailure { ex ->
            Logger.e(ex) { "Channel url error" }
            onError()
        }

    fun clearRequestChannelUrl() {
        _requestChannelSet.value = null
    }

    /**
     * Set the radio config (also updates our saved copy in preferences). A failure is reported with a snackbar that
     * offers to retry the same write.
     */
    fun setChannels(channelSet: ChannelSet) {
        safeLaunch(tag = "setChannels") {
            snackbarManager.reportingChannelUpdateFailure(retry = { setChannels(channelSet) }) {
                importChannelSet(channelSet, radioController, radioConfigRepository)
            }
            analytics.trackAction("channel_update", mapOf("num_channels" to channelSet.settings.size))
        }
    }

    private val slotEdits = Mutex()

    /**
     * Applies [edit] to the radio's slots, one entry per slot so channels keep their numbers. Edits run one at a time,
     * each on the result of the one before, and a retry works on the slots of that moment.
     */
    fun editSlots(edit: ChannelSlotsEdit) {
        safeLaunch(tag = "editSlots") {
            snackbarManager.reportingChannelUpdateFailure(retry = { editSlots(edit) }) {
                slotEdits.withLock {
                    val slots = edit(radioConfigRepository.channelSetFlow.first().settings) ?: return@withLock
                    writeChannelSlots(slots, radioController, radioConfigRepository)
                    analytics.trackAction("channel_update", mapOf("num_channels" to slots.size))
                }
            }
        }
    }

    // Set the radio config (also updates our saved copy in preferences)
    fun setConfig(config: Config) {
        safeLaunch(tag = "setConfig") { radioController.setLocalConfig(config) }
    }

    fun trackShare() {
        analytics.track("share", DataPair("content_type", "channel"))
        analytics.trackAction("channel_share")
    }

    private inline fun updateLoraConfig(crossinline body: (Config.LoRaConfig) -> Config.LoRaConfig) {
        val data = body(localConfig.value.lora ?: Config.LoRaConfig.Builder().build())
        setConfig(Config.Builder().also { wb -> wb.lora = data }.build())
    }
}
