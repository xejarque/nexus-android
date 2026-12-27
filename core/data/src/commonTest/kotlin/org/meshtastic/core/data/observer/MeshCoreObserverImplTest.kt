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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import okio.ByteString.Companion.decodeHex
import org.meshtastic.core.common.BuildConfigProvider
import org.meshtastic.core.common.di.ApplicationCoroutineScope
import org.meshtastic.core.model.CompanionData
import org.meshtastic.core.model.MeshCoreIdentity
import org.meshtastic.core.model.Node
import org.meshtastic.core.model.ObserverAuth
import org.meshtastic.core.model.ObserverSettings
import org.meshtastic.core.model.ObserverState
import org.meshtastic.core.model.RawTunnelKind
import org.meshtastic.core.model.RawTunnelPacket
import org.meshtastic.core.repository.MeshCoreAdminStore
import org.meshtastic.core.repository.MeshCoreCompanionRepository
import org.meshtastic.core.repository.NodeRepository
import org.meshtastic.core.repository.PhoneLocation
import org.meshtastic.core.repository.PhoneLocationProvider
import org.meshtastic.core.repository.PhoneLocationState
import org.meshtastic.core.repository.StoredMeshCoreIdentity
import org.meshtastic.core.testing.FakeBuildConfigProvider
import org.meshtastic.proto.Position
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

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
        val regions = mutableListOf<String>()
        override var isConnected = true

        override suspend fun publish(topic: String, payload: String, retain: Boolean) {
            topics += topic.substringAfterLast('/')
            regions += topic.split('/')[1]
        }

        override suspend fun close() {
            isConnected = false
        }
    }

    private val session = FakeSession()
    private var logins = 0
    private var time = 0L
    private val store = FakeStore()
    private val ourNode = MutableStateFlow<Node?>(null)
    private var phone = PhoneLocationState(permissionGranted = false, providerEnabled = false)
    private var bundledPassword = ""
    private var lastLogin: ObserverLogin? = null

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
        val nodes = mock<NodeRepository>(MockMode.autofill)
        every { nodes.ourNodeInfo } returns ourNode
        val location =
            object : PhoneLocationProvider {
                override fun locationUpdates() = flowOf(phone)
            }
        val password = bundledPassword
        val buildConfig =
            object : BuildConfigProvider by FakeBuildConfigProvider() {
                override val catMeshMqttPassword = password
            }
        return MeshCoreObserverImpl(
            store,
            lazyOf(companion),
            lazyOf(nodes),
            lazyOf(location),
            buildConfig,
            scope,
            connector,
        ) {
            time
        }
    }

    private val working = ObserverConnector {
        logins++
        lastLogin = it
        session
    }

    private fun nodeAt(latitude: Double, longitude: Double) = Node(
        num = 1,
        position =
        Position.Builder()
            .also {
                it.latitude_i = (latitude / DEGREES_PER_UNIT).toInt()
                it.longitude_i = (longitude / DEGREES_PER_UNIT).toInt()
            }
            .build(),
    )

    private val enabled = ObserverSettings(enabled = true, host = "broker.example", iata = "MAD")

    @Test
    fun nothingIsSentWhileTurnedOff() = runTest {
        val observer = observer(working)
        observer.save(enabled.copy(enabled = false))
        runCurrent()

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

    @Test
    fun aFreshInstallStartsOnWithTheCatalunyaBroker() = runTest {
        bundledPassword = "secret"

        val settings = observer(working).settings.value

        assertTrue(settings.enabled)
        assertEquals(ObserverSettings.CATMESH_HOST, settings.host)
        assertEquals("", settings.password)
        assertEquals("", settings.iata)
    }

    @Test
    fun aBuildWithoutThePasswordStartsOnTheTokenBroker() = runTest {
        val settings = observer(working).settings.value

        assertEquals(ObserverSettings.CATMESH_TOKEN_HOST, settings.host)
        assertEquals(ObserverAuth.TOKEN, settings.auth)
    }

    @Test
    fun turnedOffStaysOffAfterARestart() = runTest {
        val observer = observer(working)
        observer.save(observer.settings.value.copy(enabled = false))
        runCurrent()

        assertFalse(observer(working).settings.value.enabled)
    }

    @Test
    fun theBundledPasswordSignsInButIsNotStored() = runTest {
        bundledPassword = "secret"
        ourNode.value = nodeAt(41.39, 2.17)
        val observer = observer(working)

        observer.publish(packet)
        runCurrent()

        assertEquals("secret", lastLogin?.password)
        assertEquals("", observer.settings.value.password)
    }

    @Test
    fun nothingIsPublishedUntilARegionIsKnown() = runTest {
        val observer = observer(working)

        observer.publish(packet)
        runCurrent()

        assertEquals(0, logins)
        assertEquals(ObserverState.WAITING, observer.state.value)
    }

    @Test
    fun thePhoneGivesTheRegionWhenTheRadioHasNoPosition() = runTest {
        phone = PhoneLocationState(true, true, PhoneLocation(41.12, 1.25, null, 0))
        val observer = observer(working)

        observer.publish(packet)
        runCurrent()

        assertEquals("REU", session.regions.last())
    }

    @Test
    fun aRadioThatMovesToAnotherRegionReconnectsUnderItsTopics() = runTest {
        ourNode.value = nodeAt(41.39, 2.17)
        val observer = observer {
            logins++
            session.isConnected = true
            session
        }
        observer.publish(packet)
        runCurrent()

        ourNode.value = nodeAt(41.98, 2.82)
        observer.publish(packet)
        runCurrent()

        assertEquals(2, logins)
        assertEquals(listOf("BCN", "BCN", "BCN", "GRO", "GRO"), session.regions)
    }

    private companion object {
        const val DEGREES_PER_UNIT = 1e-7
        const val TIMEOUT_MILLIS = 1_000L
        const val AFTER_RETRY_DELAY_MILLIS = 60_000L
    }
}
