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
package org.meshtastic.core.model.util

/**
 * [snr] as the radio measured it, for showing next to a message or a delivery report, or null when it is only the
 * protobuf default. `rx_snr` has no presence, so a packet the firmware built itself, or relayed without metrics, reads
 * 0. A genuine 0 dB reading is a live reception, which also carries an [rssi].
 */
fun measuredSnr(snr: Float?, rssi: Int?): Float? = snr?.takeUnless { it == 0f && rssi == null }
