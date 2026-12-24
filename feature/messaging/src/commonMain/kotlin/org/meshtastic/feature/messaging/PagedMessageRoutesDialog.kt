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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.meshtastic.core.model.MeshProfile
import org.meshtastic.core.model.Message
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.message_routes_heard_back
import org.meshtastic.core.resources.message_routes_traceroute_requested
import org.meshtastic.core.resources.message_routes_your_radio
import org.meshtastic.core.resources.unknown
import org.meshtastic.core.ui.util.LocalMeshProfile
import org.meshtastic.core.ui.util.rememberShowToastResource

/** Gathers what the route view shows for [message] of the open conversation. */
@Composable
internal fun PagedMessageRoutesDialog(
    message: Message,
    state: MessageListPagedState,
    isDirectMessage: Boolean,
    onDismiss: () -> Unit,
) {
    val viewModel: MessageRoutesViewModel = koinViewModel()
    val reported by
        remember(message.packetId) { viewModel.reportedRoutes(message.packetId) }
            .collectAsStateWithLifecycle(emptyList())
    val contacts by viewModel.contacts.collectAsStateWithLifecycle(emptyList())
    val isMeshCore = (message.meshProfile ?: LocalMeshProfile.current) == MeshProfile.MESHCORE
    val echo =
        if (isMeshCore && !isDirectMessage) {
            state.meshCoreChannelName?.let { state.meshCoreEchoes.find(message.text, message.receivedTime, it) }
        } else {
            null
        }
    val ourNode = state.ourNode
    val locator =
        remember(isMeshCore, state.nodes, contacts, ourNode?.num) {
            if (isMeshCore) {
                RelayLocator.meshCore(state.nodes, contacts)
            } else {
                RelayLocator.meshtastic(state.nodes, ourNode?.num)
            }
        }
    val yourRadio = stringResource(Res.string.message_routes_your_radio)
    val heardBack = stringResource(Res.string.message_routes_heard_back)
    val unknownSender = stringResource(Res.string.unknown)
    val names =
        RouteNames(
            origin = if (message.fromLocal) yourRadio else senderName(message).ifBlank { unknownSender },
            destination = if (message.fromLocal) heardBack else yourRadio,
            isEcho = message.fromLocal,
            relay = { hex ->
                if (isMeshCore) {
                    state.meshCoreNames.label(hex)
                } else {
                    relayNodeLabel(hex.toInt(HEX_RADIX), state.nodes, ourNode?.num) ?: hex
                }
            },
        )
    val us = ourNode?.toPoint()
    val scope = rememberCoroutineScope()
    val showToast = rememberShowToastResource()
    // The answer and its map open over the conversation, so this view has to get out of the way.
    val onTraceroute =
        tracerouteTarget(message, isMeshCore)?.let { nodeNum ->
            {
                viewModel.requestTraceroute(nodeNum)
                scope.launch { showToast(Res.string.message_routes_traceroute_requested) }
                onDismiss()
            }
        }

    MessageRoutesDialog(
        routes = messageRoutes(message, isMeshCore, reported, echo),
        names = names,
        plot = { route ->
            routeMapPlot(message.packetId, route, if (message.fromLocal) us else message.node.toPoint(), us, locator)
        },
        onDismiss = onDismiss,
        onTraceroute = onTraceroute,
    )
}

private const val HEX_RADIX = 16
