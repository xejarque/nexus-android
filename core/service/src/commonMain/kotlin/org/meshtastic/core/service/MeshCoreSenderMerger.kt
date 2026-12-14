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
package org.meshtastic.core.service

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.core.annotation.Single
import org.meshtastic.core.common.util.safeCatching
import org.meshtastic.core.model.Node
import org.meshtastic.core.model.NodeAddress
import org.meshtastic.core.model.isKeyedContact
import org.meshtastic.core.model.isMarkedByUser
import org.meshtastic.core.model.isNameOnlySender
import org.meshtastic.core.repository.NodeManager
import org.meshtastic.core.repository.NodeRepository
import org.meshtastic.core.repository.PacketRepository

/**
 * Folds a sender known only by name into the contact of that name once the radio holds one: what they said moves to the
 * contact and their node goes, so nobody is kept twice.
 */
fun interface MeshCoreSenderMerger {
    /** Merges for as long as [scope] lives. */
    fun start(scope: CoroutineScope)
}

@Single
class MeshCoreSenderMergerImpl(
    private val nodeRepository: NodeRepository,
    private val nodeManager: NodeManager,
    private val packetRepository: PacketRepository,
) : MeshCoreSenderMerger {
    override fun start(scope: CoroutineScope) {
        scope.launch {
            // Only a contact that has just appeared is acted on: a name heard again after the radio dropped its contact
            // keeps its own node, which the next texts need in order to be named.
            var known = emptyMap<String, Int>()
            nodeRepository.nodeDBbyNum
                .map { nodes -> contactsByUniqueName(nodes.values) }
                .distinctUntilChanged()
                .collect { contacts ->
                    contacts.filter { (name, num) -> known[name] != num }.forEach { (name, num) -> merge(name, num) }
                    known = contacts
                }
        }
    }

    /** A name two contacts share says nothing about which of them was heard. */
    private fun contactsByUniqueName(nodes: Collection<Node>): Map<String, Int> = nodes
        .filter { it.isKeyedContact }
        .groupBy { it.user.long_name }
        .filterValues { it.size == 1 }
        .mapValues { (_, namesakes) -> namesakes.single().num }

    private suspend fun merge(name: String, contactNum: Int) {
        val nodes = nodeRepository.nodeDBbyNum.value
        val contact = nodes[contactNum] ?: return
        nodes.values
            .filter { it.isNameOnlySender && it.user.long_name == name }
            .forEach { sender ->
                safeCatching { absorb(sender, contact) }
                    .onFailure { Logger.w(it) { "Failed to merge a channel sender into its contact" } }
            }
    }

    private suspend fun absorb(sender: Node, contact: Node) {
        packetRepository.reassignSender(sender.messageId, contact.messageId)
        if (sender.isMarkedByUser) return
        nodeManager.removeByNodenum(sender.num)
        nodeRepository.deleteNode(sender.num)
    }

    /** The id messages are filed under. Never blank, which would match every message that has no sender. */
    private val Node.messageId: String
        get() = user.id.ifEmpty { NodeAddress.numToDefaultId(num) }
}
