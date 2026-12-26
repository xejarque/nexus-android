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
package org.meshtastic.core.data.companion

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.meshtastic.core.model.CompanionDelivery
import org.meshtastic.core.model.CompanionProfile
import org.meshtastic.core.model.MeshCoreIdentity
import org.meshtastic.core.repository.CompanionSendResult
import org.meshtastic.core.repository.MeshCoreAdminStore
import org.meshtastic.core.repository.MeshCoreCompanionFile
import org.meshtastic.core.repository.PacketHandler
import org.meshtastic.core.repository.StoredMeshCoreIdentity
import org.meshtastic.core.repository.UiPrefs
import org.meshtastic.core.testing.FakeApplicationCoroutineScope
import org.meshtastic.core.testing.FakeNodeRepository
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class MeshCoreCompanionSendTest {
    @Test
    fun `a channel text the radio refuses is marked failed`() = runTest {
        val identity =
            MeshCoreIdentity.generate().let { StoredMeshCoreIdentity(it.publicKey.hex(), it.privateKey.hex()) }
        val repository =
            MeshCoreCompanionRepositoryImpl(
                store = mock<MeshCoreAdminStore>(MockMode.autofill) { every { identity() } returns identity },
                file = mock<MeshCoreCompanionFile>(MockMode.autofill),
                packetHandler =
                mock<PacketHandler>(MockMode.autofill) { every { trySendToRadio(any()) } returns false },
                nodeRepository = FakeNodeRepository(),
                uiPrefs =
                mock<UiPrefs>(MockMode.autofill) {
                    every { meshCoreRegions } returns MutableStateFlow(emptyList())
                },
                scope = FakeApplicationCoroutineScope(StandardTestDispatcher(testScheduler)),
            )
        val key = "11".repeat(16)
        repository.setProfile(CompanionProfile(name = "Me"))
        repository.addChannel("#madrid", key)

        val result = repository.sendChannel(key, "hola")
        advanceUntilIdle()

        assertEquals(CompanionSendResult.NOT_SENT, result)
        assertEquals(CompanionDelivery.FAILED, repository.data.value.messages.single().delivery)
    }
}
