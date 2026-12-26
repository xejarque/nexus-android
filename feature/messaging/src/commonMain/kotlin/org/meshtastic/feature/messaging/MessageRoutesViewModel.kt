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

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.KoinViewModel
import org.meshtastic.core.model.MeshCoreRouteReport
import org.meshtastic.core.model.MeshLog
import org.meshtastic.core.model.MessageRoute
import org.meshtastic.core.model.RawTunnelContact
import org.meshtastic.core.repository.JenCoreRawRepository
import org.meshtastic.core.repository.MeshLogRepository
import org.meshtastic.core.repository.RadioController
import org.meshtastic.core.ui.viewmodel.safeLaunch
import org.meshtastic.proto.PortNum

/** What the route view needs beyond the conversation: the reports kept in the packet log and the advert positions. */
@KoinViewModel
class MessageRoutesViewModel(
    private val meshLogRepository: MeshLogRepository,
    jenCoreRawRepository: JenCoreRawRepository,
    private val radioController: RadioController,
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    val contacts: Flow<List<RawTunnelContact>> = jenCoreRawRepository.observeContacts()

    /** The routes reported for every packet, for the message list. */
    val routesByPacket: Flow<Map<Int, List<MessageRoute>>> =
        meshLogRepository
            .getLogsFrom(MeshLog.NODE_NUM_LOCAL, PortNum.PRIVATE_APP.value)
            .map(::routesByPacket)
            .conflate()
            .flowOn(computeDispatcher)

    /** Every route Meshtacore reported for [packetId], in the order heard. */
    fun reportedRoutes(packetId: Int): Flow<List<MessageRoute>> = meshLogRepository
        .getLogsFrom(MeshLog.NODE_NUM_LOCAL, PortNum.PRIVATE_APP.value)
        .map { logs -> routesReported(logs, packetId) }
        .conflate()
        .flowOn(computeDispatcher)

    /** The answer comes up on its own, as for a traceroute asked from the node's page. */
    fun requestTraceroute(nodeNum: Int) {
        safeLaunch(tag = "requestTraceroute") {
            radioController.requestTraceroute(radioController.generatePacketId(), nodeNum)
        }
    }
}

/** [logs] come newest first. A route reported twice is kept once. */
internal fun routesByPacket(logs: List<MeshLog>): Map<Int, List<MessageRoute>> = logs
    .asReversed()
    .mapNotNull { log -> log.fromRadio.packet?.decoded?.payload?.let(MeshCoreRouteReport::parse) }
    .groupBy({ it.packetId }, { it.route })
    .mapValues { (_, routes) -> routes.distinctBy { it.relays } }

internal fun routesReported(logs: List<MeshLog>, packetId: Int): List<MessageRoute> =
    routesByPacket(logs)[packetId].orEmpty()
