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

/** An argument's place in a [RadioCommand.template]. */
private val PLACEHOLDER = Regex("\\{(\\w+)\\}")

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
        val args = params.associate { it.key to values[it.key].orEmpty().trim() }
        val wrong = params.any { param ->
            val value = args.getValue(param.key)
            !(value.isEmpty() && param.optional) && !param.accepts(value)
        }
        if (wrong || leavesGap(values)) return null
        // Words are split before the arguments go in, so the spaces inside a password or a name are kept.
        val words =
            template
                .split(' ')
                .map { word -> PLACEHOLDER.replace(word) { args[it.groupValues[1]] ?: it.value } }
                .filter { it.isNotEmpty() }
        return addressed(words.joinToString(" "))
    }

    /**
     * True when an argument is filled after an optional one left blank. The firmware reads arguments by position, so it
     * would take the later value for the blank one.
     */
    fun leavesGap(values: Map<String, String>): Boolean = params
        .dropWhile { !(it.optional && values[it.key].orEmpty().isBlank()) }
        .any { values[it.key].orEmpty().isNotBlank() }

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

/** Meshtacore signs what it writes, `MESHTACORE: ` or `MESHTACORE <WORD>: `, so the verdict comes after that. */
private val MESHTACORE_SIGNATURE = Regex("^(?:🔴 |🚫 )?meshtacore(?: [a-z0-9_-]+)?: *")

/** How a signed Meshtacore refusal starts. */
private val MESHTACORE_FAILURE_STARTS =
    listOf(
        "invalid",
        "usage",
        "cannot",
        "can't",
        "missing",
        "failed",
        "alloc failed",
        "malloc failed",
        "encode failed",
        "packet alloc failed",
        "out of memory",
        "no contact ",
        "no free ",
        "no radio",
        "no se pudo",
        "companion disabled",
        "this radio ",
        "empty ",
    )

/** What a signed Meshtacore refusal says further along its first line, as in `SAVE failed` or `Node 'x' not found`. */
private val MESHTACORE_FAILURE =
    Regex(
        "\\b(failed|not found|not sent|not run|not started|not supported|not available|not allowed|not compiled in|" +
            "not in (this build|list|watchlist|db)|not included|unavailable|command queue full|" +
            "(list|table|slots|watchlist) full|already in progress|gave no reply|needs a request|is spaced|" +
            "invalid value|unable to|could not|does not accept|" +
            "unknown (command|subcommand|preset|channel|region|parent|list|hsc|bit|'))" +
            "|\\b(error|usage)\\b ?[-:]|\\berror$|^[a-z]+ (takes|expects) ",
    )

/** True when a CLI reply says the command did not happen. */
fun isFailureReply(reply: String): Boolean {
    val text = readbackValue(reply).lowercase()
    return FAILURE_WORDS.any { text.startsWith(it) } || isMeshtacoreRefusal(text)
}

private fun isMeshtacoreRefusal(text: String): Boolean {
    val signature = MESHTACORE_SIGNATURE.find(text) ?: return false
    val said = text.substring(signature.value.length).substringBefore('\n')
    // `INVALID <rule> ACTIVE` reports the firewall's rule for invalid packets, which is a success.
    val isRuleState = said.startsWith("invalid ") && (said.endsWith(" active") || said.endsWith(" disabled"))
    return !isRuleState &&
        (MESHTACORE_FAILURE_STARTS.any { said.startsWith(it) } || MESHTACORE_FAILURE.containsMatchIn(said))
}
