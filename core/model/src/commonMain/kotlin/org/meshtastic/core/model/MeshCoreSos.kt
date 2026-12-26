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
package org.meshtastic.core.model

import org.meshtastic.core.common.util.NumberFormatter

/** The text of an SOS: readable in any app, and recognised by this one to sound an alarm. */
object MeshCoreSos {
    private const val MARKER = "🆘 SOS"
    private const val BELL_CODE = 7
    private const val DECIMALS = 5

    /**
     * The SOS message with [position] (latitude, longitude) when known. On Meshtastic a bell character is added, which
     * official firmware and apps treat as an alert.
     */
    fun text(position: Pair<Double, Double>?, profile: MeshProfile): String {
        val where = position?.let { "${degrees(it.first)},${degrees(it.second)}" } ?: "?"
        val bell = if (profile == MeshProfile.MESHTASTIC) Char(BELL_CODE).toString() else ""
        return "$MARKER $where$bell"
    }

    /** True when [message] is an SOS, also behind a reply mention or a channel "name: " prefix. */
    fun isSos(message: String): Boolean {
        val body = MeshCoreTapback.stripMention(message)
        return body.startsWith(MARKER) || body.substringAfter(": ", "").startsWith(MARKER)
    }

    /** Never in scientific notation, which `Double.toString` uses within about 100 m of a zero meridian. */
    private fun degrees(value: Double): String = NumberFormatter.formatInvariant(value, DECIMALS)
}
