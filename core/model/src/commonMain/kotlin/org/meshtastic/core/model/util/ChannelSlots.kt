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

import org.meshtastic.proto.ChannelSettings
import org.meshtastic.proto.Config

/*
 * A radio's channels are numbered slots, and a free one is a blank placeholder. These keep every channel on its number:
 * nothing here closes a gap, so no conversation or share moves to another slot behind the user's back.
 */

private fun freeSlot(): ChannelSettings = ChannelSettings.Builder().build()

/** The list without the free slots at its end, which the radio does not need to be told about. */
fun List<ChannelSettings>.trimFreeSlots(): List<ChannelSettings> {
    val last = indexOfLast { !it.isChannelPlaceholder() }
    return take(maxOf(last + 1, minOf(1, size)))
}

/** [channel] in the first free secondary slot; null when all [capacity] slots are taken. */
fun List<ChannelSettings>.withInFreeSlot(channel: ChannelSettings, capacity: Int): List<ChannelSettings>? {
    val gap = (1 until size).firstOrNull { this[it].isChannelPlaceholder() }
    return when {
        gap != null -> toMutableList().also { it[gap] = channel }
        size < capacity -> this + channel
        else -> null
    }
}

/** Frees slot [index]; the primary cannot be freed. */
fun List<ChannelSettings>.freeingSlot(index: Int): List<ChannelSettings> =
    if (index !in 1..lastIndex) this else toMutableList().also { it[index] = freeSlot() }.trimFreeSlots()

/**
 * Turns [wanted], a set of channels to end up with, into a slot list: what is already on the radio stays on its number,
 * what is no longer wanted leaves its slot free, and new channels fill the free slots.
 */
fun List<ChannelSettings>.keepingSlots(
    wanted: List<ChannelSettings>,
    loraConfig: Config.LoRaConfig?,
    capacity: Int,
): List<ChannelSettings> {
    if (isEmpty()) return wanted.take(capacity)
    val lora = loraConfig ?: Config.LoRaConfig.Builder().build()
    val wantedIds = wanted.filterNot { it.isChannelPlaceholder() }.map { it.channelIdentity(lora) }.toSet()
    val kept = mapIndexed { index, slot ->
        if (index == 0 || (!slot.isChannelPlaceholder() && slot.channelIdentity(lora) in wantedIds)) {
            slot
        } else {
            freeSlot()
        }
    }
    val present = kept.filterNot { it.isChannelPlaceholder() }.map { it.channelIdentity(lora) }.toMutableSet()
    return wanted
        .filter { !it.isChannelPlaceholder() && present.add(it.channelIdentity(lora)) }
        .fold(kept) { slots, channel -> slots.withInFreeSlot(channel, capacity) ?: slots }
        .trimFreeSlots()
}
