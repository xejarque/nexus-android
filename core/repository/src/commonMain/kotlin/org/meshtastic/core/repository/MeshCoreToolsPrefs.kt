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

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import org.meshtastic.core.model.MeshCoreManualRoute
import org.meshtastic.core.model.RepeaterSample

/** What the phone keeps for the MeshCore tools and the SOS button. */
interface MeshCoreToolsPrefs {
    /** Routes the user typed, by the contact's public key in hex. */
    val manualRoutes: StateFlow<Map<String, MeshCoreManualRoute>>

    /** A null [route] goes back to the learned one. */
    fun setManualRoute(keyHex: String, route: MeshCoreManualRoute?)

    /** Names of nearby channels the user does not want to hear about again. */
    val ignoredChannels: StateFlow<Set<String>>

    fun ignoreChannel(name: String)

    /** Off until the user turns it on: shows the SOS button and sounds an alarm on a received SOS. */
    val sosEnabled: StateFlow<Boolean>

    fun setSosEnabled(enabled: Boolean)

    /** Readings of one repeater, oldest first. */
    fun history(keyHex: String): Flow<List<RepeaterSample>>

    fun addSample(keyHex: String, sample: RepeaterSample)
}
