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
package org.meshtastic.feature.messaging

import org.meshtastic.core.model.AckInfo
import org.meshtastic.core.model.MeshCoreEcho
import org.meshtastic.core.model.Message
import org.meshtastic.core.model.MessageRoute
import org.meshtastic.core.model.util.measuredSnr

/**
 * Every route known for [message], from the fullest source there is: the ones Meshtacore [reported], the copies the raw
 * tunnel heard in [echo], or the single one the message and its ACKs carry.
 */
internal fun messageRoutes(
    message: Message,
    isMeshCore: Boolean,
    reported: List<MessageRoute>,
    echo: MeshCoreEcho?,
): List<MessageRoute> = reported
    .ifEmpty { echo?.routes.orEmpty() }
    .ifEmpty { if (message.fromLocal) ackRoutes(message, isMeshCore) else listOfNotNull(receivedRoute(message)) }

/**
 * The node a traceroute can ask for the whole way of [message]: a Meshtastic packet only names the hops it used and its
 * last relay, so only the sender of a received one can be asked.
 */
internal fun tracerouteTarget(message: Message, isMeshCore: Boolean): Int? =
    message.node.num.takeUnless { isMeshCore || message.fromLocal }

/** Who wrote a received message; a channel sender the radio does not know is only named in front of the text. */
internal fun senderName(message: Message): String =
    message.node.displayName.ifBlank { message.text.substringBefore(": ", missingDelimiterValue = "") }

/** The route of the one copy of a received message the radio handed over; null when it says nothing about it. */
private fun receivedRoute(message: Message): MessageRoute? {
    if (message.viaMqtt) return null
    val jenCorePath = message.jenCoreMetadata?.takeIf { it.isJenCore }?.hashes()?.map { it.hex() }
    val relays =
        jenCorePath
            ?: listOfNotNull(
                receivedRelayNode(message.relayNode, message.hopsAway, message.viaMqtt, message.transportMechanism)
                    .toRelayHex(),
            )
    val route =
        MessageRoute(
            relays = relays,
            hopCount = hopCountOf(message.hopsAway, relays),
            snr = measuredSnr(message.snr, message.rssi),
            rssi = message.rssi,
        )
    return route.takeIf { it.saysAnything() }
}

/** The repeats of our own message that came back: one per ACK that was heard from somewhere. */
private fun ackRoutes(message: Message, isMeshCore: Boolean): List<MessageRoute> {
    val acks = if (isMeshCore) message.meshCoreDeliveryAcks() else message.acks
    return acks.map(::ackRoute).filter { it.saysAnything() }.distinctBy { it.relays to it.hopCount }
}

private fun ackRoute(ack: AckInfo): MessageRoute {
    val relays = listOfNotNull(ack.relayNode.toRelayHex())
    return MessageRoute(
        relays = relays,
        hopCount = hopCountOf(ack.hopsUsed, relays),
        snr = measuredSnr(ack.snr, ack.rssi),
        rssi = ack.rssi,
    )
}

private fun hopCountOf(reported: Int, relays: List<String>): Int =
    if (reported < 0 && relays.isEmpty()) MessageRoute.UNKNOWN_HOPS else maxOf(reported, relays.size)

private fun MessageRoute.saysAnything(): Boolean = hopCount != MessageRoute.UNKNOWN_HOPS || snr != null || rssi != null

/** The relay byte as two hex digits; null for none. */
private fun Int?.toRelayHex(): String? =
    this?.and(RELAY_MASK)?.takeIf { it != 0 }?.toString(HEX_RADIX)?.padStart(RELAY_HEX_LENGTH, '0')

private const val RELAY_MASK = 0xFF
private const val HEX_RADIX = 16
private const val RELAY_HEX_LENGTH = 2
