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
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okio.ByteString
import okio.ByteString.Companion.encodeUtf8
import okio.ByteString.Companion.toByteString
import kotlin.time.Instant

/** How the observer signs in to its broker. */
@Serializable
enum class ObserverAuth {
    PASSWORD,

    /** A token signed with the app's MeshCore key, as the LetsMesh brokers ask. */
    TOKEN,
}

/** Publishing what the radio hears to a MeshCore MQTT broker, in the meshcoretomqtt format. Off until turned on. */
@Serializable
data class ObserverSettings(
    val enabled: Boolean = false,
    val host: String = "",
    val port: Int = DEFAULT_TLS_PORT,
    val tls: Boolean = true,
    val webSocket: Boolean = false,
    /** Three-letter airport code that groups observers by region; empty takes the nearest one, see [nearestIata]. */
    val iata: String = "",
    val auth: ObserverAuth = ObserverAuth.PASSWORD,
    val username: String = "",
    val password: String = "",
) {
    val isValid: Boolean
        get() = host.isNotBlank() && "://" !in host && port in 1..MAX_PORT && (iata.isEmpty() || IATA.matches(iata))

    /**
     * Signs in to the Catalunya broker with the password bundled in the build. Only over TLS to that very host, so the
     * password is never sent anywhere else.
     */
    val usesBundledPassword: Boolean
        get() =
            auth == ObserverAuth.PASSWORD &&
                password.isEmpty() &&
                tls &&
                host == CATMESH_HOST &&
                username == CATMESH_USERNAME

    val address: String
        get() =
            when {
                webSocket -> "${if (tls) "wss" else "ws"}://${host.trim()}:$port$WEB_SOCKET_PATH"
                else -> "${if (tls) "ssl" else "tcp"}://${host.trim()}:$port"
            }

    /** The password stays out of logs and crash reports. */
    override fun toString(): String = "ObserverSettings(enabled=$enabled, tls=$tls, webSocket=$webSocket, auth=$auth)"

    /** These settings pointed at the LetsMesh broker on [host]. */
    fun forLetsMesh(host: String): ObserverSettings =
        copy(host = host, port = WEB_SOCKET_TLS_PORT, tls = true, webSocket = true, auth = ObserverAuth.TOKEN)

    /** These settings pointed at the main broker of MeshCore Catalunya. */
    fun forCatMesh(): ObserverSettings = copy(
        host = CATMESH_HOST,
        port = DEFAULT_TLS_PORT,
        tls = true,
        webSocket = false,
        auth = ObserverAuth.PASSWORD,
        username = CATMESH_USERNAME,
        password = "",
    )

    /** These settings pointed at the Catalunya broker that takes a signed token, so it needs no password. */
    fun forCatMeshToken(): ObserverSettings = forLetsMesh(CATMESH_TOKEN_HOST)

    companion object {
        const val DEFAULT_TLS_PORT = 8883
        const val LETSMESH_EU = "mqtt-eu-v1.letsmesh.net"
        const val LETSMESH_US = "mqtt-us-v1.letsmesh.net"
        const val CATMESH_HOST = "broker.livemap-meshcorecat.com"
        const val CATMESH_TOKEN_HOST = "meshbroker.livemap-meshcorecat.com"
        const val CATMESH_USERNAME = "cat-pub"
        private const val WEB_SOCKET_TLS_PORT = 443

        /**
         * What a fresh install starts with. The class defaults stay blank and off: stored settings leave out fields
         * equal to them, so changing a default would rewrite what a user saved.
         */
        fun initial(hasBundledPassword: Boolean): ObserverSettings = ObserverSettings(enabled = true).let {
            if (hasBundledPassword) it.forCatMesh() else it.forCatMeshToken()
        }

        private const val MAX_PORT = 65_535
        private const val WEB_SOCKET_PATH = "/mqtt"
        private val IATA = Regex("^[A-Z]{3}$")
    }
}

/** Where the observer stands, for the settings screen. */
enum class ObserverState {
    OFF,
    WAITING,
    CONNECTED,
    FAILED,
}

