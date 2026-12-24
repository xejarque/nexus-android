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
package org.meshtastic.core.network.radio

import app.cash.turbine.test
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.runTest
import okio.Buffer
import okio.ByteString
import okio.ByteString.Companion.encodeUtf8
import okio.ByteString.Companion.toByteString
import org.meshtastic.core.ble.BleCharacteristic
import org.meshtastic.core.ble.BleService
import org.meshtastic.core.ble.BleWriteType
import org.meshtastic.core.model.MeshCoreChannel
import org.meshtastic.core.model.MeshCoreCipher
import org.meshtastic.core.model.MeshCoreRouteReport
import org.meshtastic.core.repository.HandshakeConstants
import org.meshtastic.proto.AdminMessage
import org.meshtastic.proto.ChannelSettings
import org.meshtastic.proto.Data
import org.meshtastic.proto.FromRadio
import org.meshtastic.proto.MeshPacket
import org.meshtastic.proto.PortNum
import org.meshtastic.proto.ToRadio
import org.meshtastic.proto.User
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import org.meshtastic.proto.Channel as RadioChannel

class MeshCoreRadioProfileTest {
    @Test
    fun `a CLI line goes out tagged and only its own reply comes back`() = runTest {
        val radio = FakeCompanion()
        val profile = MeshCoreRadioProfile(radio)
        profile.fromRadio.test {
            profile.awaitSubscriptionReady()
            assertNull(profile.runCli("ver"), "not before the radio is configured")
            profile.sendToRadio(configRequest(HandshakeConstants.CONFIG_NONCE))
            while (FromRadio.ADAPTER.decode(awaitItem()).config_complete_id == null) Unit
            profile.sendToRadio(configRequest(HandshakeConstants.NODE_INFO_NONCE))
            while (FromRadio.ADAPTER.decode(awaitItem()).config_complete_id == null) Unit
            // The radio's one queued message is taken first, so the wire is free for the CLI.
            awaitItem()
            val queued = assertNotNull(FromRadio.ADAPTER.decode(awaitItem()).packet)
            profile.onTextStored(queued.id, queued.from)
            radio.inboxDrained.receive()

            assertEquals("> get name", profile.runCli("get name"))
            assertNull(profile.runCli("x".repeat(MeshCoreCompanionCodec.MAX_CLI_LINE_BYTES)))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `both channel networks are discovered over one Companion session and text is committed before the next read`() =
        runTest {
            val radio = FakeCompanion()
            val profile = MeshCoreRadioProfile(radio)
            profile.fromRadio.test {
                profile.awaitSubscriptionReady()
                profile.sendToRadio(configRequest(HandshakeConstants.CONFIG_NONCE))
                val channels = mutableMapOf<Int, String>()
                var frame = FromRadio.ADAPTER.decode(awaitItem())
                while (frame.config_complete_id == null) {
                    frame.channel?.let { channel -> channels[channel.index] = channel.settings?.name.orEmpty() }
                    frame = FromRadio.ADAPTER.decode(awaitItem())
                }
                assertEquals("#mt-local", channels[0])
                assertEquals("MC:Public", channels[11])
                assertEquals(HandshakeConstants.CONFIG_NONCE, frame.config_complete_id)

                profile.sendToRadio(configRequest(HandshakeConstants.NODE_INFO_NONCE))
                assertNotNull(FromRadio.ADAPTER.decode(awaitItem()).node_info)
                assertEquals(
                    HandshakeConstants.NODE_INFO_NONCE,
                    FromRadio.ADAPTER.decode(awaitItem()).config_complete_id,
                )

                val announced = assertNotNull(FromRadio.ADAPTER.decode(awaitItem()).packet)
                assertEquals(PortNum.NODEINFO_APP, announced.decoded?.portnum)
                val author = User.ADAPTER.decode(assertNotNull(announced.decoded).payload)
                assertEquals("A (MC)", author.long_name)
                assertEquals(true, author.is_unmessagable)

                val received = assertNotNull(FromRadio.ADAPTER.decode(awaitItem()).packet)
                assertEquals(11, received.channel)
                assertEquals(announced.from, received.from)
                assertEquals("hello", received.decoded?.payload?.utf8())
                assertEquals(1, radio.syncRequests)
                profile.onTextStored(received.id, received.from)
                radio.inboxDrained.receive()
                assertEquals(2, radio.syncRequests)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `the path the radio logged for a channel text is reported as its route`() = runTest {
        val radio = FakeCompanion(logged = loggedHello(path = byteArrayOf(0x5A, 0x6B)))
        val profile = MeshCoreRadioProfile(radio)
        profile.fromRadio.test {
            profile.awaitSubscriptionReady()
            profile.sendToRadio(configRequest(HandshakeConstants.CONFIG_NONCE))
            while (FromRadio.ADAPTER.decode(awaitItem()).config_complete_id == null) Unit
            profile.sendToRadio(configRequest(HandshakeConstants.NODE_INFO_NONCE))
            while (FromRadio.ADAPTER.decode(awaitItem()).config_complete_id == null) Unit
            assertEquals(PortNum.NODEINFO_APP, FromRadio.ADAPTER.decode(awaitItem()).packet?.decoded?.portnum)

            // The logged packet also reaches the app as a raw tunnel packet, for the chats the phone reads itself.
            assertNotNull(FromRadio.ADAPTER.decode(awaitItem()).packet?.encrypted)
            val received = assertNotNull(FromRadio.ADAPTER.decode(awaitItem()).packet)
            profile.onTextStored(received.id, received.from)
            val report = assertNotNull(FromRadio.ADAPTER.decode(awaitItem()).packet?.decoded)

            assertEquals(PortNum.PRIVATE_APP, report.portnum)
            val parsed = assertNotNull(MeshCoreRouteReport.parse(report.payload))
            assertEquals(received.id, parsed.packetId)
            assertEquals(listOf("5a", "6b"), parsed.route.relays)
            cancelAndIgnoreRemainingEvents()
        }
    }

    /** `LOG_RX_DATA` for the "A: hello" the fake radio queues on the channel named `Public`. */
    private fun loggedHello(path: ByteArray): ByteArray {
        val key = "Public".encodeUtf8().sha256().substring(0, 16)
        val plain = Buffer().writeIntLe(1_790_000_000).writeByte(0).writeUtf8("A: hello").readByteArray()
        val sealed = MeshCoreCipher.encryptThenMac(key.toByteArray().copyOf(32).toByteString(), plain)
        return Buffer()
            .write(byteArrayOf(0x88.toByte(), 12, -90, 0x15))
            .writeByte(path.size)
            .write(path)
            .writeByte(MeshCoreChannel("Public", key).hash)
            .write(sealed)
            .readByteArray()
    }

    private fun configRequest(nonce: Int) = ToRadio.Builder().also { it.want_config_id = nonce }.build().encode()

    @Test
    fun `a channel written by the app reaches its radio slot without the MC prefix`() = runTest {
        val radio = FakeCompanion()
        val profile = MeshCoreRadioProfile(radio)
        profile.fromRadio.test {
            profile.awaitSubscriptionReady()
            profile.sendToRadio(configRequest(HandshakeConstants.CONFIG_NONCE))
            var self = 0
            var message = FromRadio.ADAPTER.decode(awaitItem())
            while (message.config_complete_id == null) {
                message.my_info?.let { self = it.my_node_num }
                message = FromRadio.ADAPTER.decode(awaitItem())
            }
            // Administration is only taken once the contacts are read, in the second handshake stage.
            profile.sendToRadio(configRequest(HandshakeConstants.NODE_INFO_NONCE))
            while (FromRadio.ADAPTER.decode(awaitItem()).config_complete_id == null) Unit
            // The radio's one queued message is taken first, so the wire is free for the command.
            awaitItem()
            val queued = assertNotNull(FromRadio.ADAPTER.decode(awaitItem()).packet)
            profile.onTextStored(queued.id, queued.from)
            radio.inboxDrained.receive()
            val psk = "0123456789abcdef".encodeUtf8()

            profile.sendToRadio(setChannelRequest(self, index = 12, name = "MC:club", psk = psk))

            val frame = radio.channelWrites.receive()
            assertEquals(12, frame[1].toInt())
            assertEquals("club", frame.copyOfRange(2, 34).takeWhile { it != 0.toByte() }.toByteArray().decodeToString())
            assertEquals(psk, frame.copyOfRange(34, frame.size).toByteString())
            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun setChannelRequest(self: Int, index: Int, name: String, psk: ByteString): ByteArray {
        val settings =
            ChannelSettings.Builder()
                .also {
                    it.name = name
                    it.psk = psk
                }
                .build()
        val channel =
            RadioChannel.Builder()
                .also {
                    it.index = index
                    it.role = RadioChannel.Role.SECONDARY
                    it.settings = settings
                }
                .build()
        val admin = AdminMessage.Builder().also { it.set_channel = channel }.build()
        val data =
            Data.Builder()
                .also {
                    it.portnum = PortNum.ADMIN_APP
                    it.payload = AdminMessage.ADAPTER.encode(admin).toByteString()
                }
                .build()
        val packet =
            MeshPacket.Builder()
                .also {
                    it.to = self
                    it.id = 7
                    it.decoded = data
                }
                .build()
        return ToRadio.Builder().also { it.packet = packet }.build().encode()
    }

    private class FakeCompanion(private val logged: ByteArray? = null) : BleService {
        val channelWrites = Channel<ByteArray>(Channel.UNLIMITED)
        private val notifications = Channel<ByteArray>(Channel.UNLIMITED)
        val inboxDrained = Channel<Unit>(1)
        var syncRequests = 0
            private set

        override fun observe(characteristic: BleCharacteristic) = notifications.receiveAsFlow()

        override fun hasCharacteristic(characteristic: BleCharacteristic) = true

        override fun preferredWriteType(characteristic: BleCharacteristic) = BleWriteType.WITH_RESPONSE

        override suspend fun read(characteristic: BleCharacteristic) = error("Companion does not use reads")

        override suspend fun write(characteristic: BleCharacteristic, data: ByteArray, writeType: BleWriteType) {
            val response =
                when (data[0].toInt()) {
                    0x16 ->
                        ByteArray(82).also {
                            it[0] = 0x0D
                            it[1] = 14
                            it[3] = 12
                        }

                    0x01 ->
                        ByteArray(58).also {
                            it[0] = 0x05
                            it[4] = 23
                        }

                    0x1F -> channel(data[1].toInt())

                    0x20 -> {
                        channelWrites.send(data)
                        byteArrayOf(0x00)
                    }

                    0x04 -> {
                        notifications.send(byteArrayOf(0x02, 0, 0, 0, 0))
                        byteArrayOf(0x04, 0, 0, 0, 0)
                    }

                    0x0A -> {
                        syncRequests++
                        if (syncRequests == 1) {
                            logged?.let { notifications.send(it) }
                            Buffer()
                                .write(byteArrayOf(0x11, 12, 0, 0, 11, 0, 0))
                                .writeIntLe(1_790_000_000)
                                .writeUtf8("A: hello")
                                .readByteArray()
                        } else {
                            inboxDrained.send(Unit)
                            byteArrayOf(0x0A)
                        }
                    }

                    0x42 -> byteArrayOf(0x1D) + cliAnswer(data.decodeToString(1, data.size))

                    else -> error("Unexpected Companion command")
                }
            notifications.send(response)
        }

        /** Echoes the request tag as ZephtaCore does, after a reply left over from a command given up on. */
        private suspend fun cliAnswer(line: String): ByteArray {
            notifications.send(byteArrayOf(0x1D) + "99|stale".encodeToByteArray())
            return "${line.substring(0, 3)}> ${line.substring(3)}".encodeToByteArray()
        }

        private fun channel(index: Int): ByteArray {
            val name =
                when (index) {
                    0 -> "#mt-local"
                    11 -> "Public"
                    else -> ""
                }.encodeUtf8()
            val key = name.sha256().substring(0, 16)
            return Buffer()
                .writeByte(0x12)
                .writeByte(index)
                .write(name)
                .write(ByteArray(32 - name.size))
                .write(key)
                .readByteArray()
        }
    }
}
