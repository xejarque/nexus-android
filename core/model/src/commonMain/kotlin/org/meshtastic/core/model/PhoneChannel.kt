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
package org.meshtastic.core.model

import kotlinx.serialization.Serializable

/**
 * The conversation numbers of the channels the phone keeps. Radio slots are 0-7 (up to a few dozen on a companion
 * radio) and 8 marks a PKI direct message, so these start well above. The range also says which network a channel is
 * on.
 */
object PhoneChannelNumbers {
    const val FIRST_MESHCORE = 100
    const val FIRST_MESHTASTIC = 1000

    fun isPhoneChannel(number: Int): Boolean = number >= FIRST_MESHCORE

    fun profileOf(number: Int): MeshProfile =
        if (number >= FIRST_MESHTASTIC) MeshProfile.MESHTASTIC else MeshProfile.MESHCORE
}

/**
 * What the phone remembers about its own channels besides the MeshCore ones, which are [CompanionData.channels]. A
 * number is never reused, so a channel added again gets its history back and a new one never inherits another's.
 */
@Serializable
data class PhoneChannelData(
    /** Meshtastic channels the radio has no slot for; [CompanionChannel.keyHex] is the PSK as configured. */
    val meshtastic: List<CompanionChannel> = emptyList(),
    /** Conversation number by channel identity. */
    val numbers: Map<String, Int> = emptyMap(),
    /** Radios (node numbers) that answered as Nexus firmware, which can carry phone channels. */
    val nexusRadios: Set<Int> = emptySet(),
) {
    fun meshCoreNumber(channel: CompanionChannel): Int? = numbers[meshCoreIdentity(channel)]

    fun meshtasticNumber(channel: CompanionChannel): Int? = numbers[meshtasticIdentity(channel)]

    /** This data with a number for every channel that had none. */
    fun numbered(meshCore: List<CompanionChannel>): PhoneChannelData {
        val assigned = numbers.toMutableMap()
        fun assign(identity: String, first: Int) {
            if (identity in assigned) return
            val profile = PhoneChannelNumbers.profileOf(first)
            val highest = assigned.values.filter { PhoneChannelNumbers.profileOf(it) == profile }.maxOrNull()
            assigned[identity] = highest?.plus(1) ?: first
        }
        meshCore.forEach { assign(meshCoreIdentity(it), PhoneChannelNumbers.FIRST_MESHCORE) }
        meshtastic.forEach { assign(meshtasticIdentity(it), PhoneChannelNumbers.FIRST_MESHTASTIC) }
        return if (assigned == numbers) this else copy(numbers = assigned)
    }

    private fun meshCoreIdentity(channel: CompanionChannel) = "mc:${channel.keyHex}"

    private fun meshtasticIdentity(channel: CompanionChannel) = "mt:${channel.name}:${channel.keyHex}"
}

/** A channel kept on the phone, as the app lists it. */
data class PhoneChannel(
    val number: Int,
    val name: String,
    val keyHex: String,
    /** The radio slot that already carries this channel; the slot's conversation is used then. */
    val radioSlot: Int? = null,
    /** The connected radio can carry it. */
    val usable: Boolean = false,
) {
    val profile: MeshProfile
        get() = PhoneChannelNumbers.profileOf(number)

    /** Shown in the chat list: the radio can carry it and it has no slot of its own. */
    val listed: Boolean
        get() = usable && radioSlot == null
}
