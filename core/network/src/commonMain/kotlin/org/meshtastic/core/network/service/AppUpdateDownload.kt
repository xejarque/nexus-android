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
package org.meshtastic.core.network.service

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeoutConfig
import io.ktor.client.plugins.timeout
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okio.HashingSink
import okio.blackholeSink
import okio.buffer
import okio.use

private const val DOWNLOADS = "$APP_RELEASES_PAGE/download/"
private const val SHA256_PREFIX = "sha256:"
private const val BUFFER_SIZE = 64 * 1024
private val KNOWN_ABIS = listOf("arm64-v8a", "armeabi-v7a", "x86_64", "x86")

/** An APK attached to a release. [sha256] is the hash GitHub computed on upload; null on releases without one. */
data class AppUpdateFile(val name: String, val url: String, val size: Long, val sha256: String?)

@Serializable
internal data class GitHubAsset(
    val name: String = "",
    @SerialName("browser_download_url") val url: String = "",
    val size: Long = 0,
    val digest: String? = null,
) {
    /** Null for anything but an APK stored in this app's own releases. */
    fun toUpdateFile(): AppUpdateFile? {
        val usable = name.endsWith(".apk") && url.startsWith(DOWNLOADS) && size > 0
        return if (usable) {
            AppUpdateFile(name, url, size, digest?.substringAfter(SHA256_PREFIX, "")?.ifEmpty { null })
        } else {
            null
        }
    }
}

/**
 * The APK that replaces the installed build: the one for the device's preferred ABI, else the universal one. Release
 * files carry no flavor unless they are Google builds, so a Google install only accepts a file that says so: both
 * flavors share an application id, and the F-Droid APK would silently replace it.
 */
fun AppRelease.apkFor(abis: List<String>, installedVersionName: String): AppUpdateFile? {
    val google = installedVersionName.endsWith("google")
    val candidates = files.filter { ("google" in it.name) == google }
    return abis.firstNotNullOfOrNull { abi -> candidates.find { it.name.endsWith("-$abi.apk") } }
        ?: candidates.find { file -> KNOWN_ABIS.none { it in file.name } }
}

/**
 * Streams [file] into [write]. False when the server refused it, or the bytes are not the ones the release lists; the
 * caller must then discard what was written. Transport failures throw.
 */
internal suspend fun HttpClient.downloadUpdate(file: AppUpdateFile, write: suspend (ByteArray, Int) -> Unit): Boolean =
    // An APK outlasts the client's limit for a whole request; the socket timeout still catches a stalled transfer.
    prepareGet(file.url) { timeout { requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS } }
        .execute { response ->
            if (!response.status.isSuccess()) return@execute false
            val channel = response.bodyAsChannel()
            val buffer = ByteArray(BUFFER_SIZE)
            val hashing = HashingSink.sha256(blackholeSink())
            var total = 0L
            hashing.buffer().use { sink ->
                var read = channel.readAvailable(buffer)
                while (read >= 0 && total + read <= file.size) {
                    sink.write(buffer, 0, read)
                    write(buffer, read)
                    total += read
                    read = channel.readAvailable(buffer)
                }
                if (read >= 0) return@execute false
            }
            total == file.size && (file.sha256 == null || hashing.hash.hex().equals(file.sha256, ignoreCase = true))
        }
