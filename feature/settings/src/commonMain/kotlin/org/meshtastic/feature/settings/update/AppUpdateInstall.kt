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

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import org.meshtastic.core.network.service.AppUpdateFile
import org.meshtastic.core.network.service.AppUpdateService

/** Downloads [file] into an install session and follows it to its end. Cancelling discards the session. */
@Suppress("TooGenericExceptionCaught") // Network, storage and installer failures all end the same way here.
internal suspend fun AppUpdateService.installUpdate(
    file: AppUpdateFile,
    installer: AppUpdateInstaller,
    onState: (AppUpdateInstallState) -> Unit,
): AppUpdateOutcome {
    var session: AppUpdateSession? = null
    var outcome = AppUpdateOutcome.FAILED
    try {
        val opened = installer.open(file.size).also { session = it }
        var written = 0L
        val complete =
            download(file) { bytes, count ->
                opened.write(bytes, count)
                written += count
                onState(AppUpdateInstallState.Downloading(written.toFloat() / file.size))
            }
        if (complete) {
            opened.commit().collect { status ->
                when (status) {
                    is AppUpdateStatus.NeedsConsent -> onState(AppUpdateInstallState.NeedsConsent(status.ask))
                    is AppUpdateStatus.Ended -> outcome = status.outcome
                }
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Logger.w(e) { "App update failed" }
    } finally {
        if (outcome != AppUpdateOutcome.INSTALLED) session?.abandon()
    }
    return outcome
}
