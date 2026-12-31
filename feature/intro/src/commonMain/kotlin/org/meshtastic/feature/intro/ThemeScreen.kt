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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.choose_theme
import org.meshtastic.core.resources.mc_intro_theme_body
import org.meshtastic.core.resources.next
import org.meshtastic.core.ui.component.MeshThemeChoices
import org.meshtastic.core.ui.component.OnboardingBottomBar
import org.meshtastic.core.ui.component.OnboardingPageHeader

/**
 * The first-launch theme page. A choice applies at once, so the page itself previews it.
 *
 * @param onChoose Callback with the theme mode the user tapped.
 * @param onContinue Callback invoked when the user keeps the theme on screen.
 */
@Composable
internal fun ThemeScreen(onChoose: (Int) -> Unit, onContinue: () -> Unit) {
    Scaffold(
        bottomBar = { OnboardingBottomBar(primaryText = stringResource(Res.string.next), onPrimary = onContinue) },
    ) { innerPadding ->
        Column(
            modifier =
            Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OnboardingPageHeader(
                headline = stringResource(Res.string.choose_theme),
                body = stringResource(Res.string.mc_intro_theme_body),
            )
            MeshThemeChoices(onChoose)
        }
    }
}
