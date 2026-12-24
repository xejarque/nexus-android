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
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import okio.ByteString.Companion.decodeHex
import org.koin.core.annotation.KoinViewModel
import org.meshtastic.core.common.util.ioDispatcher
import org.meshtastic.core.model.MESHCORE_KNOWN_CHANNELS
import org.meshtastic.core.model.MeshCoreChannel
import org.meshtastic.core.model.MeshCoreSos
import org.meshtastic.core.model.MeshProfile
import org.meshtastic.core.model.NearbyChannel
import org.meshtastic.core.model.NodeAddress
import org.meshtastic.core.model.RawTunnelKind
import org.meshtastic.core.model.findNearbyChannels
import org.meshtastic.core.model.meshProfileOfChannelName
import org.meshtastic.core.repository.JenCoreRawRepository
import org.meshtastic.core.repository.MeshCoreToolsPrefs
import org.meshtastic.core.repository.NodeRepository
import org.meshtastic.core.repository.PhoneChannelRadio
import org.meshtastic.core.repository.PhoneChannelRepository
import org.meshtastic.core.repository.RadioConfigRepository
import org.meshtastic.core.repository.UiPrefs
import org.meshtastic.core.repository.usecase.SendMessageUseCase
import org.meshtastic.core.ui.viewmodel.stateInWhileSubscribed
import org.meshtastic.proto.ChannelSet

/** A channel an SOS can be sent to. */
data class SosTarget(val contactKey: String, val name: String, val profile: MeshProfile)

@KoinViewModel
class MessagingAlertsViewModel(
    rawRepository: JenCoreRawRepository,
    radioConfigRepository: RadioConfigRepository,
    private val phoneChannels: PhoneChannelRepository,
    private val toolsPrefs: MeshCoreToolsPrefs,
    uiPrefs: UiPrefs,
    private val nodeRepository: NodeRepository,
    private val sendMessageUseCase: SendMessageUseCase,
) : ViewModel() {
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

    private fun radioTargets(channelSet: ChannelSet): List<SosTarget> =
        channelSet.settings.mapIndexedNotNull { index, settings ->
            // Slot 0 may be nameless; other nameless slots are free.
            if (index > 0 && settings.name.isEmpty()) return@mapIndexedNotNull null
            SosTarget(
                contactKey = "$index${NodeAddress.ID_BROADCAST}",
                name = settings.name.ifEmpty { "#0" },
                profile = settings.name.meshProfileOfChannelName(),
            )
        }

    fun add(channel: MeshCoreChannel) {
        viewModelScope.launch { phoneChannels.addMeshCore(channel.name, channel.key.hex()) }
    }

    fun ignore(channel: MeshCoreChannel) = toolsPrefs.ignoreChannel(channel.name)

    /** Our position, or null when the radio has none. */
    fun position(): Pair<Double, Double>? =
        nodeRepository.ourNodeInfo.value?.takeIf { it.validPosition != null }?.let { it.latitude to it.longitude }

    fun sosText(target: SosTarget): String = MeshCoreSos.text(position(), target.profile)

    /** Only ever called after the user confirmed the dialog. */
    fun sendSos(target: SosTarget) {
        viewModelScope.launch { sendMessageUseCase(sosText(target), target.contactKey) }
    }

    private fun String.decodeHexOrEmpty() = runCatching { decodeHex() }.getOrDefault(okio.ByteString.EMPTY)

    private companion object {
        const val SCANNED_PACKETS = 200
    }
}
