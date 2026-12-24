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
import org.meshtastic.proto.ChannelSet
import org.meshtastic.proto.HardwareModel

/** Network shown in the app, independent of the protocol the radio uses to talk to the phone. */
@Serializable
enum class MeshProfile {
    MESHTASTIC,
    MESHCORE,
}

private const val MESH_CORE_NODE_PREFIX = 0x4D000000
private const val NODE_PREFIX_MASK = -0x1000000

private fun String.isMeshCoreChannel() = startsWith("MC:") || startsWith("JC:")

/** The network a radio channel slot is on, told by the prefix the firmware puts on MeshCore ones. */
fun String.meshProfileOfChannelName(): MeshProfile =
    if (isMeshCoreChannel()) MeshProfile.MESHCORE else MeshProfile.MESHTASTIC

/** The firmware supplies this prefix on synthetic nodes and uses an unset hardware model. */
val Node.meshProfile: MeshProfile
    get() =
        if (
            isJenCore ||
            (
                num and NODE_PREFIX_MASK == MESH_CORE_NODE_PREFIX &&
                    user.hw_model == HardwareModel.UNSET &&
                    user.long_name.endsWith(" (MC)")
                )
        ) {
            MeshProfile.MESHCORE
        } else {
            MeshProfile.MESHTASTIC
        }

/**
 * Someone heard on a MeshCore channel whom the radio holds no contact for: a name, with no key and no way to answer.
 */
val Node.isNameOnlySender: Boolean
    get() =
        num and NODE_PREFIX_MASK == MESH_CORE_NODE_PREFIX &&
            user.hw_model == HardwareModel.UNSET &&
            user.is_unmessagable == true &&
            !hasPKC

/** A contact the radio holds a key for and can be written to, on a radio that reports no hardware for it. */
val Node.isKeyedContact: Boolean
    get() = user.hw_model == HardwareModel.UNSET && user.is_unmessagable != true && hasPKC

val Node.isMarkedByUser: Boolean
    get() = isFavorite || isIgnored || notes.isNotBlank()

/** Name-only senders stay off the node list, as in MeshCore, unless the user marked one and has to find it again. */
val Node.isListed: Boolean
    get() = !isNameOnlySender || isMarkedByUser

fun ChannelSet.conversationProfile(
    contact: ContactKey,
    node: Node? = null,
    retiredName: String? = null,
    packet: DataPacket? = null,
): MeshProfile {
    contact.channelOrNull?.takeIf(PhoneChannelNumbers::isPhoneChannel)?.let {
        return PhoneChannelNumbers.profileOf(it)
    }
    val isMeshCore =
        when (contact.address) {
            NodeAddress.Broadcast ->
                if (contact.isRetired) {
                    retiredName?.isMeshCoreChannel() == true || packet.isStoredMeshCore()
                } else {
                    val channel = contact.channelOrNull?.let(settings::getOrNull)
                    if (channel != null) channel.name.isMeshCoreChannel() else packet.isStoredMeshCore()
                }

            else -> node?.meshProfile == MeshProfile.MESHCORE || packet.isStoredMeshCore()
        }
    return if (isMeshCore) MeshProfile.MESHCORE else MeshProfile.MESHTASTIC
}

private fun DataPacket?.isStoredMeshCore(): Boolean =
    this?.meshProfile == MeshProfile.MESHCORE || this?.jenCoreMetadata?.isJenCore == true

/** Marks locally translated Companion metadata so Meshtastic-only firmware policy cannot apply to it. */
const val MESH_CORE_COMPANION_VERSION_PREFIX = "MeshCore "

fun String?.isMeshCoreCompanionVersion(): Boolean = this?.startsWith(MESH_CORE_COMPANION_VERSION_PREFIX) == true

private const val COMPANION_SLOTS_SEPARATOR = "+ch"

/** How a companion radio's channel slot count travels with its version: the metadata has no field of its own for it. */
fun meshCoreCompanionVersion(firmwareVersion: String, channelSlots: Int): String =
    MESH_CORE_COMPANION_VERSION_PREFIX + firmwareVersion + COMPANION_SLOTS_SEPARATOR + channelSlots

/** The channel slots a companion radio declared; null for any other radio. */
fun String?.meshCoreChannelSlots(): Int? = takeIf {
    it.isMeshCoreCompanionVersion()
}
    ?.substringAfterLast(COMPANION_SLOTS_SEPARATOR, "")
    ?.toIntOrNull()
