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
package org.meshtastic.feature.node.jencore

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.KoinViewModel
import org.meshtastic.core.common.BuildConfigProvider
import org.meshtastic.core.model.ObserverSettings
import org.meshtastic.core.model.nearestIata
import org.meshtastic.core.repository.MeshCoreObserver
import org.meshtastic.core.repository.NodeRepository

@KoinViewModel
class ObserverViewModel(
    private val observer: MeshCoreObserver,
    nodeRepository: NodeRepository,
    buildConfig: BuildConfigProvider,
) : ViewModel() {
    val settings = observer.settings
    val state = observer.state

    /** The region the radio's position gives, for the automatic choice; null without one. */
    val radioRegion =
        nodeRepository.ourNodeInfo.map { node ->
            node?.takeIf { it.validPosition != null }?.let { nearestIata(it.latitude, it.longitude) }
        }

    val hasBundledPassword = buildConfig.catMeshMqttPassword.isNotEmpty()

    fun save(settings: ObserverSettings) = observer.save(settings)
}
