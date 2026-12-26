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
package org.meshtastic.core.data.manager

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import okio.utf8Size
import org.koin.core.annotation.Single
import org.meshtastic.core.model.ContactKey
import org.meshtastic.core.model.DataPacket
import org.meshtastic.core.model.MeshCoreTapback
import org.meshtastic.core.model.MeshProfile
import org.meshtastic.core.model.Message
import org.meshtastic.core.model.NodeAddress
import org.meshtastic.core.model.PhoneChannelNumbers
import org.meshtastic.core.model.conversationProfile
import org.meshtastic.core.repository.MeshCoreCompanionRepository
import org.meshtastic.core.repository.MeshCoreTapbacks
import org.meshtastic.core.repository.NodeRepository
import org.meshtastic.core.repository.PacketRepository
import org.meshtastic.core.repository.RadioConfigRepository
import org.meshtastic.core.repository.ReadTapback

@Single
class MeshCoreTapbacksImpl(
    private val packetRepository: Lazy<PacketRepository>,
    private val nodeRepository: NodeRepository,
    private val radioConfigRepository: RadioConfigRepository,
    private val companion: MeshCoreCompanionRepository,
) : MeshCoreTapbacks {
    @Suppress("ReturnCount")
    override suspend fun reactionText(emoji: String, replyId: Int, contactKey: String): String? {
        if (!isMeshCore(contactKey)) return null
        val target = recent(contactKey).firstOrNull { it.packetId == replyId } ?: return null
        return MeshCoreTapback.reactionText(emoji, target.asTarget(contactKey), isDirect(contactKey))
    }

    @Suppress("ReturnCount")
    override suspend fun replyText(text: String, replyId: Int, contactKey: String): String {
        if (!isMeshCore(contactKey) || MeshCoreTapback.parse(text) is MeshCoreTapback.Reply) return text
        val target = recent(contactKey).firstOrNull { it.packetId == replyId } ?: return text
        val reply = MeshCoreTapback.replyText(target.asTarget(contactKey).author, text)
        return if (reply.utf8Size() <= MAX_REPLY_BYTES) reply else text
    }

    @Suppress("ReturnCount")
    override suspend fun read(packet: DataPacket, contactKey: String): ReadTapback? {
        if (packet.meshProfile != MeshProfile.MESHCORE) return null
        val tapback = packet.text?.let(MeshCoreTapback::parse) ?: return null
        val messages = recent(contactKey)
        val targets = messages.map { it.asTarget(contactKey) }
        return when (tapback) {
            is MeshCoreTapback.Reaction ->
                MeshCoreTapback.findTarget(tapback, targets, isDirect(contactKey))?.let {
                    ReadTapback.Reaction(tapback.emoji, messages[it].packetId)
                }

            is MeshCoreTapback.Reply ->
                MeshCoreTapback.findTarget(tapback, targets)?.let { ReadTapback.Reply(messages[it].packetId) }
        }
    }

    private suspend fun isMeshCore(contactKey: String): Boolean {
        val key = ContactKey(contactKey)
        val channels = radioConfigRepository.channelSetFlow.firstOrNull() ?: return false
        val peer = key.addressString.takeUnless { isBroadcast(key) }?.let { nodeRepository.getNode(it) }
        return channels.conversationProfile(key, peer) == MeshProfile.MESHCORE
    }

    private fun isBroadcast(key: ContactKey) = key.addressString == NodeAddress.ID_BROADCAST

    private fun isDirect(contactKey: String) = !isBroadcast(ContactKey(contactKey))

    /** The newest messages of the conversation, newest first. */
    private suspend fun recent(contactKey: String): List<Message> = packetRepository.value
        .getMessagesFrom(contactKey, limit = SEARCHED_MESSAGES) {
            nodeRepository.getNode(it ?: NodeAddress.ID_LOCAL)
        }
        .first()

    private fun Message.asTarget(contactKey: String): MeshCoreTapback.Target {
        val author = if (fromLocal) nodeRepository.ourNodeInfo.value ?: node else node
        return MeshCoreTapback.Target(
            author =
            companionName(contactKey).takeIf { fromLocal } ?: author.user.long_name.removeSuffix(MESHTACORE_SUFFIX),
            text = text,
            timestamp = (meshTime.takeIf { it > 0 } ?: receivedTime) / MILLIS_PER_SECOND,
            fromLocal = fromLocal,
        )
    }

    /** On a channel kept on the phone, what we write goes out under the virtual companion's name. */
    private fun companionName(contactKey: String): String? {
        val onPhone = ContactKey(contactKey).channelOrNull?.let(PhoneChannelNumbers::isPhoneChannel) == true
        return if (onPhone) companion.data.value.profile.name.trim().ifEmpty { null } else null
    }

    private companion object {
        const val SEARCHED_MESSAGES = 100
        const val MAX_REPLY_BYTES = 140L
        const val MILLIS_PER_SECOND = 1000L
        const val MESHTACORE_SUFFIX = " (MC)"
    }
}
