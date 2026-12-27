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
package org.meshtastic.core.model

import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okio.ByteString.Companion.decodeBase64
import okio.ByteString.Companion.decodeHex
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MeshCoreObserverTest {
    private val messages = ObserverMessages("MAD", "phone", "ab12", TimeZone.UTC)

    private fun packet(hex: String, kind: RawTunnelKind = RawTunnelKind.MESHCORE) = RawTunnelPacket(
        uuid = "1",
        logUuid = null,
        receivedDate = 0,
        kind = kind,
        sequence = 1,
        frame = hex.decodeHex(),
        meshCore = null,
        rssi = -90,
        snr = 4.5f,
        frequencyError = null,
        codingRate = null,
        fromNum = 0,
        channel = 0,
    )

    private fun String.fields() = Json.parseToJsonElement(this).jsonObject.mapValues { it.value.jsonPrimitive.content }

    @Test
    fun topicsCarryTheRegionAndTheUpperCaseKey() {
        assertEquals("meshcore/MAD/AB12/packets", messages.packetsTopic)
        assertEquals("meshcore/MAD/AB12/status", messages.statusTopic)
    }

    @Test
    fun aFloodFrameIsDescribedLikeMeshcoretomqttDoes() {
        // GRP_TXT, flood, one repeater A1, payload 01 02.
        val fields = requireNotNull(messages.packet(packet("1501a10102"))).fields()

        assertEquals("5", fields["packet_type"])
        assertEquals("F", fields["route"])
        assertEquals("5", fields["len"])
        assertEquals("2", fields["payload_len"])
        assertEquals("1501A10102", fields["raw"])
        assertEquals("-90", fields["RSSI"])
        assertEquals("4.5", fields["SNR"])
        assertEquals("1/1/1970", fields["date"])
        assertEquals(16, fields.getValue("hash").length)
        assertNull(fields["path"])
    }

    @Test
    fun theSameFrameByAnotherWayHasTheSameHash() {
        val first = requireNotNull(messages.packet(packet("1501a10102"))).fields()
        val second = requireNotNull(messages.packet(packet("1502a1b20102"))).fields()

        assertEquals(first["hash"], second["hash"])
    }

    @Test
    fun onlyMeshCoreFramesArePublished() {
        assertNull(messages.packet(packet("1501a10102", RawTunnelKind.RNODE)))
    }

    @Test
    fun theTokenIsSignedByTheKeyItNames() {
        val identity = MeshCoreIdentity.generate()

        val (header, claims, signature) = meshCoreAuthToken(identity, "broker.example", 100).split(".")

        val json = requireNotNull(claims.decodeBase64()).utf8().fields()
        assertEquals(identity.publicKey.hex().uppercase(), json["publicKey"])
        assertEquals("broker.example", json["aud"])
        assertEquals("100", json["iat"])
        assertTrue(
            verifyMeshCoreSignature(identity.publicKey, "$header.$claims".encodeToByteArray(), signature.decodeHex()),
        )
    }

    @Test
    fun settingsNeedAHostAPortAndARealRegionCode() {
        val valid = ObserverSettings(host = "broker.example", iata = "MAD")

        assertTrue(valid.isValid)
        assertFalse(valid.copy(iata = "ma").isValid)
        assertFalse(valid.copy(host = "").isValid)
        assertFalse(valid.copy(port = 0).isValid)
    }

    @Test
    fun thePasswordIsNotPrinted() {
        assertFalse("hunter2" in ObserverSettings(password = "hunter2").toString())
    }

    @Test
    fun anEmptyRegionMeansAutomatic() {
        assertTrue(ObserverSettings(host = "broker.example").isValid)
    }

    @Test
    fun theNearestAirportNamesTheRegion() {
        assertEquals("BCN", nearestIata(41.39, 2.17))
        assertEquals("REU", nearestIata(41.12, 1.25))
        assertEquals("GRO", nearestIata(41.98, 2.82))
        assertEquals("ILD", nearestIata(41.62, 0.63))
        assertNull(nearestIata(0.0, 0.0))
        assertNull(nearestIata(52.52, 13.40))
    }

    @Test
    fun theBundledPasswordOnlyGoesToTheCatalunyaBrokerOverTls() {
        val preset = ObserverSettings().forCatMesh()

        assertTrue(preset.usesBundledPassword)
        assertFalse(preset.copy(tls = false).usesBundledPassword)
        assertFalse(preset.copy(host = "broker.example").usesBundledPassword)
        assertFalse(preset.copy(password = "own").usesBundledPassword)
    }

    @Test
    fun theLetsMeshPresetUsesSecureWebSocketAndTokens() {
        val settings = ObserverSettings().forLetsMesh(ObserverSettings.LETSMESH_EU)

        assertEquals("wss://mqtt-eu-v1.letsmesh.net:443/mqtt", settings.address)
        assertEquals(ObserverAuth.TOKEN, settings.auth)
    }
}
