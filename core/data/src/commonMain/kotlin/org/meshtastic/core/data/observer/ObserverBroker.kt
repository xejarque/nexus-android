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

import org.meshtastic.core.network.repository.KermitMqttLogger
import org.meshtastic.core.network.repository.MQTT_KEEPALIVE_SECONDS
import org.meshtastic.core.network.repository.mqttTlsConfig
import org.meshtastic.core.network.repository.mqttTransportFactory
import org.meshtastic.mqtt.ConnectionState
import org.meshtastic.mqtt.MqttClient
import org.meshtastic.mqtt.MqttEndpoint
import org.meshtastic.mqtt.MqttLogLevel
import org.meshtastic.mqtt.MqttMessage
import org.meshtastic.mqtt.QoS

/** What one broker session needs; [offlineMessage] is left as the will on [statusTopic]. */
internal class ObserverLogin(
    val address: String,
    val clientId: String,
    val username: String,
    val password: String,
    val statusTopic: String,
    val offlineMessage: String,
)

/** A connected, publish-only broker session. */
internal interface ObserverSession {
    val isConnected: Boolean

    suspend fun publish(topic: String, payload: String, retain: Boolean = false)

    suspend fun close()
}

internal fun interface ObserverConnector {
    suspend fun connect(login: ObserverLogin): ObserverSession
}

/**
 * Connects with the app's MQTT client. It does not reconnect by itself: a token password expires, so each new session
 * is built from fresh credentials.
 */
internal object MqttObserverConnector : ObserverConnector {
    @Suppress("TooGenericExceptionCaught")
    override suspend fun connect(login: ObserverLogin): ObserverSession {
        val client =
            MqttClient(login.clientId) {
                transportFactory = mqttTransportFactory(mqttTlsConfig())
                keepAliveSeconds = MQTT_KEEPALIVE_SECONDS
                autoReconnect = false
                username = login.username.ifEmpty { null }
                if (login.password.isNotEmpty()) password(login.password)
                will {
                    topic = login.statusTopic
                    payload(login.offlineMessage)
                    retain = true
                }
                logger = KermitMqttLogger()
                // Lower levels would write the broker address and topics, which carry the region and the key.
                logLevel = MqttLogLevel.WARN
            }
        var connected = false
        try {
            client.connect(MqttEndpoint.parse(login.address))
            connected = true
        } finally {
            if (!connected) client.close()
        }
        return MqttObserverSession(client)
    }
}

private class MqttObserverSession(private val client: MqttClient) : ObserverSession {
    override val isConnected: Boolean
        get() = client.connectionState.value == ConnectionState.Connected

    override suspend fun publish(topic: String, payload: String, retain: Boolean) {
        client.publish(MqttMessage(topic, payload.encodeToByteArray(), QoS.AT_MOST_ONCE, retain))
    }

    override suspend fun close() {
        client.close()
    }
}
