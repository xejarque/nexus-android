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

import okio.ByteString.Companion.encodeUtf8
import okio.ByteString.Companion.toByteString

/** A reply or reaction written inside the text of a MeshCore message, as other MeshCore apps do. */
sealed interface MeshCoreTapback {
    /** A message that answers one by [author]; [preview] is the start of the quoted text, when it carries one. */
    data class Reply(val author: String, val body: String, val preview: String?) : MeshCoreTapback

    /**
     * An [emoji] on the message identified by [hash]. [dartHash] tells the meshcore-open hash from the MeshCore One
     * one. [author] is named only by MeshCore One channel reactions.
     */
    data class Reaction(val emoji: String, val hash: String, val dartHash: Boolean, val author: String? = null) :
        MeshCoreTapback

    /** An earlier message a tapback may point at, with the time its sender wrote it in epoch seconds. */
    data class Target(val author: String, val text: String, val timestamp: Long, val fromLocal: Boolean)

    companion object {
        private val REPLY = Regex("^@\\[([^\\]]+)](?:[ \\t]*\\n>([^\\n]*)\\n|\\s*)([\\s\\S]+)$")
        private val LEADING_MENTION = Regex("^@\\[[^\\]]+](?:[ \\t]*\\n>[^\\n]*\\n|\\s*)")
        private val OPEN_REACTION = Regex("^r:([0-9a-f]{4}):([0-9a-f]{2})$")
        private val ONE_REACTION = Regex("^([^\\n@]{1,16}?)(?:@\\[([^\\]]+)])?\\n([0-9a-hjkmnp-tv-z]{8})$")
        private const val HEX = 16

        fun parse(text: String): MeshCoreTapback? = parseReaction(text) ?: parseReply(text)

        private fun parseReply(text: String): Reply? {
            val match = REPLY.find(text) ?: return null
            val (author, preview, body) = match.destructured
            return Reply(author, body, preview.removeSuffix("..").ifEmpty { null })
        }

        @Suppress("ReturnCount")
        private fun parseReaction(text: String): Reaction? {
            OPEN_REACTION.find(text)?.let { match ->
                val (hash, index) = match.destructured
                val emoji = OPEN_EMOJIS.getOrNull(index.toInt(HEX)) ?: return null
                return Reaction(emoji, hash, dartHash = true)
            }
            val match = ONE_REACTION.find(text) ?: return null
            val (emoji, author, hash) = match.destructured
            // Anything written with letters or digits is a two-line message, not an emoji.
            if (emoji.any { it.isLetterOrDigit() || it.isWhitespace() }) return null
            return Reaction(emoji, hash, dartHash = false, author = author.ifEmpty { null })
        }

        /** The text without the mention and quote that make it a reply. */
        fun stripMention(text: String): String = text.replaceFirst(LEADING_MENTION, "")

        /** [body] as a reply to [author], in the form every MeshCore app shows as a mention. */
        fun replyText(author: String, body: String): String = "@[$author] $body"

        /**
         * The wire text of an [emoji] on [target]. Emoji of meshcore-open's table go in its short form, which MeshCore
         * One reads too; any other goes in MeshCore One's form. [direct] leaves out the author, as both apps do.
         */
        fun reactionText(emoji: String, target: Target, direct: Boolean): String {
            val index = OPEN_EMOJIS.indexOf(emoji)
            if (index >= 0) {
                val hash =
                    MeshCoreReactionHashes.open(target.timestamp, target.author.takeUnless { direct }, target.text)
                return "r:$hash:${index.toString(HEX).padStart(2, '0')}"
            }
            val author = if (direct) "" else "@[${target.author}]"
            return "$emoji$author\n${MeshCoreReactionHashes.one(target.text, target.timestamp)}"
        }

        /** The index of the newest of [targets] (given newest first) that [reaction] points at, or null. */
        fun findTarget(reaction: Reaction, targets: List<Target>, direct: Boolean): Int? = targets
            .indexOfFirst { target ->
                val named = reaction.author == null || reaction.author == target.author
                named && MeshCoreReactionHashes.matches(reaction, target, direct)
            }
            .takeIf { it >= 0 }

        /** The index of the newest of [targets] (given newest first) that [reply] answers, or null. */
        fun findTarget(reply: Reply, targets: List<Target>): Int? = targets
            .indexOfFirst { target ->
                target.author == reply.author &&
                    (reply.preview == null || stripMention(target.text).startsWith(reply.preview))
            }
            .takeIf { it >= 0 }

        /** meshcore-open's emoji picker in order; the position is the number on the wire. */
        private val OPEN_EMOJIS: List<String> =
            listOf(
                "👍",
                "❤️",
                "😂",
                "🎉",
                "👏",
                "🔥",
                "😀",
                "😃",
                "😄",
                "😁",
                "😅",
                "😂",
                "🤣",
                "😊",
                "😇",
                "🙂",
                "🙃",
                "😉",
                "😌",
                "😍",
                "🥰",
                "😘",
                "😗",
                "😙",
                "😚",
                "😋",
                "😛",
                "😝",
                "😜",
                "🤪",
                "🤨",
                "🧐",
                "🤓",
                "😎",
                "🥸",
                "🤩",
                "🥳",
                "😏",
                "😒",
                "😞",
                "😔",
                "😟",
                "😕",
                "🙁",
                "😣",
                "😖",
                "😫",
                "😩",
                "🥺",
                "😢",
                "😭",
                "😤",
                "😠",
                "😡",
                "🤬",
                "🤯",
                "😳",
                "🥵",
                "🥶",
                "😱",
                "😨",
                "😰",
                "😥",
                "😓",
                "🤗",
                "🤔",
                "🤭",
                "🤫",
                "🤥",
                "😶",
                "👍",
                "👎",
                "👊",
                "✊",
                "🤛",
                "🤜",
                "🤞",
                "✌️",
                "🤟",
                "🤘",
                "👌",
                "🤌",
                "🤏",
                "👈",
                "👉",
                "👆",
                "👇",
                "☝️",
                "👋",
                "🤚",
                "🖐️",
                "✋",
                "🖖",
                "👏",
                "🙌",
                "👐",
                "🤲",
                "🤝",
                "🙏",
                "✍️",
                "💅",
                "🤳",
                "💪",
                "❤️",
                "🧡",
                "💛",
                "💚",
                "💙",
                "💜",
                "🖤",
                "🤍",
                "🤎",
                "💔",
                "❤️‍🔥",
                "❤️‍🩹",
                "💕",
                "💞",
                "💓",
                "💗",
                "💖",
                "💘",
                "💝",
                "💟",
                "💌",
                "💢",
                "💥",
                "💫",
                "💦",
                "💨",
                "🕳️",
                "💬",
                "👁️‍🗨️",
                "🗨️",
                "🗯️",
                "💭",
                "🎉",
                "🎊",
                "🎈",
                "🎁",
                "🎀",
                "🪅",
                "🪆",
                "🏆",
                "🥇",
                "🥈",
                "🥉",
                "⚽",
                "⚾",
                "🥎",
                "🏀",
                "🏐",
                "🏈",
                "🏉",
                "🎾",
                "🥏",
                "🎳",
                "🏏",
                "🏑",
                "🏒",
                "🥍",
                "🏓",
                "🏸",
                "🥊",
                "🥋",
                "🥅",
                "⛳",
                "🔥",
                "⭐",
                "🌟",
                "✨",
                "⚡",
                "💡",
                "🔦",
                "🏮",
                "🪔",
                "📱",
                "💻",
                "⌚",
                "📷",
                "📺",
                "📻",
                "🎵",
                "🎶",
                "🚀",
            )
    }
}

