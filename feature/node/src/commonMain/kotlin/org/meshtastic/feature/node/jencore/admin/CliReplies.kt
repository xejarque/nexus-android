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
package org.meshtastic.feature.node.jencore.admin

/** A reply later than this is not coming: MeshCore does not hold CLI traffic back to deliver it afterwards. */
private const val LATE_REPLY_MS = 5 * 60_000L

/**
 * The console replies a repeater still owes. A reply does not say which command it answers, so they are only counted:
 * from a command that asks for a secret on, every reply is masked until there have been as many as commands waiting.
 */
data class CliReplies(
    private val waiting: Int = 0,
    private val toMask: Int = 0,
    private val sentAt: Long = 0,
    private val secretSentAt: Long = 0,
    private val sentTag: Long = 0,
    private val answeredTag: Long = 0,
) {
    /** A command went out with timestamp [tag]; [secret] when its reply is a key or password. */
    fun sent(tag: Long, secret: Boolean, now: Long): CliReplies {
        val stillWaiting = if (now - sentAt > LATE_REPLY_MS) 1 else waiting + 1
        return copy(
            waiting = stillWaiting,
            toMask =
            when {
                secret -> stillWaiting
                masksReply(now) -> toMask + 1
                else -> 0
            },
            sentAt = now,
            secretSentAt = if (secret) now else secretSentAt,
            sentTag = tag,
        )
    }

    /** True when a reply arriving at [now] may be the secret one. */
    fun masksReply(now: Long): Boolean = toMask > 0 && now - secretSentAt <= LATE_REPLY_MS

    /** A CLI reply arrived, which also shows that the route to the repeater works. */
    fun replied(): CliReplies = copy(
        waiting = (waiting - 1).coerceAtLeast(0),
        toMask = (toMask - 1).coerceAtLeast(0),
        answeredTag = sentTag,
    )

    /** True when some reply has arrived since the command [tag] was sent. */
    fun heardSince(tag: Long): Boolean = tag <= answeredTag
}
