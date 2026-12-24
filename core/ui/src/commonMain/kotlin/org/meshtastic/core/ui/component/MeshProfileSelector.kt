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

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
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
import org.meshtastic.core.resources.protocol_tab_meshcore
import org.meshtastic.core.resources.protocol_tab_meshtastic
import org.meshtastic.core.ui.icon.Check
import org.meshtastic.core.ui.icon.MeshtasticIcons

/** Room the floating bubbles need at the end of a list, so its last row can scroll clear of them. */
val MeshProfileSelectorClearance = 52.dp

/** On the map the bubbles sit above the attribution row, whose credits must stay readable. */
internal val MeshProfileSelectorMapLift = 40.dp

/** Bottom inset for map cards that share the bubbles' corner of the screen. */
val MeshProfileSelectorMapClearance = MeshProfileSelectorMapLift + MeshProfileSelectorClearance

private const val MAX_BADGE_COUNT = 99
private val segmentShape = RoundedCornerShape(percent = 50)

@Composable
internal fun MeshProfileSelector(
    selected: MeshProfile,
    unread: Map<MeshProfile, Int>,
    onSelect: (MeshProfile) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        MeshProfile.entries.forEach { profile ->
            NetworkSegment(profile, selected == profile, unread[profile] ?: 0) { onSelect(profile) }
        }
    }
}

@Composable
private fun NetworkSegment(profile: MeshProfile, active: Boolean, count: Int, onClick: () -> Unit) {
    val mt = profile == MeshProfile.MESHTASTIC
    val name = stringResource(if (mt) Res.string.protocol_tab_meshtastic else Res.string.protocol_tab_meshcore)
    val label = stringResource(if (mt) Res.string.mesh_profile_mt else Res.string.mesh_profile_mc)
    val description = stringResource(Res.string.mesh_profile_unread, name, count)
    val colors = MaterialTheme.colorScheme
    val ink = if (active) colors.onPrimary else colors.onSurface
    val background = if (active) colors.primary else colors.surfaceContainerHigh
    Box(
        Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .selectable(selected = active, role = Role.Tab, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier.shadow(4.dp, segmentShape)
                .background(background, segmentShape)
                .border(1.dp, if (active) colors.primary else colors.outlineVariant, segmentShape)
                .heightIn(min = 32.dp)
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (active) Icon(MeshtasticIcons.Check, null, Modifier.size(14.dp), tint = ink)
            Text(label, color = ink, style = MaterialTheme.typography.labelLarge)
            if (count > 0) {
                Badge(containerColor = ink, contentColor = background) {
                    Text(if (count > MAX_BADGE_COUNT) "$MAX_BADGE_COUNT+" else count.toString())
                }
            }
        }
    }
}
