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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val PLACEHOLDER = Regex("\\{(\\w+)\\}")

class RadioCommandCatalogTest {

    private fun command(id: String) = RADIO_COMMANDS.single { it.id == id }

    @Test
    fun `every command has its own id`() {
        assertEquals(emptyList(), RADIO_COMMANDS.groupBy { it.id }.filterValues { it.size > 1 }.keys.toList())
    }

    @Test
    fun `the arguments of a template are the ones declared`() {
        RADIO_COMMANDS.forEach { command ->
            val marked = PLACEHOLDER.findAll(command.template).map { it.groupValues[1] }.toSet()

            assertEquals(marked, command.params.map { it.key }.toSet(), command.id)
        }
    }

    @Test
    fun `arguments are declared in the order the firmware reads them`() {
        RADIO_COMMANDS.forEach { command ->
            val marked = PLACEHOLDER.findAll(command.template).map { it.groupValues[1] }.toList()

            assertEquals(marked, command.params.map { it.key }, command.id)
        }
    }

    @Test
    fun `an argument after a blank optional one gives no line as it would take its place`() {
        val fsk = command("mtc_fsk")

        assertNull(fsk.line(mapOf("bitrate" to "50", "preamble" to "16")))
        assertTrue(fsk.leavesGap(mapOf("bitrate" to "50", "preamble" to "16")))
        assertEquals("/mtcl FSK 50 25", fsk.line(mapOf("bitrate" to "50", "deviation" to "25")))
        assertFalse(fsk.leavesGap(mapOf("bitrate" to "50", "deviation" to "25")))
        assertNull(command("mtc_flrc").line(mapOf("bitrate" to "650", "cr" to "2", "preamble" to "16")))
        assertFalse(command("mtc_skey").leavesGap(mapOf("key" to "abc")), "a required blank is not a gap")
    }

    @Test
    fun `the spaces inside a password are kept`() {
        assertEquals("set prv.key two  spaces", command("zc_prv_key_set").line(mapOf("value" to "two  spaces")))
        assertEquals("/mtcl ADDCH my  club", command("mtc_addch").line(mapOf("name" to "my  club")))
    }

    @Test
    fun `a refusal signed by meshtacore is told apart`() {
        listOf(
            "MESHTACORE: Invalid Preamble (6-1024)",
            "MESHTACORE: Usage - TX [ON|OFF]",
            "MESHTACORE: SAVE failed. Previous vault preserved.",
            "MESHTACORE: node 'abc' not found",
            "MESHTACORE: DELNODE Error - Node 'abc' not found",
            "MESHTACORE CONVOLUTIONAL: usage CONVOLUTIONAL [ON [8|9]|OFF]",
            "MESHTACORE: Unknown command 'FOO'",
            "MESHTACORE: NIGN list full (64)",
        )
            .forEach { assertTrue(isFailureReply(it), it) }
        listOf(
            "MESHTACORE: INVALID NULL ACTIVE",
            "MESHTACORE: Status sent (no traffic)",
            "MESHTACORE: AirTag Beacon DISABLED",
            "MESHTACORE STATS:\nrxSeen 4 (fld:1 dir:1 dup:1 drop:1)",
            "> Invalidated",
        )
            .forEach { assertFalse(isFailureReply(it), it) }
    }

    @Test
    fun `every menu has commands`() {
        val used = RADIO_COMMANDS.map { it.category }.toSet()

        assertEquals(RadioCommandCategory.entries.toSet(), used)
    }

    @Test
    fun `a meshtacore command is typed after its local word and a zephtacore one as it is`() {
        assertTrue(command("mtc_skey").line(mapOf("slot" to "1", "key" to "abc"))!!.startsWith("/mtcl SKEY 1 "))
        assertEquals("set prv.key abc", command("zc_prv_key_set").line(mapOf("value" to "abc")))
    }

    @Test
    fun `a missing or out of range argument gives no line`() {
        val skey = command("mtc_skey")

        assertNull(skey.line(mapOf("slot" to "9", "key" to "abc")))
        assertNull(skey.line(mapOf("slot" to "1")))
        assertNull(skey.line(mapOf("slot" to "1", "key" to "a\nb")))
    }

    @Test
    fun `an optional argument left blank is not sent`() {
        val line = command("mtc_addch").line(mapOf("name" to "club", "psk" to " "))

        assertEquals("/mtcl ADDCH club", line)
    }

    @Test
    fun `a line too long for the radio is refused`() {
        assertNull(command("zc_prv_key_set").line(mapOf("value" to "x".repeat(200))))
    }

    @Test
    fun `keys and passwords are marked secret`() {
        RADIO_COMMANDS.filter { command -> command.params.any { it is CommandParam.Text && it.secret } }
            .forEach { assertTrue(it.secret, it.id) }
    }

    @Test
    fun `commands that can cut the radio off are dangerous`() {
        val risky = listOf("poweroff", "shutdown", "start dfu", "erase", "set prv.key", "tempradio", "clkreboot")
        val found = RADIO_COMMANDS.filter { command ->
            command.category.firmware == RadioFirmware.ZEPHTACORE && risky.any { command.name == it }
        }

        assertFalse(found.isEmpty())
        found.forEach { assertEquals(RadioCommandRisk.DANGER, it.risk, it.id) }
    }

    @Test
    fun `a get reply gives its value and an error is told apart`() {
        assertEquals("22", readbackValue("> 22"))
        assertTrue(isFailureReply("Error: not supported on companion"))
        assertTrue(isFailureReply("Unknown command"))
        assertFalse(isFailureReply("> Errol"))
        assertFalse(isFailureReply("OK"))
    }
}
