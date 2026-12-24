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
package org.meshtastic.feature.settings.update

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpTimeout
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.meshtastic.core.network.service.AppUpdateFile
import org.meshtastic.core.network.service.AppUpdateService
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppUpdateInstallTest {
    private val apk = ByteArray(1_000) { it.toByte() }
    private val service = AppUpdateService(HttpClient(MockEngine { respond(apk) }) { install(HttpTimeout) })

    private class FakeSession(private val statuses: List<AppUpdateStatus>) :
        AppUpdateInstaller,
        AppUpdateSession {
        override val abis = listOf("arm64-v8a")
        var written = 0
        var committed = false
        var abandoned = false

        override suspend fun open(size: Long): AppUpdateSession = this

        override suspend fun write(bytes: ByteArray, count: Int) {
            written += count
        }

        override fun commit(): Flow<AppUpdateStatus> {
            committed = true
            return flowOf(*statuses.toTypedArray())
        }

        override fun abandon() {
            abandoned = true
        }
    }

    private fun file(sha256: String? = null) = AppUpdateFile("a.apk", "https://example.org/a.apk", 1_000, sha256)

    @Test
    fun aCheckedApkIsHandedOverAndAsksForConsent() = runTest {
        val session =
            FakeSession(listOf(AppUpdateStatus.NeedsConsent {}, AppUpdateStatus.Ended(AppUpdateOutcome.INSTALLED)))
        val states = mutableListOf<AppUpdateInstallState>()
        assertEquals(AppUpdateOutcome.INSTALLED, service.installUpdate(file(), session, states::add))
        assertEquals(apk.size, session.written)
        assertTrue(AppUpdateInstallState.Downloading(1f) in states)
        assertTrue(states.last() is AppUpdateInstallState.NeedsConsent)
        assertFalse(session.abandoned)
    }

    @Test
    fun anApkThatDoesNotMatchItsHashNeverReachesAndroid() = runTest {
        val session = FakeSession(listOf(AppUpdateStatus.Ended(AppUpdateOutcome.INSTALLED)))
        assertEquals(AppUpdateOutcome.FAILED, service.installUpdate(file("00"), session) {})
        assertFalse(session.committed)
        assertTrue(session.abandoned)
    }

    @Test
    fun aRefusedInstallIsReportedAndDiscarded() = runTest {
        val session = FakeSession(listOf(AppUpdateStatus.Ended(AppUpdateOutcome.INCOMPATIBLE)))
        assertEquals(AppUpdateOutcome.INCOMPATIBLE, service.installUpdate(file(), session) {})
        assertTrue(session.abandoned)
    }
}