/** How meshcore-open and MeshCore One name the message a reaction is on. */
private object MeshCoreReactionHashes {
    private const val CROCKFORD = "0123456789abcdefghjkmnpqrstvwxyz"
    private const val CROCKFORD_BYTES = 5
    private const val CROCKFORD_BITS = 5
    private const val OPEN_PREFIX_CHARS = 5
    private const val HEX = 16
    private const val SHORT_MASK = 0xFFFF
    private const val SHORT_HEX_CHARS = 4

    // Our own message is stored with the phone's clock, a few seconds off the timestamp that went on air.
    private const val OWN_CLOCK_SLACK = 5L

    fun matches(reaction: MeshCoreTapback.Reaction, target: MeshCoreTapback.Target, direct: Boolean): Boolean {
        val slack = if (target.fromLocal) OWN_CLOCK_SLACK else 0L
        // Apps differ on whether the reply mention is part of the hashed text.
        val texts = listOf(target.text, MeshCoreTapback.stripMention(target.text)).distinct()
        val author = target.author.takeUnless { direct }
        return (target.timestamp - slack..target.timestamp + slack).any { time ->
            texts.any { text ->
                val hash = if (reaction.dartHash) open(time, author, text) else one(text, time)
                hash == reaction.hash
            }
        }
    }

    /** meshcore-open's hash: 16 bits of Dart's String.hashCode over timestamp, author and 5 characters. */
    fun open(timestamp: Long, author: String?, text: String): String {
        val input = timestamp.toString() + author.orEmpty() + text.take(OPEN_PREFIX_CHARS)
        return (dartHash(input) and SHORT_MASK).toString(HEX).padStart(SHORT_HEX_CHARS, '0')
    }

    @Suppress("MagicNumber")
    private fun dartHash(input: String): Int {
        var hash = 0
        for (unit in input) {
            hash += unit.code
            hash += hash shl 10
            hash = hash xor (hash ushr 6)
        }
        hash += hash shl 3
        hash = hash xor (hash ushr 11)
        hash += hash shl 15
        hash = hash and 0x3FFFFFFF
        return if (hash == 0) 1 else hash
    }

    /** MeshCore One's hash: 40 bits of SHA-256 over text and little-endian timestamp, in Crockford Base32. */
    @Suppress("MagicNumber")
    fun one(text: String, timestamp: Long): String {
        val time = ByteArray(Int.SIZE_BYTES) { (timestamp shr (it * Byte.SIZE_BITS)).toByte() }
        val digest = (text.encodeUtf8().toByteArray() + time).toByteString().sha256()
        var bits = 0L
        repeat(CROCKFORD_BYTES) { bits = (bits shl Byte.SIZE_BITS) or (digest[it].toLong() and 0xFF) }
        val chars = CROCKFORD_BYTES * Byte.SIZE_BITS / CROCKFORD_BITS
        return (chars - 1 downTo 0)
            .map { CROCKFORD[((bits shr (it * CROCKFORD_BITS)) and 0x1F).toInt()] }
            .joinToString("")
    }
}
