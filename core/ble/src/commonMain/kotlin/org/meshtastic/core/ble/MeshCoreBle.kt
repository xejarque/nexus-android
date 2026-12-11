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
package org.meshtastic.core.ble

import kotlin.uuid.Uuid

/** Nordic UART as exposed by the MeshCore Companion. RX and TX are named from the radio's perspective. */
object MeshCoreBle {
    val service = Uuid.parse("6e400001-b5a3-f393-e0a9-e50e24dcca9e")
    val rx = Uuid.parse("6e400002-b5a3-f393-e0a9-e50e24dcca9e")
    val tx = Uuid.parse("6e400003-b5a3-f393-e0a9-e50e24dcca9e")
}
