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
package org.meshtastic.feature.messaging.alerts

import androidx.lifecycle.ViewModel
import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import okio.ByteString.Companion.decodeHex
import org.koin.core.annotation.KoinViewModel
import org.meshtastic.core.common.util.ioDispatcher
import org.meshtastic.core.common.util.nowMillis
import org.meshtastic.core.common.util.safeCatching
import org.meshtastic.core.model.Channel
import org.meshtastic.core.model.ConnectionState
import org.meshtastic.core.model.MESHCORE_KNOWN_CHANNELS
import org.meshtastic.core.model.MeshCoreChannel
import org.meshtastic.core.model.MeshCoreSos
import org.meshtastic.core.model.MeshProfile
import org.meshtastic.core.model.NearbyChannel
import org.meshtastic.core.model.NodeAddress
import org.meshtastic.core.model.RawTunnelKind
import org.meshtastic.core.model.findNearbyChannels
import org.meshtastic.core.model.meshProfileOfChannelName
import org.meshtastic.core.model.util.TimeConstants
import org.meshtastic.core.model.util.isChannelPlaceholder
import org.meshtastic.core.repository.ConnectionStateProvider
import org.meshtastic.core.repository.JenCoreRawRepository
import org.meshtastic.core.repository.MeshCoreToolsPrefs
import org.meshtastic.core.repository.NodeRepository
import org.meshtastic.core.repository.PhoneChannelRadio
import org.meshtastic.core.repository.PhoneChannelRepository
import org.meshtastic.core.repository.RadioConfigRepository
import org.meshtastic.core.repository.UiPrefs
import org.meshtastic.core.repository.usecase.SendMessageOutcome
import org.meshtastic.core.repository.usecase.SendMessageUseCase
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.UiText
import org.meshtastic.core.resources.sos_not_connected
import org.meshtastic.core.resources.sos_not_sent
import org.meshtastic.core.ui.util.SnackbarManager
import org.meshtastic.core.ui.viewmodel.safeLaunch
import org.meshtastic.core.ui.viewmodel.stateInWhileSubscribed
import org.meshtastic.feature.messaging.MessagingUiTextResolver
import org.meshtastic.proto.ChannelSet
import org.meshtastic.proto.Config
import org.meshtastic.proto.Position

/** A channel an SOS can be sent to. */
data class SosTarget(val contactKey: String, val name: String, val profile: MeshProfile)

