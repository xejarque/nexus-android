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

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.common.util.MetricFormatter
import org.meshtastic.core.model.AckInfo
import org.meshtastic.core.model.MeshCoreEcho
import org.meshtastic.core.model.MeshCoreHashNames
import org.meshtastic.core.model.Message
import org.meshtastic.core.model.MessageStatus
import org.meshtastic.core.model.Node
import org.meshtastic.core.model.RxSfTier
import org.meshtastic.core.model.util.measuredSnr
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.jencore_hops
import org.meshtastic.core.resources.jencore_path
import org.meshtastic.core.resources.jencore_region_name

/**
 * Whether an outgoing message's status line shows the "repeated by N" summary in place of its delivery status.
 *
 * A failed message keeps its failure text. A relay's implicit ACK followed by MAX_RETRANSMIT leaves the ACK list in
 * place with status ERROR; showing "repeated by 1" there would hide that the message was never delivered.
 */
internal fun Message.showsRepeatedBy(count: Int = acks.size): Boolean =
    fromLocal && count > 0 && status != MessageStatus.ERROR

/** Formats each ACK's return-path relay with the same name+hex spelling used for received chat messages. */
internal fun formatAckSummary(acks: List<AckInfo>, nodes: List<Node>, ourNodeNum: Int?): String =
    acks.map { formatAck(it, nodes, ourNodeNum) }.filter { it.isNotBlank() }.joinToString("\n")

private fun formatAck(ack: AckInfo, nodes: List<Node>, ourNodeNum: Int?): String {
    val hex = ack.relayNode?.let { (it and RELAY_MASK).toString(HEX_RADIX).uppercase().padStart(RELAY_HEX_LENGTH, '0') }
    val name =
        ack.relayNode?.let {
            Node.getRelayNode(it, nodes, ourNodeNum)?.user?.short_name?.takeIf { shortName -> shortName.isNotBlank() }
        }
    val relay = hex?.let { if (name == null) "0x$it" else "$name 0x$it" }
    val hops = ack.hopsUsed.takeIf { it >= 0 && ack.hasRadioMeasurement() }
    return listOfNotNull(
        relay,
        ack.rssi?.let { MetricFormatter.rssi(it) },
        measuredSnr(ack.snr, ack.rssi)?.let { MetricFormatter.snr(it, 1) },
        ack.frequencyError?.let { "Δf ${MetricFormatter.frequencyError(it)}" },
        ack.codingRate?.let { "CR ${it + CODING_RATE_OFFSET}" },
        RxSfTier.of(ack.sfTier)?.compactLabel,
        hops?.let { "$it hops" },
    )
        // Lines wrap between metrics, never inside one.
        .joinToString(" · ") { it.replace(' ', NO_BREAK_SPACE) }
}

private const val RELAY_MASK = 0xFF
private const val HEX_RADIX = 16
private const val RELAY_HEX_LENGTH = 2
private const val CODING_RATE_OFFSET = 4
internal const val NO_BREAK_SPACE = '\u00A0'

/** False for a delivery report the radio built without hearing anything: its hop counters are placeholders. */
private fun AckInfo.hasRadioMeasurement() =
    rssi != null || measuredSnr(snr, rssi) != null || (frequencyError ?: 0f) != 0f

/**
 * The reports that prove a MeshCore message was heard: by a repeater or the contact. A Companion radio also reports
 * that it merely accepted the text, with no hop counters and no signal, which is not one.
 */
internal fun Message.meshCoreDeliveryAcks() = acks.filter { it.hopsUsed >= 0 || it.hasRadioMeasurement() }

@Composable
internal fun meshCoreDeliverySummary(echo: MeshCoreEcho, names: MeshCoreHashNames): String {
    val hops = stringResource(Res.string.jencore_hops, echo.path.size)
    val hashes = echo.path.joinToString(" → ") { names.label(it.hex()) }
    return listOfNotNull(
        hashes.takeIf { it.isNotBlank() }?.let { stringResource(Res.string.jencore_path, it) },
        hops,
        echo.regionName?.let { stringResource(Res.string.jencore_region_name, it) },
        echo.rssi?.let { MetricFormatter.rssi(it) },
        echo.snr?.let { MetricFormatter.snr(it, 1) },
    )
        .joinToString(" · ")
}
