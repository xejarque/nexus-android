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
import okio.ByteString.Companion.toByteString
import org.meshtastic.core.model.MESHCORE_KNOWN_CHANNELS
import org.meshtastic.core.model.MeshCoreChannel
import org.meshtastic.core.model.util.CHANNEL_REPLACEMENT_SLOT_COUNT
import org.meshtastic.core.model.util.platformRandomBytes
import org.meshtastic.core.model.util.withInFreeSlot
import org.meshtastic.proto.ChannelSettings

private const val WRITTEN_PREFIX = "MC:"
private val RADIO_PREFIXES = listOf("MC:", "JC:")

/** The name a Meshtastic-protocol radio can hold: its 11 bytes, less the prefix. */
internal const val SHORT_NAME_BYTES = 8

/** A companion radio stores the name without the prefix, in a field of its own. */
internal const val COMPANION_NAME_BYTES = 31

private const val KEY_SIZE = 16
private const val PUBLIC_CHANNEL = "Public"

/** The name the MeshCore network knows the channel by; null for a Meshtastic channel. */
internal val ChannelSettings.meshCoreName: String?
    get() = RADIO_PREFIXES.firstOrNull { name.startsWith(it) }?.let { name.removePrefix(it) }

/** The key the radio uses for this channel, which its PSK may only stand for. */
private val ChannelSettings.meshCoreKey: ByteString?
    get() = MeshCoreChannel.fromRadioChannel(name, psk)?.key

/** The 16-byte key to hand out in a share link; null when the channel has none of that size. */
internal val ChannelSettings.meshCoreShareKey: ByteString?
    get() = meshCoreKey?.takeIf { it.size == KEY_SIZE }

/**
 * The key MeshCore gives a channel of this [name]: a hashtag's comes from the name, the public channel's is known, and
 * any other name starts a private channel on a new random key.
 */
internal fun meshCoreKeyFor(name: String): ByteString = when {
    name.startsWith("#") -> MeshCoreChannel.hashtag(name).key

    name.equals(PUBLIC_CHANNEL, ignoreCase = true) ->
        MESHCORE_KNOWN_CHANNELS.single { it.name == PUBLIC_CHANNEL }.key

    else -> platformRandomBytes(KEY_SIZE).toByteString()
}

/**
 * The key is always written out, so the radio never has to derive it from a name that may have been cut to fit its
 * slot.
 */
internal fun meshCoreChannelSettings(
    name: String,
    key: ByteString,
    maxNameBytes: Int = SHORT_NAME_BYTES,
): ChannelSettings = ChannelSettings.Builder()
    .also {
        it.name = WRITTEN_PREFIX + name.takeBytes(maxNameBytes)
        it.psk = key
    }
    .build()

/**
 * Whether these slots already have the channel called [name]. A hashtag or the public channel is known by its key; a
 * private one has a random key, so only its name, whole or as cut to fit a slot, can tell it apart.
 */
internal fun List<ChannelSettings>.holds(name: String, maxNameBytes: Int = SHORT_NAME_BYTES): Boolean =
    if (name.startsWith("#") || name.equals(PUBLIC_CHANNEL, ignoreCase = true)) {
        val key = meshCoreKeyFor(name)
        any { it.meshCoreName != null && it.meshCoreKey == key }
    } else {
        val held = setOf(name.takeBytes(maxNameBytes), name.takeBytes(SHORT_NAME_BYTES))
        any { it.meshCoreName in held }
    }

/** What adding a channel to the radio comes to: the list to write, or why there is nothing to write. */
internal sealed interface MeshCoreChannelAdd {
    data class Write(val settings: List<ChannelSettings>) : MeshCoreChannelAdd

    data object AlreadyOnRadio : MeshCoreChannelAdd

    data object NoFreeSlot : MeshCoreChannelAdd
}

/** Puts [channel] in the first free slot; this list is the radio's, one entry per slot. */
internal fun List<ChannelSettings>.adding(
    channel: ChannelSettings,
    capacity: Int = CHANNEL_REPLACEMENT_SLOT_COUNT,
): MeshCoreChannelAdd = if (any { it.meshCoreKey != null && it.meshCoreKey == channel.meshCoreKey }) {
    MeshCoreChannelAdd.AlreadyOnRadio
} else {
    withInFreeSlot(channel, capacity)?.let(MeshCoreChannelAdd::Write) ?: MeshCoreChannelAdd.NoFreeSlot
}

/** As many whole characters as fit in [limit] bytes of UTF-8. */
private fun String.takeBytes(limit: Int): String {
    var end = length
    while (substring(0, end).encodeToByteArray().size > limit) end--
    if (end > 0 && this[end - 1].isHighSurrogate()) end--
    return substring(0, end)
}
