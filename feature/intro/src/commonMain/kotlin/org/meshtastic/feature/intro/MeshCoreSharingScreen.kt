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
package org.meshtastic.feature.intro

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.intro_observer_body
import org.meshtastic.core.resources.intro_observer_decline
import org.meshtastic.core.resources.intro_observer_publish
import org.meshtastic.core.resources.intro_observer_title
import org.meshtastic.core.resources.observer_warning
import org.meshtastic.core.ui.component.OnboardingBottomBar
import org.meshtastic.core.ui.component.OnboardingPageHeader
import org.meshtastic.core.ui.theme.AppTheme

/** Asks, before any radio is connected, whether what it hears goes to the community broker. */
@Composable
internal fun MeshCoreSharingScreen(onPublish: () -> Unit, onDecline: () -> Unit) {
    Scaffold(
        bottomBar = {
            OnboardingBottomBar(
                primaryText = stringResource(Res.string.intro_observer_publish),
                onPrimary = onPublish,
                secondaryText = stringResource(Res.string.intro_observer_decline),
                onSecondary = onDecline,
            )
        },
    ) { innerPadding ->
        Column(
            modifier =
            Modifier.fillMaxSize().padding(innerPadding).padding(16.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            OnboardingPageHeader(
                headline = stringResource(Res.string.intro_observer_title),
                body = stringResource(Res.string.intro_observer_body),
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(stringResource(Res.string.observer_warning), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@PreviewLightDark
@Composable
private fun MeshCoreSharingScreenPreview() {
    AppTheme { Surface { MeshCoreSharingScreen(onPublish = {}, onDecline = {}) } }
}