/** The broker messages of one observer, as meshcoretomqtt writes them. */
class ObserverMessages(
    val iata: String,
    private val originName: String,
    publicKeyHex: String,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault(),
) {
    private val originId = publicKeyHex.uppercase()

    val statusTopic: String = "meshcore/$iata/$originId/status"
    val packetsTopic: String = "meshcore/$iata/$originId/packets"

    fun status(online: Boolean, nowMillis: Long): String = buildJsonObject {
        put("status", if (online) "online" else "offline")
        putOrigin(nowMillis)
        put("client_version", CLIENT_VERSION)
    }
        .toString()

    /** Null when [packet] is not a MeshCore frame the app can read. */
    @Suppress("ReturnCount")
    fun packet(packet: RawTunnelPacket): String? {
        if (packet.kind != RawTunnelKind.MESHCORE) return null
        val info = packet.meshCore ?: MeshCoreFrameParser.parse(packet.frame) ?: return null
        val local = Instant.fromEpochMilliseconds(packet.receivedDate).toLocalDateTime(timeZone)
        val direct = info.routeType == ROUTE_DIRECT || info.routeType == ROUTE_TRANSPORT_DIRECT
        return buildJsonObject {
            putOrigin(packet.receivedDate)
            put("type", "PACKET")
            put("direction", "rx")
            put("time", "${local.hour.padded()}:${local.minute.padded()}:${local.second.padded()}")
            put("date", "${local.day}/${local.month.number}/${local.year}")
            put("len", packet.frame.size.toString())
            put("packet_type", info.payloadType.toString())
            put("route", if (direct) "D" else "F")
            put("payload_len", info.payload.size.toString())
            put("raw", packet.frame.hex().uppercase())
            packet.snr?.let { put("SNR", it.toString()) }
            packet.rssi?.let { put("RSSI", it.toString()) }
            put("hash", meshCorePacketHash(info).hex().uppercase())
            if (direct && info.pathHashes.isNotEmpty()) {
                put("path", info.pathHashes.joinToString(" -> ") { it.hex().uppercase() })
            }
        }
            .toString()
    }

    private fun JsonObjectBuilder.putOrigin(millis: Long) {
        put("origin", originName)
        put("origin_id", originId)
        put("timestamp", Instant.fromEpochMilliseconds(millis).toString())
    }

    private fun Int.padded() = toString().padStart(2, '0')

    private companion object {
        const val CLIENT_VERSION = "meshtastic-app"
        const val ROUTE_DIRECT = 2
        const val ROUTE_TRANSPORT_DIRECT = 3
    }
}

private const val PAYLOAD_TRACE = 0x09
private const val PACKET_HASH_BYTES = 8
private const val PATH_SIZE_SHIFT = 6

/** MeshCore's packet hash, the same for every copy of a packet whatever way it came. */
fun meshCorePacketHash(info: MeshCoreFrameInfo): ByteString {
    var input = byteArrayOf(info.payloadType.toByte())
    // TRACE adds its 16-bit path length, since it may pass the same node again on the way back.
    if (info.payloadType == PAYLOAD_TRACE) {
        val pathLength = ((info.pathHashSize - 1) shl PATH_SIZE_SHIFT) or info.pathHashes.size
        input += byteArrayOf(pathLength.toByte(), 0)
    }
    return (input + info.payload.toByteArray()).toByteString().sha256().substring(0, PACKET_HASH_BYTES)
}

private const val TOKEN_LIFETIME_SECONDS = 24 * 60 * 60L

/** The user name that goes with [meshCoreAuthToken]. */
fun meshCoreTokenUsername(publicKeyHex: String): String = "v1_${publicKeyHex.uppercase()}"

/**
 * The broker password of the LetsMesh scheme: a JWT whose Ed25519 signature is written in hex, as meshcore-decoder
 * builds it. The private key only signs; it never leaves the phone.
 */
fun meshCoreAuthToken(identity: MeshCoreIdentity, audience: String, nowSeconds: Long): String {
    val header = buildJsonObject {
        put("alg", "Ed25519")
        put("typ", "JWT")
    }
    val claims = buildJsonObject {
        put("publicKey", identity.publicKey.hex().uppercase())
        put("aud", audience)
        put("iat", nowSeconds)
        put("exp", nowSeconds + TOKEN_LIFETIME_SECONDS)
    }
    val signed = "${header.toString().base64Url()}.${claims.toString().base64Url()}"
    return "$signed.${identity.sign(signed.encodeToByteArray()).hex().uppercase()}"
}

private fun String.base64Url(): String = encodeUtf8().base64Url().trimEnd('=')
