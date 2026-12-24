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
package org.meshtastic.core.network.radio

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull

private const val RUN_CLI: Byte = 0x42
private const val CLI_REPLY: Byte = 0x1D

class MeshCoreCliCodecTest {

    private val codec = MeshCoreCompanionCodec

    private fun reply(text: String) = byteArrayOf(CLI_REPLY) + text.encodeToByteArray()

    @Test
    fun `a CLI line is framed with its command byte and tag`() {
        val expected = byteArrayOf(RUN_CLI) + "07|get name".encodeToByteArray()

        assertContentEquals(expected, codec.runCli(7, "get name"))
    }

    @Test
    fun `only the reply with the same tag is read`() {
        assertEquals("> Hill", codec.cliReply(reply("07|> Hill"), 7))
        assertNull(codec.cliReply(reply("06|> old"), 7))
    }
}
