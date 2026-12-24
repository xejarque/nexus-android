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

internal fun toggle(key: String, on: String, off: String, optional: Boolean = false) =
    CommandParam.Toggle(key, on, off, optional)

internal fun choice(key: String, vararg options: String, optional: Boolean = false) =
    CommandParam.Choice(key, options.toList(), optional)

internal fun integer(key: String, min: Long, max: Long, optional: Boolean = false) =
    CommandParam.Integer(key, min, max, optional)

internal fun decimal(key: String, min: Double, max: Double, optional: Boolean = false) =
    CommandParam.Decimal(key, min, max, optional)

internal fun text(key: String, maxBytes: Int, optional: Boolean = false) =
    CommandParam.Text(key, maxBytes, optional = optional)

internal fun secretText(key: String, maxBytes: Int, optional: Boolean = false) =
    CommandParam.Text(key, maxBytes, secret = true, optional = optional)