@Suppress("LongParameterList")
@KoinViewModel
class MessagingAlertsViewModel(
    rawRepository: JenCoreRawRepository,
    radioConfigRepository: RadioConfigRepository,
    private val phoneChannels: PhoneChannelRepository,
    private val toolsPrefs: MeshCoreToolsPrefs,
    uiPrefs: UiPrefs,
    private val nodeRepository: NodeRepository,
    private val sendMessageUseCase: SendMessageUseCase,
    connectionStateProvider: ConnectionStateProvider,
    private val snackbarManager: SnackbarManager,
) : ViewModel() {
    val connectionState: StateFlow<ConnectionState> = connectionStateProvider.connectionState

    val sosEnabled: StateFlow<Boolean> = toolsPrefs.sosEnabled

    /** MeshCore channels heard on the air that the user could add; empty on a radio that cannot carry them. */
    val nearbyChannels: StateFlow<List<NearbyChannel>> =
        combine(
            rawRepository.observePackets(SCANNED_PACKETS),
            radioConfigRepository.channelSetFlow,
            phoneChannels.state,
            toolsPrefs.ignoredChannels,
            uiPrefs.meshCoreCatalog,
        ) { packets, channelSet, phone, ignored, savedNames ->
            if (phone.radio == PhoneChannelRadio.STANDARD) {
                emptyList()
            } else {
                val saved = savedNames.filter { it.startsWith("#") }.map { MeshCoreChannel.hashtag(it) }
                val owned =
                    channelSet.settings.mapNotNull { MeshCoreChannel.fromRadioChannel(it.name, it.psk)?.key } +
                        phone.channels.mapNotNull { channel ->
                            MeshCoreChannel.fromRadioChannel(
                                "MC:${channel.name}",
                                channel.keyHex.decodeHexOrEmpty(),
                            )
                                ?.key
                        }
                findNearbyChannels(
                    frames = packets.filter { it.kind == RawTunnelKind.MESHCORE }.map { it.frame },
                    candidates = (MESHCORE_KNOWN_CHANNELS + saved).distinctBy { it.key },
                    ownKeys = owned.toSet(),
                    ignored = ignored,
                )
            }
        }
            .conflate()
            .flowOn(ioDispatcher)
            .stateInWhileSubscribed(initialValue = emptyList())

    val sosTargets: StateFlow<List<SosTarget>> =
        combine(radioConfigRepository.channelSetFlow, phoneChannels.state) { channelSet, phone ->
            radioTargets(channelSet) +
                phone.channels
                    .filter { it.listed }
                    .map {
                        SosTarget("${it.number}${NodeAddress.ID_BROADCAST}", it.name, it.profile)
                    }
        }
            .stateInWhileSubscribed(initialValue = emptyList())

    private fun radioTargets(channelSet: ChannelSet): List<SosTarget> {
        val lora = channelSet.lora_config ?: Config.LoRaConfig.Builder().build()
        return channelSet.settings.mapIndexedNotNull { index, settings ->
            // Slot 0 is always a channel; past it, a slot with neither name nor key is free.
            val free = settings.isChannelPlaceholder()
            if (index > 0 && free) return@mapIndexedNotNull null
            SosTarget(
                contactKey = "$index${NodeAddress.ID_BROADCAST}",
                // A nameless channel goes by its modem preset, as everywhere else in the app.
                name = if (free && !lora.use_preset) "#0" else Channel(settings, lora).name,
                profile = settings.name.meshProfileOfChannelName(),
            )
        }
    }

    fun add(channel: MeshCoreChannel) {
        safeLaunch(tag = "addNearbyChannel") { phoneChannels.addMeshCore(channel.name, channel.key.hex()) }
    }

    fun ignore(channel: MeshCoreChannel) = toolsPrefs.ignoreChannel(channel.name)

    /** Our position, or null when the radio has none. */
    fun position(): Pair<Double, Double>? =
        nodeRepository.ourNodeInfo.value?.takeIf { it.validPosition != null }?.let { it.latitude to it.longitude }

    /** Our position when it is too old, or of unknown age, to be sent without saying so; null when it is recent. */
    fun oldPosition(): Position? = nodeRepository.ourNodeInfo.value?.validPosition?.takeIf {
        nowMillis - it.time * TimeConstants.MS_PER_SEC > OLD_POSITION_MS
    }

    fun sosText(target: SosTarget): String = MeshCoreSos.text(position(), target.profile)

    /**
     * Only ever called after the user confirmed the dialog. Without a radio nothing is queued: it would go out at some
     * later time with today's position, while the user believes help is on its way.
     */
    fun sendSos(target: SosTarget) {
        safeLaunch(tag = "sendSos") {
            val connected = connectionState.value == ConnectionState.Connected
            val queued =
                connected &&
                    safeCatching { sendMessageUseCase(sosText(target), target.contactKey) }
                        .onFailure { Logger.e(it) { "SOS could not be sent" } }
                        .getOrNull() is SendMessageOutcome.Queued
            if (!queued) {
                val reason = if (connected) Res.string.sos_not_sent else Res.string.sos_not_connected
                snackbarManager.showSnackbar(MessagingUiTextResolver.resolve(UiText.Resource(reason)))
            }
        }
    }

    private fun String.decodeHexOrEmpty() = runCatching { decodeHex() }.getOrDefault(okio.ByteString.EMPTY)

    private companion object {
        const val SCANNED_PACKETS = 200
        const val OLD_POSITION_MS = 15 * 60 * 1000L
    }
}
