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

import co.touchlab.kermit.Logger
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import okio.ByteString.Companion.decodeHex
import org.koin.core.annotation.Single
import org.meshtastic.core.common.BuildConfigProvider
import org.meshtastic.core.common.di.ApplicationCoroutineScope
import org.meshtastic.core.common.util.nowMillis
import org.meshtastic.core.common.util.safeCatching
import org.meshtastic.core.model.MeshCoreIdentity
import org.meshtastic.core.model.ObserverAuth
import org.meshtastic.core.model.ObserverMessages
import org.meshtastic.core.model.ObserverSettings
import org.meshtastic.core.model.ObserverState
import org.meshtastic.core.model.RawTunnelPacket
import org.meshtastic.core.model.meshCoreAuthToken
import org.meshtastic.core.model.meshCoreTokenUsername
import org.meshtastic.core.model.nearestIata
import org.meshtastic.core.repository.MeshCoreAdminStore
import org.meshtastic.core.repository.MeshCoreCompanionRepository
import org.meshtastic.core.repository.MeshCoreObserver
import org.meshtastic.core.repository.NodeRepository
import org.meshtastic.core.repository.PhoneLocationProvider

/**
 * The broker session is opened by the first frame after the observer is turned on and reopened by a later one when it
 * dropped or the region changed. Frames wait in a short queue that loses the oldest ones, so a slow broker never holds
 * up the radio. Without a written region it takes the airport nearest to the radio, else to the phone, and publishes
 * nothing while neither has a position.
 */
