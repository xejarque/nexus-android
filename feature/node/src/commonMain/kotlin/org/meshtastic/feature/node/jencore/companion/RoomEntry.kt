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
package org.meshtastic.feature.node.jencore.companion

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.model.CompanionConversation
import org.meshtastic.core.model.CompanionData
import org.meshtastic.core.model.MeshCoreNodeType
import org.meshtastic.core.model.RawTunnelContact
import org.meshtastic.core.repository.RoomLogin
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.companion_room_no_answer
import org.meshtastic.core.resources.companion_room_waiting
import org.meshtastic.core.resources.meshcore_room_signed_in
import org.meshtastic.core.resources.meshcore_room_signed_out
import org.meshtastic.core.resources.meshcore_rooms

/** A room server the user can enter: one already among the contacts, or one only [heard] so far. */
internal data class RoomEntry(
    val publicKeyHex: String,
    val name: String,
    val unread: Int,
    val heard: RawTunnelContact? = null,
) {
    val conversation: String
        get() = CompanionConversation.dm(publicKeyHex)
}

/** Saved rooms first, then those heard on air that are not contacts yet, each group by name. */
internal fun roomEntries(data: CompanionData, heard: List<RawTunnelContact>): List<RoomEntry> {
    val saved =
        data.contacts
            .filter { it.nodeType == MeshCoreNodeType.ROOM }
            .map { RoomEntry(it.publicKeyHex, it.name, data.unread(CompanionConversation.dm(it.publicKeyHex))) }
    val known = data.contacts.map { it.publicKeyHex }.toSet()
    val discovered =
        heard
            .filter { it.nodeType == MeshCoreNodeType.ROOM && it.publicKey.hex() !in known }
            .map { RoomEntry(it.publicKey.hex(), it.name, unread = 0, heard = it) }
    return saved.sortedBy { it.name.lowercase() } + discovered.sortedBy { it.name.lowercase() }
}

/** [this] without the conversations [RoomList] already shows. */
internal fun List<ChatRowData>.withoutRooms(rooms: List<RoomEntry>): List<ChatRowData> {
    val conversations = rooms.map { it.conversation }.toSet()
    return filterNot { it.conversation in conversations }
}

/** The room servers block above the chat lists; draws nothing when none is known. */
@Suppress("ViewModelForwarding")
@Composable
internal fun RoomList(viewModel: CompanionViewModel, onOpen: (String) -> Unit, modifier: Modifier = Modifier) {
    val data by viewModel.data.collectAsStateWithLifecycle()
    val heard by viewModel.heard.collectAsStateWithLifecycle()
    val logins by viewModel.rooms.collectAsStateWithLifecycle()
    val entries = remember(data, heard) { roomEntries(data, heard) }
    if (entries.isEmpty()) return
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(text = stringResource(Res.string.meshcore_rooms), style = MaterialTheme.typography.labelLarge)
        entries.forEach { room ->
            RoomRow(
                room = room,
                login = logins[room.publicKeyHex],
                // A room only heard so far becomes a contact first; the view model then opens its conversation.
                onClick = { room.heard?.let(viewModel::message) ?: onOpen(room.conversation) },
            )
        }
    }
}

@Composable
private fun RoomRow(room: RoomEntry, login: RoomLogin?, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = room.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text(text = loginLabel(login), style = MaterialTheme.typography.bodySmall)
            }
            if (room.unread > 0) Badge { Text("${room.unread}") }
        }
    }
}

@Composable
private fun loginLabel(login: RoomLogin?): String = stringResource(
    when (login) {
        RoomLogin.SIGNED_IN -> Res.string.meshcore_room_signed_in
        RoomLogin.WAITING -> Res.string.companion_room_waiting
        RoomLogin.NO_ANSWER -> Res.string.companion_room_no_answer
        null -> Res.string.meshcore_room_signed_out
    },
)
