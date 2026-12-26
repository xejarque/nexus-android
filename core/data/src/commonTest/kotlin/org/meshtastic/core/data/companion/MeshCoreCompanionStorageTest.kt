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
import dev.mokkery.mock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.meshtastic.core.model.MeshCoreIdentity
import org.meshtastic.core.repository.MeshCoreAdminStore
import org.meshtastic.core.repository.MeshCoreCompanionFile
import org.meshtastic.core.repository.StoredMeshCoreIdentity
import org.meshtastic.core.repository.UiPrefs
import org.meshtastic.core.testing.FakeApplicationCoroutineScope
import org.meshtastic.core.testing.FakeNodeRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class MeshCoreCompanionStorageTest {
    private class StoredFile(var text: String?, val canMove: Boolean = true) : MeshCoreCompanionFile {
        var failReads = false
        var aside: String? = null

        override fun read(): String? = if (failReads) error("disk busy") else text

        override fun write(text: String) {
            this.text = text
        }

        override fun setAside(): Boolean {
            if (canMove) {
                aside = text
                text = null
            }
            return canMove
        }
    }

    private val identity =
        MeshCoreIdentity.generate().let { StoredMeshCoreIdentity(it.publicKey.hex(), it.privateKey.hex()) }

    private fun TestScope.repository(file: MeshCoreCompanionFile) = MeshCoreCompanionRepositoryImpl(
        store = mock<MeshCoreAdminStore>(MockMode.autofill) { every { identity() } returns identity },
        file = file,
        packetHandler = mock(MockMode.autofill),
        nodeRepository = FakeNodeRepository(),
        uiPrefs =
        mock<UiPrefs>(MockMode.autofill) { every { meshCoreRegions } returns MutableStateFlow(emptyList()) },
        scope = FakeApplicationCoroutineScope(StandardTestDispatcher(testScheduler)),
    )

    @Test
    fun `data that makes no sense is moved aside before anything is saved`() = runTest {
        val file = StoredFile("{ broken")
        val repository = repository(file)

        repository.addChannel("#madrid", KEY)
        advanceUntilIdle()

        assertEquals("{ broken", file.aside)
        assertTrue(KEY in file.text.orEmpty())
    }

    @Test
    fun `data that cannot be moved aside is never overwritten`() = runTest {
        val file = StoredFile("{ broken", canMove = false)
        val repository = repository(file)

        repository.addChannel("#madrid", KEY)
        advanceUntilIdle()

        assertEquals("{ broken", file.text)
    }

    @Test
    fun `a read that fails once neither saves nor loses the data`() = runTest {
        val file = StoredFile(null)
        repository(file).addChannel("#madrid", KEY)
        advanceUntilIdle()
        val stored = file.text
        file.failReads = true
        val repository = repository(file)

        repository.addChannel("#other", "22".repeat(16))
        advanceUntilIdle()
        assertEquals(stored, file.text)
        assertNull(file.aside)

        file.failReads = false
        repository.markRead("ch:$KEY")
        assertTrue(repository.data.value.channels.any { it.keyHex == KEY })
    }

    private companion object {
        val KEY = "11".repeat(16)
    }
}
