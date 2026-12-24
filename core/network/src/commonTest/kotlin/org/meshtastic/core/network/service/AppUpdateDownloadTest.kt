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
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpTimeout
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import okio.Buffer
import okio.ByteString.Companion.toByteString
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppUpdateDownloadTest {
    private val base = "$APP_RELEASES_PAGE/download/nexus-v2.8.526"
    private val apk = ByteArray(200_000) { (it % 251).toByte() }

    private fun file(name: String, size: Long = 10) = AppUpdateFile(name, "$base/$name", size, null)

    private val release =
        AppRelease(
            "2.8.526",
            APP_RELEASES_PAGE,
            listOf(
                file("meshtacore-release-2.8.526-arm64-v8a.apk"),
                file("meshtacore-release-2.8.526-armeabi-v7a.apk"),
                file("meshtacore-release-2.8.526.apk"),
            ),
        )

    @Test
    fun onlyApksFromThisAppsReleasesAreOffered() {
        val body =
            """{"tag_name":"nexus-v2.8.526","assets":[
            {"name":"a.apk","browser_download_url":"$base/a.apk","size":10,"digest":"sha256:ABC"},
            {"name":"b.apk","browser_download_url":"https://example.org/b.apk","size":10},
            {"name":"SHA256SUMS","browser_download_url":"$base/SHA256SUMS","size":10}]}"""
        assertEquals(listOf(AppUpdateFile("a.apk", "$base/a.apk", 10, "ABC")), parseAppRelease(body)?.files)
    }

    @Test
    fun theDevicesPreferredAbiWinsAndTheUniversalApkIsTheFallback() {
        val installed = "2.8.525 (29323340) fdroid"
        val names = { abis: List<String> -> release.apkFor(abis, installed)?.name }
        assertEquals("meshtacore-release-2.8.526-arm64-v8a.apk", names(listOf("arm64-v8a", "armeabi-v7a")))
        assertEquals("meshtacore-release-2.8.526.apk", names(listOf("x86_64")))
    }

    @Test
    fun aGoogleBuildNeverTakesAnFdroidApk() {
        val installed = "2.8.525 (29323340) google"
        assertNull(release.apkFor(listOf("arm64-v8a"), installed))
        val google = file("meshtacore-google-release-2.8.526.apk")
        assertEquals(google, release.copy(files = release.files + google).apkFor(listOf("arm64-v8a"), installed))
    }

    @Test
    fun aDownloadIsAcceptedOnlyWithTheListedSizeAndHash() = runTest {
        val hash = apk.toByteString().sha256().hex()
        val good = AppUpdateFile("a.apk", "$base/a.apk", apk.size.toLong(), hash)
        val sink = Buffer()
        assertTrue(service().download(good) { bytes, count -> sink.write(bytes, 0, count) })
        assertContentEquals(apk, sink.readByteArray())
        assertFalse(service().download(good.copy(sha256 = "00")) { _, _ -> })
        assertFalse(service().download(good.copy(size = apk.size - 1L)) { _, _ -> })
        assertFalse(service().download(good.copy(size = apk.size + 1L)) { _, _ -> })
        assertFalse(service(HttpStatusCode.NotFound).download(good) { _, _ -> })
    }

    private fun service(status: HttpStatusCode = HttpStatusCode.OK) =
        AppUpdateService(HttpClient(MockEngine { respond(apk, status) }) { install(HttpTimeout) })
}
