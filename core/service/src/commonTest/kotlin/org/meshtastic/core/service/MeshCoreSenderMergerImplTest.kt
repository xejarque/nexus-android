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

import dev.mokkery.MockMode
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode.Companion.exactly
import dev.mokkery.verifySuspend
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.ByteString.Companion.encodeUtf8
import org.meshtastic.core.model.Node
import org.meshtastic.core.repository.NodeManager
import org.meshtastic.core.repository.PacketRepository
import org.meshtastic.core.testing.FakeNodeRepository
import org.meshtastic.proto.User
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class MeshCoreSenderMergerImplTest {
    private val nodeRepository = FakeNodeRepository()
    private val nodeManager: NodeManager = mock(MockMode.autofill)
    private val packetRepository: PacketRepository = mock(MockMode.autofill)
    private val merger = MeshCoreSenderMergerImpl(nodeRepository, nodeManager, packetRepository)

    private val sender = node(num = 0x4D000001, key = null)
    private val contact = node(num = 0x4D000002, key = "key")

    @Test
    fun `a sender who becomes a contact is folded into it`() = withMerger {
        nodeRepository.setNodes(listOf(sender))
        nodeRepository.setNodes(listOf(sender, contact))

        verifySuspend { packetRepository.reassignSender("!4d000001", "!4d000002") }
        assertEquals(setOf(contact.num), storedNums())
    }

    @Test
    fun `a name two contacts share is left alone`() = withMerger {
        nodeRepository.setNodes(listOf(sender, contact, node(num = 0x4D000003, key = "other")))

        verifySuspend(exactly(0)) { packetRepository.reassignSender(any(), any()) }
        assertEquals(3, storedNums().size)
    }

    @Test
    fun `a sender the user marked keeps its node`() = withMerger {
        nodeRepository.setNodes(listOf(sender.copy(isFavorite = true), contact))

        verifySuspend { packetRepository.reassignSender("!4d000001", "!4d000002") }
        assertEquals(setOf(sender.num, contact.num), storedNums())
    }

    @Test
    fun `a name heard after its contact keeps the node that names it`() = withMerger {
        nodeRepository.setNodes(listOf(contact))
        nodeRepository.setNodes(listOf(contact, sender))

        assertEquals(setOf(sender.num, contact.num), storedNums())
    }

    private fun withMerger(body: suspend TestScope.() -> Unit) = runTest(UnconfinedTestDispatcher()) {
        merger.start(backgroundScope)
        body()
    }

    private fun storedNums() = nodeRepository.nodeDBbyNum.value.keys

    private fun node(num: Int, key: String?) = Node(
        num = num,
        user =
        User.Builder()
            .also {
                it.id = "!" + num.toUInt().toString(16)
                it.long_name = "Hill (MC)"
                it.is_unmessagable = key == null
                if (key != null) it.public_key = key.encodeUtf8()
            }
            .build(),
    )
}
