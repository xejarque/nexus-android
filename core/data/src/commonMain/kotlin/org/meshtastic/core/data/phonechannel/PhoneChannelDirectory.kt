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
package org.meshtastic.core.data.phonechannel

import okio.ByteString
import okio.ByteString.Companion.decodeHex
import org.meshtastic.core.model.Channel
import org.meshtastic.core.model.CompanionData
import org.meshtastic.core.model.MeshCoreChannel
import org.meshtastic.core.model.MeshProfile
import org.meshtastic.core.model.MeshtasticChannelCrypto
import org.meshtastic.core.model.PhoneChannel
import org.meshtastic.core.model.isMeshCoreCompanionVersion
import org.meshtastic.core.model.meshProfileOfChannelName
import org.meshtastic.core.repository.PhoneChannelRadio
import org.meshtastic.proto.ChannelSet
import org.meshtastic.proto.ChannelSettings

private val HEX_BYTES = Regex("^(?:[0-9a-fA-F]{2})*$")

/** What the connected radio is, as far as phone channels care. */
internal fun phoneChannelRadio(firmwareVersion: String?, myNodeNum: Int?, data: CompanionData): PhoneChannelRadio =
    when {
        firmwareVersion.isMeshCoreCompanionVersion() -> PhoneChannelRadio.COMPANION
        myNodeNum != null && myNodeNum in data.phone.nexusRadios -> PhoneChannelRadio.NEXUS
        else -> PhoneChannelRadio.STANDARD
    }

/** Every channel the phone keeps, marked with what the radio with [channelSet] can do with it. */
internal fun phoneChannels(data: CompanionData, channelSet: ChannelSet, radio: PhoneChannelRadio): List<PhoneChannel> {
    val phone = data.phone.numbered(data.channels)
    val meshCore =
        data.channels.mapNotNull { channel ->
            phone.meshCoreNumber(channel)?.let { number ->
                PhoneChannel(
                    number = number,
                    name = channel.name,
                    keyHex = channel.keyHex,
                    radioSlot = channelSet.meshCoreSlot(channel.keyHex),
                    usable = radio != PhoneChannelRadio.STANDARD,
                )
            }
        }
    val meshtastic =
        phone.meshtastic.mapNotNull { channel ->
            val psk = channel.keyHex.decodeHexOrNull()
            phone
                .meshtasticNumber(channel)
                ?.takeIf { psk != null }
                ?.let { number ->
                    PhoneChannel(
                        number = number,
                        name = channel.name,
                        keyHex = channel.keyHex,
                        radioSlot = psk?.let { channelSet.meshtasticSlot(channel.name, it) },
                        usable = radio == PhoneChannelRadio.NEXUS,
                    )
                }
        }
    return meshCore + meshtastic
}

/** Compares the key the radio uses, not the stored PSK: a slot may hold a short PSK that stands for a known key. */
private fun ChannelSet.meshCoreSlot(keyHex: String): Int? = slotWhere { slot ->
    MeshCoreChannel.fromRadioChannel(slot.name, slot.psk)?.key?.hex() == keyHex
}

private fun ChannelSet.meshtasticSlot(name: String, psk: ByteString): Int? {
    val loraConfig = lora_config ?: Channel.default.loraConfig
    val key = MeshtasticChannelCrypto.expandedKey(psk)
    // As the firmware does it: a secondary channel with no PSK uses the primary's.
    val primaryPsk = settings.firstOrNull()?.psk ?: ByteString.EMPTY
    return slotWhere { slot ->
        slot.name.meshProfileOfChannelName() == MeshProfile.MESHTASTIC &&
            Channel(slot, loraConfig).name == name &&
            MeshtasticChannelCrypto.expandedKey(if (slot.psk.size == 0) primaryPsk else slot.psk) == key
    }
}

private fun ChannelSet.slotWhere(matches: (ChannelSettings) -> Boolean): Int? =
    settings.indexOfFirst(matches).takeIf { it >= 0 }

internal fun String.decodeHexOrNull(): ByteString? = takeIf(HEX_BYTES::matches)?.decodeHex()
