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
package org.meshtastic.core.repository

import kotlinx.coroutines.flow.StateFlow
import org.meshtastic.core.model.ObserverSettings
import org.meshtastic.core.model.ObserverState
import org.meshtastic.core.model.RawTunnelPacket

/** Publishes the MeshCore frames the radio hears to the broker the user chose. */
interface MeshCoreObserver {
    val settings: StateFlow<ObserverSettings>
    val state: StateFlow<ObserverState>

    /** Stores [settings], secrets included, and drops the current connection so they take effect. */
    fun save(settings: ObserverSettings)

    /** Queues one heard frame; does nothing while the observer is off. */
    fun publish(packet: RawTunnelPacket)
}