@Single(binds = [MeshCoreObserver::class])
class MeshCoreObserverImpl(
    private val store: MeshCoreAdminStore,
    private val companion: Lazy<MeshCoreCompanionRepository>,
    private val nodeRepository: Lazy<NodeRepository>,
    private val phoneLocation: Lazy<PhoneLocationProvider>,
    private val buildConfig: BuildConfigProvider,
    private val scope: ApplicationCoroutineScope,
) : MeshCoreObserver {

    @Suppress("LongParameterList")
    internal constructor(
        store: MeshCoreAdminStore,
        companion: Lazy<MeshCoreCompanionRepository>,
        nodeRepository: Lazy<NodeRepository>,
        phoneLocation: Lazy<PhoneLocationProvider>,
        buildConfig: BuildConfigProvider,
        scope: ApplicationCoroutineScope,
        connector: ObserverConnector,
        now: () -> Long,
    ) : this(store, companion, nodeRepository, phoneLocation, buildConfig, scope) {
        this.connector = connector
        this.now = now
    }

    private var connector: ObserverConnector = MqttObserverConnector
    private var now: () -> Long = { nowMillis }

    private val _settings = MutableStateFlow(load())
    override val settings: StateFlow<ObserverSettings> = _settings.asStateFlow()

    private val _state = MutableStateFlow(idleState(_settings.value))
    override val state: StateFlow<ObserverState> = _state.asStateFlow()

    private val queue = Channel<RawTunnelPacket>(QUEUE_SIZE, BufferOverflow.DROP_OLDEST)
    private val lock = Mutex()
    private var session: ObserverSession? = null
    private var messages: ObserverMessages? = null
    private var retryAt = 0L
    private var phoneRegion: String? = null
    private var phoneAskedAt: Long? = null

    init {
        scope.launch { for (packet in queue) send(packet) }
    }

    override fun save(settings: ObserverSettings) {
        store.saveObserverSettings(Json.encodeToString(ObserverSettings.serializer(), settings))
        _settings.value = settings
        scope.launch {
            lock.withLock {
                disconnect()
                retryAt = 0
                phoneAskedAt = null
                _state.value = idleState(settings)
            }
        }
    }

    override fun publish(packet: RawTunnelPacket) {
        if (_settings.value.enabled) queue.trySend(packet)
    }

    private suspend fun send(packet: RawTunnelPacket) = lock.withLock {
        val settings = _settings.value
        if (!settings.enabled || !settings.isValid) return@withLock
        val failure = failureOf {
            val region = settings.iata.ifEmpty { radioRegion() ?: phoneRegion() ?: return@withLock }
            // A radio that moved to another region announces itself again under its topics.
            if (messages?.let { it.iata != region } == true) disconnect()
            val open = session?.takeIf { it.isConnected } ?: reconnect(settings, region) ?: return@withLock
            val format = messages ?: return@withLock
            format.packet(packet)?.let { open.publish(format.packetsTopic, it) }
        }
        if (failure != null) {
            // Only the class: broker errors can quote the address or the credentials.
            Logger.w { "MeshCore observer: publish failed (${failure::class.simpleName})" }
            disconnect()
            retryAt = now() + RETRY_AFTER_MILLIS
            _state.value = ObserverState.FAILED
        }
    }

    /**
     * What [block] failed with. A broker that does not answer in time counts too: that timeout is a cancellation, and
     * letting it out would end the only coroutine that reads the queue.
     */
    private suspend inline fun failureOf(block: () -> Unit): Throwable? = try {
        safeCatching(block).exceptionOrNull()
    } catch (e: TimeoutCancellationException) {
        currentCoroutineContext().ensureActive()
        e
    }

    private fun radioRegion(): String? {
        val node = nodeRepository.value.ourNodeInfo.value?.takeIf { it.validPosition != null } ?: return null
        return nearestIata(node.latitude, node.longitude)
    }

    /** One fix from the phone, asked again only after a while: every frame would keep the GPS on. */
    private suspend fun phoneRegion(): String? {
        val askedAt = phoneAskedAt
        if (askedAt != null && now() - askedAt < PHONE_REFRESH_MILLIS) return phoneRegion
        phoneAskedAt = now()
        val state =
            withTimeoutOrNull(PHONE_FIX_TIMEOUT_MILLIS) {
                phoneLocation.value.locationUpdates().first { it.hasFix || !it.permissionGranted }
            }
        state?.location?.let { phoneRegion = nearestIata(it.latitude, it.longitude) }
        return phoneRegion
    }

    @Suppress("ReturnCount")
    private suspend fun reconnect(settings: ObserverSettings, region: String): ObserverSession? {
        if (now() < retryAt) return null
        disconnect()
        val identity = identity() ?: return null
        val publicKeyHex = identity.publicKey.hex()
        val name = companion.value.data.value.profile.name.ifBlank { "observer-${publicKeyHex.take(NAME_KEY_CHARS)}" }
        val format = ObserverMessages(region, name, publicKeyHex)
        val useToken = settings.auth == ObserverAuth.TOKEN
        val opened =
            connector.connect(
                ObserverLogin(
                    address = settings.address,
                    clientId = "meshcore-observer-${publicKeyHex.take(CLIENT_ID_KEY_CHARS)}",
                    username = if (useToken) meshCoreTokenUsername(publicKeyHex) else settings.username,
                    password =
                    when {
                        useToken -> meshCoreAuthToken(identity, settings.host.trim(), now() / MILLIS_PER_SECOND)
                        settings.usesBundledPassword -> buildConfig.catMeshMqttPassword
                        else -> settings.password
                    },
                    statusTopic = format.statusTopic,
                    offlineMessage = format.status(online = false, nowMillis = now()),
                ),
            )
        session = opened
        messages = format
        opened.publish(format.statusTopic, format.status(online = true, nowMillis = now()), retain = true)
        _state.value = ObserverState.CONNECTED
        return opened
    }

    /** Says goodbye first: a clean disconnect does not send the will. */
    private suspend fun disconnect() {
        val open = session ?: return
        val format = messages
        session = null
        messages = null
        failureOf {
            if (open.isConnected && format != null) {
                open.publish(format.statusTopic, format.status(online = false, nowMillis = now()), retain = true)
            }
        }
        failureOf { open.close() }
    }

    private fun identity(): MeshCoreIdentity? = store.identity()?.let {
        MeshCoreIdentity.restore(it.publicKeyHex.decodeHex(), it.privateKeyHex.decodeHex())
    }

    /** A store that cannot be read leaves the observer off; one with nothing in it is a fresh install. */
    private fun load(): ObserverSettings {
        val stored = safeCatching { store.observerSettings() }
        val text = stored.getOrNull()
        return when {
            text != null -> safeCatching { Json.decodeFromString(ObserverSettings.serializer(), text) }.getOrNull()
            stored.isSuccess -> ObserverSettings.initial(buildConfig.catMeshMqttPassword.isNotEmpty())
            else -> null
        } ?: ObserverSettings()
    }

    private fun idleState(settings: ObserverSettings) =
        if (settings.enabled) ObserverState.WAITING else ObserverState.OFF

    private companion object {
        const val QUEUE_SIZE = 64
        const val RETRY_AFTER_MILLIS = 30_000L
        const val PHONE_REFRESH_MILLIS = 10 * 60_000L
        const val PHONE_FIX_TIMEOUT_MILLIS = 5_000L
        const val MILLIS_PER_SECOND = 1000L
        const val NAME_KEY_CHARS = 8
        const val CLIENT_ID_KEY_CHARS = 16
    }
}
