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
package org.meshtastic.feature.settings.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.app_update_open
import org.meshtastic.core.resources.cancel
import org.meshtastic.core.resources.mc_update_consent
import org.meshtastic.core.resources.mc_update_downloading
import org.meshtastic.core.resources.mc_update_failed
import org.meshtastic.core.resources.mc_update_failed_title
import org.meshtastic.core.resources.mc_update_incompatible
import org.meshtastic.core.resources.mc_update_install
import org.meshtastic.core.resources.mc_update_no_space
import org.meshtastic.core.resources.mc_update_percent
import org.meshtastic.core.ui.component.MeshtasticDialog

private const val PERCENT = 100

/** Follows a started install: the download, Android's consent, and why it failed if it did. */
@Composable
internal fun AppUpdateInstallDialog(
    state: AppUpdateInstallState,
    onAsk: (AppUpdateInstallState.NeedsConsent) -> Unit,
    onCancel: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val currentOnAsk by rememberUpdatedState(onAsk)
    when (state) {
        AppUpdateInstallState.Idle -> Unit

        is AppUpdateInstallState.Downloading ->
            MeshtasticDialog(
                titleRes = Res.string.mc_update_downloading,
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LinearProgressIndicator(progress = { state.progress }, modifier = Modifier.fillMaxWidth())
                        Text(stringResource(Res.string.mc_update_percent, (state.progress * PERCENT).toInt()))
                    }
                },
                dismissTextRes = Res.string.cancel,
                onDismiss = onCancel,
                dismissable = false,
            )

        is AppUpdateInstallState.NeedsConsent -> {
            // Android ignores the request from the background, so it waits for the app to be on screen.
            LifecycleResumeEffect(state) {
                currentOnAsk(state)
                onPauseOrDispose {}
            }
            MeshtasticDialog(
                titleRes = Res.string.mc_update_install,
                messageRes = Res.string.mc_update_consent,
                confirmTextRes = Res.string.mc_update_install,
                onConfirm = state.ask,
                dismissTextRes = Res.string.cancel,
                onDismiss = onCancel,
                dismissable = false,
            )
        }

        is AppUpdateInstallState.Failed ->
            MeshtasticDialog(
                titleRes = Res.string.mc_update_failed_title,
                messageRes =
                when (state.outcome) {
                    AppUpdateOutcome.INCOMPATIBLE -> Res.string.mc_update_incompatible
                    AppUpdateOutcome.NO_SPACE -> Res.string.mc_update_no_space
                    else -> Res.string.mc_update_failed
                },
                confirmTextRes = Res.string.app_update_open,
                onConfirm = {
                    uriHandler.openUri(state.pageUrl)
                    onCancel()
                },
                dismissTextRes = Res.string.cancel,
                onDismiss = onCancel,
            )
    }
}
