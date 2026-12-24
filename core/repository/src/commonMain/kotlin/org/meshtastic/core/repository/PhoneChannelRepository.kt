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
package org.meshtastic.core.repository

import kotlinx.coroutines.flow.StateFlow
import org.meshtastic.core.model.CompanionMessage
import org.meshtastic.core.model.DataPacket
import org.meshtastic.core.model.PhoneChannel
import org.meshtastic.proto.MeshPacket

/** How the connected radio can carry channels kept on the phone. */
enum class PhoneChannelRadio {
    /** MeshCore or ZephtaCore companion: MeshCore channels through its raw packet commands. */
    COMPANION,

    /** Meshtacore or another Nexus firmware: both networks, once the matching feature is on. */
    NEXUS,

    /** Not known to be either: official Meshtastic firmware, or a Nexus radio not asked yet. */
    STANDARD,
}

data class PhoneChannelsState(
    val channels: List<PhoneChannel> = emptyList(),
    val radio: PhoneChannelRadio = PhoneChannelRadio.STANDARD,
    /** The RAW tunnel of a Nexus radio; null until it says. */
    val rawOn: Boolean? = null,
    /** Whether a Nexus radio hands over packets it cannot decrypt; null until it says. */
    val opaqueOn: Boolean? = null,
) {
    fun channel(number: Int): PhoneChannel? = channels.firstOrNull { it.number == number }
}

/** Settings of a Nexus radio that phone channels need. */
enum class PhoneChannelRadioCommand(val line: String) {
    CHECK("/nexus-local FEATURES"),
    ENABLE_RAW("/nexus-local FEATURES RAW ON"),
    ENABLE_OPAQUE("/nexus-local FEATURES OPAQUE ON"),
}

/**
 * The channels that live on the phone, beyond the radio's slots. They only work while the phone is connected, and other
 * apps do not see them.
 */
interface PhoneChannelRepository {
    val state: StateFlow<PhoneChannelsState>

    /** False when the name or key is not valid or the channel is already there. */
    suspend fun addMeshCore(name: String, keyHex: String): Boolean

    /** Adds a Meshtastic channel with its PSK as configured (hex). */
    suspend fun addMeshtastic(name: String, pskHex: String): Boolean

    suspend fun remove(number: Int)

    /** False when the radio has no Nexus channel to send the command on. */
    suspend fun command(command: PhoneChannelRadioCommand): Boolean

    /** Sends a chat packet addressed to a phone channel; its status records a refusal. */
    suspend fun send(packet: DataPacket)

    /** A packet the radio could not decrypt: it may belong to a Meshtastic phone channel. */
    suspend fun onEncryptedPacket(packet: MeshPacket, myNodeNum: Int, session: RadioSessionContext)

    /** A text from our own radio: it may be its answer about its features. */
    suspend fun onRadioText(text: String, myNodeNum: Int)

    /** A MeshCore channel text the phone heard, or a repeat of one it sent. */
    suspend fun onMeshCoreText(message: CompanionMessage, myNodeNum: Int)
}
