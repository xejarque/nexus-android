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

import okio.ByteString
import okio.ByteString.Companion.decodeBase64
import okio.ByteString.Companion.decodeHex
import okio.ByteString.Companion.toByteString
import org.meshtastic.core.common.util.CommonUri
import org.meshtastic.core.model.MeshCoreShare
import org.meshtastic.core.model.MeshProfile
import org.meshtastic.core.model.PhoneChannel
import org.meshtastic.core.model.meshCoreChannelLink
import org.meshtastic.core.model.parseMeshCoreShare
import org.meshtastic.core.model.util.getChannelUrl
import org.meshtastic.core.model.util.platformRandomBytes
import org.meshtastic.core.model.util.toChannelSet
import org.meshtastic.proto.ChannelSet
import org.meshtastic.proto.ChannelSettings

private const val MESHCORE_KEY_SIZE = 16
private const val MESHTASTIC_KEY_SIZE = 32
private val MESHTASTIC_KEY_SIZES = setOf(1, MESHCORE_KEY_SIZE, MESHTASTIC_KEY_SIZE)

/** The one byte PSK that stands for no encryption. */
private val NO_ENCRYPTION_PSK = byteArrayOf(0).toByteString()
private val HEX_KEY = Regex("^[0-9a-fA-F]{32}$")

/** A channel to keep on the phone: its network, name and key as hex. */
internal data class NewPhoneChannel(val profile: MeshProfile, val name: String, val keyHex: String)

/**
 * What the add dialog's fields stand for. [keyOrLink] is a channel link of either network, a key (hex for MeshCore,
 * base64 for Meshtastic), or empty for the key that goes with [name]. Empty when it makes no channel.
 */
internal fun newPhoneChannels(profile: MeshProfile, name: String, keyOrLink: String): List<NewPhoneChannel> {
    val text = keyOrLink.trim()
    return when {
        text.startsWith("meshcore://", ignoreCase = true) -> fromMeshCoreLink(text)
        text.startsWith("http", ignoreCase = true) -> fromMeshtasticLink(text)
        name.isBlank() -> emptyList()
        profile == MeshProfile.MESHCORE -> listOfNotNull(meshCore(name.trim(), text))
        else -> listOfNotNull(meshtastic(name.trim(), text))
    }
}

private fun fromMeshCoreLink(link: String): List<NewPhoneChannel> =
    listOfNotNull(parseMeshCoreShare(link) as? MeshCoreShare.Channel).map {
        NewPhoneChannel(MeshProfile.MESHCORE, it.name, it.secret.hex())
    }

/** A link holds a whole channel set; its unnamed channels only mean something together with a LoRa preset. */
private fun fromMeshtasticLink(link: String): List<NewPhoneChannel> {
    val channelSet = runCatching { CommonUri.parse(link).toChannelSet() }.getOrNull() ?: return emptyList()
    // Only a link that replaces the whole set says which channel is primary; one that adds carries no LoRa settings.
    val primary = channelSet.settings.firstOrNull()?.takeIf { channelSet.lora_config != null }
    return channelSet.settings
        .filter { it.name.isNotEmpty() }
        .mapNotNull { settings ->
            pskOf(settings, primary)?.let { NewPhoneChannel(MeshProfile.MESHTASTIC, settings.name, it.hex()) }
        }
}

/**
 * The PSK [settings] is used with: as in the firmware, a secondary channel with none takes the [primary]'s. Null when
 * that primary is not known, since keeping the channel without a key would send in clear what its members cannot read.
 */
private fun pskOf(settings: ChannelSettings, primary: ChannelSettings?): ByteString? = when {
    settings.psk.size > 0 -> settings.psk
    primary == null -> null
    primary.psk.size > 0 -> primary.psk
    else -> NO_ENCRYPTION_PSK
}

private fun meshCore(name: String, key: String): NewPhoneChannel? = when {
    key.isEmpty() -> NewPhoneChannel(MeshProfile.MESHCORE, name, meshCoreKeyFor(name).hex())
    HEX_KEY.matches(key) -> NewPhoneChannel(MeshProfile.MESHCORE, name, key.lowercase())
    else -> null
}

private fun meshtastic(name: String, key: String): NewPhoneChannel? {
    val psk: ByteString? =
        if (key.isEmpty()) platformRandomBytes(MESHTASTIC_KEY_SIZE).toByteString() else key.decodeBase64()
    return psk?.takeIf { it.size in MESHTASTIC_KEY_SIZES }
        ?.let { NewPhoneChannel(MeshProfile.MESHTASTIC, name, it.hex()) }
}

/** The link that hands [channel] to someone else; a Meshtastic one adds to their channels instead of replacing. */
internal fun phoneChannelLink(channel: PhoneChannel): String {
    val key = channel.keyHex.decodeHex()
    if (channel.profile == MeshProfile.MESHCORE) return meshCoreChannelLink(channel.name, key)
    val settings =
        ChannelSettings.Builder()
            .also {
                it.name = channel.name
                it.psk = key
            }
            .build()
    return ChannelSet.Builder()
        .also { it.settings = listOf(settings) }
        .build()
        .getChannelUrl(shouldAdd = true)
        .toString()
}
