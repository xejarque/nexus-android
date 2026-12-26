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
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import okio.ByteString.Companion.decodeHex
import org.koin.core.annotation.Single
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
import org.meshtastic.core.repository.MeshCoreAdminStore
import org.meshtastic.core.repository.MeshCoreCompanionRepository
import org.meshtastic.core.repository.MeshCoreObserver

/**
 * The broker session is opened by the first frame after the observer is turned on and reopened by a later one when it
 * dropped. Frames wait in a short queue that loses the oldest ones, so a slow broker never holds up the radio.
 */
@Single(binds = [MeshCoreObserver::class])
class MeshCoreObserverImpl(
    private val store: MeshCoreAdminStore,
    private val companion: Lazy<MeshCoreCompanionRepository>,
    private val scope: ApplicationCoroutineScope,
) : MeshCoreObserver {

    internal constructor(
        store: MeshCoreAdminStore,
        companion: Lazy<MeshCoreCompanionRepository>,
        scope: ApplicationCoroutineScope,
        connector: ObserverConnector,
        now: () -> Long,
    ) : this(store, companion, scope) {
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
            val open = session?.takeIf { it.isConnected } ?: reconnect(settings) ?: return@withLock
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

    @Suppress("ReturnCount")
    private suspend fun reconnect(settings: ObserverSettings): ObserverSession? {
        if (now() < retryAt) return null
        disconnect()
        val identity = identity() ?: return null
        val publicKeyHex = identity.publicKey.hex()
        val name = companion.value.data.value.profile.name.ifBlank { "observer-${publicKeyHex.take(NAME_KEY_CHARS)}" }
        val format = ObserverMessages(settings.iata, name, publicKeyHex)
        val useToken = settings.auth == ObserverAuth.TOKEN
        val opened =
            connector.connect(
                ObserverLogin(
                    address = settings.address,
                    clientId = "meshcore-observer-${publicKeyHex.take(CLIENT_ID_KEY_CHARS)}",
                    username = if (useToken) meshCoreTokenUsername(publicKeyHex) else settings.username,
                    password =
                    if (useToken) {
                        meshCoreAuthToken(identity, settings.host.trim(), now() / MILLIS_PER_SECOND)
                    } else {
                        settings.password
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

    private fun load(): ObserverSettings = safeCatching {
        store.observerSettings()?.let { Json.decodeFromString(ObserverSettings.serializer(), it) }
    }
        .getOrNull() ?: ObserverSettings()

    private fun idleState(settings: ObserverSettings) =
        if (settings.enabled) ObserverState.WAITING else ObserverState.OFF

    private companion object {
        const val QUEUE_SIZE = 64
        const val RETRY_AFTER_MILLIS = 30_000L
        const val MILLIS_PER_SECOND = 1000L
        const val NAME_KEY_CHARS = 8
        const val CLIENT_ID_KEY_CHARS = 16
    }
}
