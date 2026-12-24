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

/** The firmware whose commands a [RadioCommand] belongs to. */
enum class RadioFirmware {
    MESHTACORE,
    ZEPHTACORE,
}

/** How careful the app must be before running a command. */
enum class RadioCommandRisk {
    /** Only reads; sent at once. */
    READ,

    /** Changes something; confirmed first. */
    CHANGE,

    /** Can cut the app off, lose data or change how the radio is reached; needs an explicit acknowledgment. */
    DANGER,
}

private const val MESHTACORE_ROOT = "/mtcl"
private const val MESHCORE_ROOT = "/mcl"

/**
 * One menu of commands. [root] is the word a Meshtacore command is typed after, which keeps it inside the connected
 * radio; ZephtaCore commands go to the radio's CLI as they are.
 */
enum class RadioCommandCategory(val firmware: RadioFirmware, val root: String = "") {
    FIREWALL(RadioFirmware.MESHTACORE, MESHTACORE_ROOT),
    HOPS(RadioFirmware.MESHTACORE, MESHTACORE_ROOT),
    SECURITY(RadioFirmware.MESHTACORE, MESHTACORE_ROOT),
    RADIO(RadioFirmware.MESHTACORE, MESHTACORE_ROOT),
    IDENTITY(RadioFirmware.MESHTACORE, MESHTACORE_ROOT),
    OBSERVE(RadioFirmware.MESHTACORE, MESHTACORE_ROOT),
    TELEMETRY(RadioFirmware.MESHTACORE, MESHTACORE_ROOT),
    WATCHLIST(RadioFirmware.MESHTACORE, MESHTACORE_ROOT),
    VAULT(RadioFirmware.MESHTACORE, MESHTACORE_ROOT),
    CHANNELS(RadioFirmware.MESHTACORE, MESHTACORE_ROOT),
    HARDWARE(RadioFirmware.MESHTACORE, MESHTACORE_ROOT),
    MESSAGING(RadioFirmware.MESHTACORE, MESHTACORE_ROOT),
    AUTOMATION(RadioFirmware.MESHTACORE, MESHTACORE_ROOT),
    SYSTEM(RadioFirmware.MESHTACORE, MESHTACORE_ROOT),
    MESHCORE(RadioFirmware.MESHTACORE, MESHCORE_ROOT),
    Z_SYSTEM(RadioFirmware.ZEPHTACORE),
    Z_CLOCK(RadioFirmware.ZEPHTACORE),
    Z_RADIO(RadioFirmware.ZEPHTACORE),
    Z_IDENTITY(RadioFirmware.ZEPHTACORE),
    Z_MESHCORE(RadioFirmware.ZEPHTACORE),
    Z_MESHTASTIC(RadioFirmware.ZEPHTACORE),
    Z_GPS(RadioFirmware.ZEPHTACORE),
    Z_BOARD(RadioFirmware.ZEPHTACORE),
    Z_WIFI(RadioFirmware.ZEPHTACORE),
}

/** One argument of a command, shown as a typed control. An [optional] one left blank is not sent. */
sealed interface CommandParam {
    val key: String
    val optional: Boolean

    /** True when [value], already trimmed, may be sent. */
    fun accepts(value: String): Boolean

    data class Toggle(
        override val key: String,
        val on: String,
        val off: String,
        override val optional: Boolean = false,
    ) : CommandParam {
        override fun accepts(value: String) = value == on || value == off
    }

    data class Choice(override val key: String, val options: List<String>, override val optional: Boolean = false) :
        CommandParam {
        override fun accepts(value: String) = value in options
    }

    data class Integer(
        override val key: String,
        val min: Long,
        val max: Long,
        override val optional: Boolean = false,
    ) : CommandParam {
        override fun accepts(value: String) = value.toLongOrNull()?.let { it in min..max } == true
    }

    data class Decimal(
        override val key: String,
        val min: Double,
        val max: Double,
        override val optional: Boolean = false,
    ) : CommandParam {
        override fun accepts(value: String) = value.toDoubleOrNull()?.let { it in min..max } == true
    }

    data class Text(
        override val key: String,
        val maxBytes: Int,
        val secret: Boolean = false,
        override val optional: Boolean = false,
    ) : CommandParam {
        override fun accepts(value: String) =
            value.isNotEmpty() && value.encodeToByteArray().size <= maxBytes && value.none { it < ' ' }
    }
}

/** The longest Meshtastic text the app offers to type, in bytes. */
private const val MAX_MESHTACORE_BYTES = 200

/** A ZephtaCore companion frame holds 175 bytes of command line, three of them the request tag. */
private const val MAX_ZEPHTACORE_BYTES = 172

/**
 * One command of the connected radio's firmware. [template] marks each of [params] as `{key}`. [readback] is the
 * command that reports the current value, and a [secret] command carries or returns a key or password, so it is never
 * kept.
 */
data class RadioCommand(
    val id: String,
    val template: String,
    val params: List<CommandParam> = emptyList(),
    val risk: RadioCommandRisk = RadioCommandRisk.READ,
    val readback: String? = null,
    val secret: Boolean = false,
    val category: RadioCommandCategory = RadioCommandCategory.SYSTEM,
) {
    /** The command word(s) without arguments, for display and search. */
    val name: String
        get() = template.substringBefore('{').trim()

    /** The line to send for [values], or null while an argument is missing or wrong, or the line is too long. */
    fun line(values: Map<String, String> = emptyMap()): String? {
        var text = template
        for (param in params) {
            val value = values[param.key].orEmpty().trim()
            val omitted = value.isEmpty() && param.optional
            if (!omitted && !param.accepts(value)) return null
            text = text.replace("{${param.key}}", value)
        }
        return addressed(text.split(' ').filter { it.isNotEmpty() }.joinToString(" "))
    }

    /** The line that reads the current value, or null when the firmware has no way to ask. */
    fun readbackLine(): String? = readback?.let(::addressed)

    private fun addressed(body: String): String? {
        val isMeshtacore = category.firmware == RadioFirmware.MESHTACORE
        val line = if (isMeshtacore) "${category.root} $body" else body
        val limit = if (isMeshtacore) MAX_MESHTACORE_BYTES else MAX_ZEPHTACORE_BYTES
        return line.takeIf { it.encodeToByteArray().size <= limit }
    }
}

/** The value in a CLI reply to a get, which the firmware writes as `> value`. */
fun readbackValue(reply: String): String = reply.trim().removePrefix(">").trim()

private val FAILURE_WORDS = listOf("error", "err ", "err:", "err -", "unknown", "board not supported")

/** True when a CLI reply says the command did not happen. */
fun isFailureReply(reply: String): Boolean =
    readbackValue(reply).lowercase().let { text -> FAILURE_WORDS.any { text.startsWith(it) } }
