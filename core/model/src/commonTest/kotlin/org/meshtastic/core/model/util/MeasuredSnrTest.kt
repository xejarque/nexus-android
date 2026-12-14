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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MeasuredSnrTest {

    @Test
    fun `a zero with an rssi is a reading at the noise floor`() {
        assertEquals(0f, measuredSnr(0f, -90))
    }

    @Test
    fun `a zero without an rssi was never measured`() {
        assertNull(measuredSnr(0f, null))
    }

    @Test
    fun `a non zero reading stands without an rssi`() {
        assertEquals(6.5f, measuredSnr(6.5f, null))
    }
}
