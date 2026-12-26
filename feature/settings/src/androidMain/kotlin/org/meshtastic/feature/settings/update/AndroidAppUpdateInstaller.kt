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

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInstaller
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import org.meshtastic.core.common.util.ioDispatcher

/** Null on debug builds: they have their own application id and key, so a release APK can never replace them. */
@Composable
fun rememberAppUpdateInstaller(): AppUpdateInstaller? {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        val debuggable = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        if (debuggable) null else AndroidAppUpdateInstaller(context)
    }
}

/** Installs through [PackageInstaller], which checks the signature and leaves the running app alone until consent. */
private class AndroidAppUpdateInstaller(private val context: Context) : AppUpdateInstaller {
    override val abis: List<String> = Build.SUPPORTED_ABIS.toList()

    override suspend fun open(size: Long): AppUpdateSession = withContext(ioDispatcher) {
        val installer = context.packageManager.packageInstaller
        val params =
            PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(context.packageName)
                setSize(size)
            }
        val id = installer.createSession(params)
        AndroidAppUpdateSession(context, id, installer.openSession(id), size)
    }
}

private class AndroidAppUpdateSession(
    private val context: Context,
    private val id: Int,
    private val session: PackageInstaller.Session,
    size: Long,
) : AppUpdateSession {
    private val output = session.openWrite("update.apk", 0, size)

    override suspend fun write(bytes: ByteArray, count: Int) =
        withContext(ioDispatcher) { output.write(bytes, 0, count) }

    override fun commit(): Flow<AppUpdateStatus> = callbackFlow {
        val action = "${context.packageName}.APP_UPDATE_STATUS.$id"
        val receiver =
            object : BroadcastReceiver() {
                override fun onReceive(receiverContext: Context, intent: Intent) {
                    val status = statusOf(intent)
                    trySend(status)
                    if (status is AppUpdateStatus.Ended) close()
                }
            }
        // Both can throw, on a full disk for one, so they come before there is a receiver to leave behind.
        session.fsync(output)
        output.close()
        ContextCompat.registerReceiver(context, receiver, IntentFilter(action), ContextCompat.RECEIVER_NOT_EXPORTED)
        try {
            // The system adds the result to this intent, so it has to be mutable; the package keeps it in this app.
            val mutable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
            val result =
                PendingIntent.getBroadcast(
                    context,
                    id,
                    Intent(action).setPackage(context.packageName),
                    PendingIntent.FLAG_UPDATE_CURRENT or mutable,
                )
            session.commit(result.intentSender)
            awaitClose()
        } finally {
            context.unregisterReceiver(receiver)
        }
    }
        .flowOn(ioDispatcher)

    private fun statusOf(intent: Intent): AppUpdateStatus {
        val code = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val consent = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)
        return if (code == PackageInstaller.STATUS_PENDING_USER_ACTION && consent != null) {
            AppUpdateStatus.NeedsConsent { context.startActivity(consent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        } else {
            AppUpdateStatus.Ended(outcomeOf(code))
        }
    }

    override fun abandon() {
        // Both throw once the system has finished or dropped the session, which is what is wanted.
        runCatching { output.close() }
        runCatching { context.packageManager.packageInstaller.abandonSession(id) }
    }
}

private fun outcomeOf(status: Int): AppUpdateOutcome = when (status) {
    PackageInstaller.STATUS_SUCCESS -> AppUpdateOutcome.INSTALLED

    PackageInstaller.STATUS_FAILURE_ABORTED -> AppUpdateOutcome.CANCELLED

    PackageInstaller.STATUS_FAILURE_CONFLICT,
    PackageInstaller.STATUS_FAILURE_INCOMPATIBLE,
    PackageInstaller.STATUS_FAILURE_INVALID,
    -> AppUpdateOutcome.INCOMPATIBLE

    PackageInstaller.STATUS_FAILURE_STORAGE -> AppUpdateOutcome.NO_SPACE

    else -> AppUpdateOutcome.FAILED
}
