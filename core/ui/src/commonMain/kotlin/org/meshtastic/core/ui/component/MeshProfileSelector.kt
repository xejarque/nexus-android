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
package org.meshtastic.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Badge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.model.MeshProfile
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.mesh_profile_mc
import org.meshtastic.core.resources.mesh_profile_mt
import org.meshtastic.core.resources.mesh_profile_unread

private const val MAX_BADGE_COUNT = 99

@Composable
internal fun MeshProfileSelector(
    selected: MeshProfile,
    unread: Map<MeshProfile, Int>,
    onSelect: (MeshProfile) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.padding(horizontal = 4.dp)) {
        MeshProfile.entries.forEach { profile ->
            val abbreviation =
                stringResource(
                    if (profile == MeshProfile.MESHTASTIC) Res.string.mesh_profile_mt else Res.string.mesh_profile_mc,
                )
            val count = unread[profile] ?: 0
            val description = stringResource(Res.string.mesh_profile_unread, abbreviation, count)
            Row(
                modifier =
                Modifier.heightIn(min = 48.dp)
                    .selectable(selected = profile == selected, role = Role.Tab, onClick = { onSelect(profile) })
                    .semantics { contentDescription = description }
                    .padding(horizontal = 5.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    abbreviation,
                    style = MaterialTheme.typography.labelMedium,
                    color =
                    if (profile == selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                if (count > 0) Badge { Text(if (count > MAX_BADGE_COUNT) "$MAX_BADGE_COUNT+" else count.toString()) }
            }
        }
    }
}
