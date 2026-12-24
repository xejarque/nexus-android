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
package org.meshtastic.core.model.radiocommand

/** Every command the app offers for the connected radio, in menu order. */
val RADIO_COMMANDS: List<RadioCommand> =
    listOf(
        FIREWALL_COMMANDS,
        HOPS_COMMANDS,
        SECURITY_COMMANDS,
        RADIO_LINK_COMMANDS,
        IDENTITY_COMMANDS,
        OBSERVE_COMMANDS,
        TELEMETRY_COMMANDS,
        WATCHLIST_COMMANDS,
        VAULT_COMMANDS,
        CHANNELS_COMMANDS,
        HARDWARE_COMMANDS,
        MESSAGING_COMMANDS,
        AUTOMATION_COMMANDS,
        SYSTEM_COMMANDS,
        MESHCORE_COMMANDS,
        Z_SYSTEM_COMMANDS,
        Z_CLOCK_COMMANDS,
        Z_RADIO_COMMANDS,
        Z_IDENTITY_COMMANDS,
        Z_MESHCORE_COMMANDS,
        Z_MESHTASTIC_COMMANDS,
        Z_GPS_COMMANDS,
        Z_BOARD_COMMANDS,
        Z_WIFI_COMMANDS,
    )
        .flatten()
