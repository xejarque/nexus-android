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
package org.meshtastic.core.data.observer

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import okio.ByteString.Companion.decodeHex
import org.meshtastic.core.common.di.ApplicationCoroutineScope
import org.meshtastic.core.model.CompanionData
import org.meshtastic.core.model.MeshCoreIdentity
import org.meshtastic.core.model.ObserverSettings
import org.meshtastic.core.model.ObserverState
import org.meshtastic.core.model.RawTunnelKind
import org.meshtastic.core.model.RawTunnelPacket
import org.meshtastic.core.repository.MeshCoreAdminStore
import org.meshtastic.core.repository.MeshCoreCompanionRepository
import org.meshtastic.core.repository.StoredMeshCoreIdentity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@OptIn(ExperimentalCoroutinesApi::class)
class MeshCoreObserverImplTest {
    private class FakeStore : MeshCoreAdminStore {
        private val own = MeshCoreIdentity.generate()
        private var observer: String? = null

        override fun identity() = StoredMeshCoreIdentity(own.publicKey.hex(), own.privateKey.hex())

        override fun saveIdentity(identity: StoredMeshCoreIdentity) = Unit

        override fun trustedKeys() = emptySet<String>()

        override fun trust(publicKeyHex: String) = Unit

        override fun observerSettings() = observer

        override fun saveObserverSettings(text: String) {
            observer = text
        }
    }

    private class FakeSession : ObserverSession {
        val topics = mutableListOf<String>()
        override var isConnected = true

        override suspend fun publish(topic: String, payload: String, retain: Boolean) {
            topics += topic.substringAfterLast('/')
        }

        override suspend fun close() {
            isConnected = false
        }
    }

    private val session = FakeSession()
    private var logins = 0
    private var time = 0L

    private val packet =
        RawTunnelPacket(
            uuid = "1",
            logUuid = null,
            receivedDate = 0,
            kind = RawTunnelKind.MESHCORE,
            sequence = 1,
            frame = "1501a10102".decodeHex(),
            meshCore = null,
            rssi = null,
            snr = null,
            frequencyError = null,
            codingRate = null,
            fromNum = 0,
            channel = 0,
        )

    private fun TestScope.observer(connector: ObserverConnector): MeshCoreObserverImpl {
        val companion = mock<MeshCoreCompanionRepository>(MockMode.autofill)
        every { companion.data } returns MutableStateFlow(CompanionData())
        val scope = object : ApplicationCoroutineScope, CoroutineScope by backgroundScope {}
        return MeshCoreObserverImpl(FakeStore(), lazyOf(companion), scope, connector) { time }
    }

    private val working = ObserverConnector {
        logins++
        session
    }

    private val enabled = ObserverSettings(enabled = true, host = "broker.example", iata = "MAD")

    @Test
    fun nothingIsSentUntilItIsTurnedOn() = runTest {
        val observer = observer(working)

        observer.publish(packet)
        runCurrent()

        assertEquals(0, logins)
        assertEquals(ObserverState.OFF, observer.state.value)
    }

    @Test
    fun theFirstFrameConnectsAnnouncesAndPublishes() = runTest {
        val observer = observer(working)

        observer.save(enabled)
        runCurrent()
        observer.publish(packet)
        observer.publish(packet)
        runCurrent()

        assertEquals(1, logins)
        assertEquals(listOf("status", "packets", "packets"), session.topics)
        assertEquals(ObserverState.CONNECTED, observer.state.value)
    }

    @Test
    fun turningItOffSaysGoodbyeAndCloses() = runTest {
        val observer = observer(working)
        observer.save(enabled)
        observer.publish(packet)
        runCurrent()

        observer.save(enabled.copy(enabled = false))
        runCurrent()

        assertEquals("status", session.topics.last())
        assertFalse(session.isConnected)
        assertEquals(ObserverState.OFF, observer.state.value)
    }

    @Test
    fun aBrokerThatRefusesIsReportedAndNotHammered() = runTest {
        val observer = observer {
            logins++
            error("refused")
        }
        observer.save(enabled)
        runCurrent()

        observer.publish(packet)
        observer.publish(packet)
        runCurrent()

        assertEquals(1, logins)
        assertEquals(ObserverState.FAILED, observer.state.value)
    }

    @Test
    fun aBrokerThatDoesNotAnswerInTimeDoesNotStopTheObserver() = runTest {
        val observer = observer {
            logins++
            if (logins == 1) withTimeout(TIMEOUT_MILLIS) { awaitCancellation() }
            session
        }
        observer.save(enabled)
        runCurrent()

        observer.publish(packet)
        advanceTimeBy(TIMEOUT_MILLIS + 1)
        runCurrent()
        assertEquals(ObserverState.FAILED, observer.state.value)

        time = AFTER_RETRY_DELAY_MILLIS
        observer.publish(packet)
        runCurrent()

        assertEquals(2, logins)
        assertEquals(ObserverState.CONNECTED, observer.state.value)
    }

    private companion object {
        const val TIMEOUT_MILLIS = 1_000L
        const val AFTER_RETRY_DELAY_MILLIS = 60_000L
    }
}
