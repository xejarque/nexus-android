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

import kotlinx.coroutines.flow.Flow

/** Hands a downloaded APK to the system. Only Android has one. */
interface AppUpdateInstaller {
    /** The device's ABIs, preferred first. */
    val abis: List<String>

    suspend fun open(size: Long): AppUpdateSession
}

/** One install in progress. Nothing reaches the installed app before the user confirms it in the system's dialog. */
interface AppUpdateSession {
    suspend fun write(bytes: ByteArray, count: Int)

    /** Hands over what was written. The flow ends after [AppUpdateStatus.Ended]; success replaces the running app. */
    fun commit(): Flow<AppUpdateStatus>

    fun abandon()
}

sealed interface AppUpdateStatus {
    /** The system wants the user's consent; [ask] opens its dialog and needs the app in the foreground. */
    data class NeedsConsent(val ask: () -> Unit) : AppUpdateStatus

    data class Ended(val outcome: AppUpdateOutcome) : AppUpdateStatus
}

enum class AppUpdateOutcome {
    INSTALLED,
    CANCELLED,

    /** Signed with another key, or not newer than the installed build. */
    INCOMPATIBLE,
    NO_SPACE,
    FAILED,
}

/** What the update dialog shows. */
sealed interface AppUpdateInstallState {
    data object Idle : AppUpdateInstallState

    data class Downloading(val progress: Float) : AppUpdateInstallState

    data class NeedsConsent(val ask: () -> Unit) : AppUpdateInstallState

    data class Failed(val outcome: AppUpdateOutcome, val pageUrl: String) : AppUpdateInstallState
}
