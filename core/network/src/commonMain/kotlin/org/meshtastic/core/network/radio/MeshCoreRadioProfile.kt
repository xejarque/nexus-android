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

import co.touchlab.kermit.Logger
import kotlinx.atomicfu.atomic
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.consumeEach
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import okio.Buffer
import okio.ByteString
import okio.ByteString.Companion.encodeUtf8
import okio.ByteString.Companion.toByteString
import org.meshtastic.core.ble.BleService
import org.meshtastic.core.ble.BleWriteType
import org.meshtastic.core.ble.MeshCoreBle
import org.meshtastic.core.ble.MeshtasticRadioProfile
import org.meshtastic.core.common.util.crc32
import org.meshtastic.core.common.util.nowSeconds
import org.meshtastic.core.model.MeshCoreChannel
import org.meshtastic.core.model.MeshCoreSos
import org.meshtastic.core.model.NodeAddress
import org.meshtastic.core.model.meshCoreCompanionVersion
import org.meshtastic.core.repository.HandshakeConstants
import org.meshtastic.proto.AdminMessage
import org.meshtastic.proto.ChannelSettings
import org.meshtastic.proto.Config
import org.meshtastic.proto.Data
import org.meshtastic.proto.DeviceMetadata
import org.meshtastic.proto.FromRadio
import org.meshtastic.proto.MeshPacket
import org.meshtastic.proto.MyNodeInfo
import org.meshtastic.proto.NodeInfo
import org.meshtastic.proto.PortNum
import org.meshtastic.proto.Position
import org.meshtastic.proto.QueueStatus
import org.meshtastic.proto.Routing
import org.meshtastic.proto.ToRadio
import org.meshtastic.proto.User
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import org.meshtastic.proto.Channel as RadioChannel

/** Translates MeshCore Companion into the shared radio events consumed by Nexus, entirely on the phone. */
@Suppress("MagicNumber", "TooManyFunctions")
internal class MeshCoreRadioProfile(private val service: BleService) : MeshtasticRadioProfile {
    private val rx = service.characteristic(MeshCoreBle.rx)
    private val tx = service.characteristic(MeshCoreBle.tx)
    private val subscribed = CompletableDeferred<Unit>()
    private val commands = Channel<ToRadio>(Channel.BUFFERED)
    private val responses = Channel<ByteArray>(Channel.BUFFERED)
    private val pushes = Channel<ByteArray>(Channel.BUFFERED)
    private val messageWaiting = Channel<Unit>(Channel.CONFLATED)
    private val heardFrames = Channel<ByteArray>(HEARD_BUFFER, BufferOverflow.DROP_OLDEST)
    private val heardWaiting = Channel<Unit>(Channel.CONFLATED)
    private val heardPackets = MeshCoreHeardPackets()
    private val rawTunnel = MeshCoreRawTunnel()
    private val storage = atomic<PendingStorage?>(null)
    private val wire = Mutex()
    private val codec = MeshCoreCompanionCodec
    private val peers = mutableMapOf<Int, MeshCoreCompanionCodec.Peer>()
    private val groups = mutableMapOf<Int, MeshCoreCompanionCodec.Group>()
    private val awaitingAck = mutableMapOf<Int, MeshPacket>()
    private val announcedSenders = mutableSetOf<Int>()
    private var self: MeshCoreCompanionCodec.Peer? = null
    private var contactsReady = false

    /** True once the texts that waited in the radio are read: any later one was heard just now. */
    private var backlogRead = false
    private var lastSendTimestamp = 0
    private var cliTag = 0

    /** A CLI line the radio has not answered: its late reply or ERROR can still arrive ahead of a later answer. */
    private var cliUnanswered = false

    private class PendingStorage(val packetId: Int, val sender: Int, val carrier: TextCarrier?) {
        val stored = CompletableDeferred<Unit>()
    }

    /** One read of the radio's inbox; [unstored] is the text it handed to the app, if it held one. */
    private class Fetched(val unstored: PendingStorage? = null)

    init {
        check(service.hasCharacteristic(rx) && service.hasCharacteristic(tx)) {
            "Missing MeshCore Companion characteristics"
        }
    }

    override val logRadio: Flow<ByteArray> = emptyFlow()

    override val fromRadio: Flow<ByteArray> = channelFlow {
        val emit: suspend (FromRadio) -> Unit = { send(it.encode()) }
        launch {
            service
                .observe(tx) { subscribed.complete(Unit) }
                .collect { frame ->
                    val code = frame.firstOrNull()?.toInt()?.and(0xFF) ?: return@collect
                    when {
                        code == codec.MESSAGE_WAITING -> messageWaiting.trySend(Unit)

                        code == codec.LOG_RX_DATA -> {
                            heardFrames.trySend(frame)
                            heardWaiting.trySend(Unit)
                        }

                        code >= 0x80 -> pushes.send(frame)

                        else -> responses.send(frame)
                    }
                }
        }
        launch {
            for (command in commands) wire.withLock { handleCommand(command, emit) }
        }
        launch {
            for (push in pushes) wire.withLock { handlePush(push, emit) }
        }
        launch {
            heardWaiting.receiveAsFlow().collect { wire.withLock { drainHeard(emit) } }
        }
        messageWaiting.consumeEach {
            while (true) {
                // Release the wire between reads so outgoing texts and unsolicited events can run.
                val fetched = wire.withLock { if (contactsReady) fetchMessage(emit) else null } ?: break
                // The radio forgets a text once it is read, so the next one waits until this one is stored.
                fetched.unstored?.let { unstored -> awaitStorage(unstored, emit) }
            }
        }
    }

    override suspend fun awaitSubscriptionReady() = subscribed.await()

    override suspend fun sendToRadio(packet: ByteArray) {
        commands.send(ToRadio.ADAPTER.decode(packet))
    }

    fun onTextStored(id: Int, sender: Int) {
        storage.value?.takeIf { it.packetId == id && it.sender == sender }?.stored?.complete(Unit)
    }

    /** Runs a line of the radio's own CLI; null when the radio has none, refused it or did not answer in time. */
    suspend fun runCli(line: String): String? = wire.withLock {
        val bytes = line.encodeUtf8().size
        if (!contactsReady || bytes !in 1..codec.MAX_CLI_LINE_BYTES - CLI_TAG_BYTES) return@withLock null
        cliTag++
        write(codec.runCli(cliTag, line))
        var answered = false
        try {
            withTimeoutOrNull(CLI_TIMEOUT) { readCliReply(cliTag).also { answered = true } }
        } finally {
            if (!answered) cliUnanswered = true
        }
    }

    /** Replies to commands that were given up on are skipped. */
    private suspend fun readCliReply(tag: Int): String? {
        var reply: String? = null
        var refused = false
        do {
            val frame = responses.receive()
            when (frame[0].toInt()) {
                codec.CLI_REPLY -> {
                    reply = codec.cliReply(frame, tag)
                    if (reply == null) cliUnanswered = false // The line given up on was answered after all.
                }

                codec.ERROR -> {
                    refused = !cliUnanswered // The first ERROR belongs to the line given up on.
                    cliUnanswered = false
                }
            }
        } while (reply == null && !refused)
        return reply
    }

    private suspend fun write(frame: ByteArray) = service.write(rx, frame, BleWriteType.WITH_RESPONSE)

    private suspend fun read(vararg accepted: Int): ByteArray = checkNotNull(
        withTimeoutOrNull(8.seconds) {
            var frame = nextAnswer(accepted)
            if (cliUnanswered) {
                cliUnanswered = false
                // An ERROR may be that CLI line's late one, in which case this command's own answer follows it.
                if (frame[0].toInt() == codec.ERROR) {
                    frame = withTimeoutOrNull(LATE_ANSWER_GRACE) { nextAnswer(accepted) } ?: frame
                }
            }
            frame
        },
    ) {
        "MeshCore Companion response timed out"
    }

    private suspend fun nextAnswer(accepted: IntArray): ByteArray {
        var frame: ByteArray
        do {
            frame = responses.receive()
        } while (frame[0].toInt() and 0xFF !in accepted && frame[0].toInt() != codec.ERROR)
        return frame
    }

    private suspend fun request(frame: ByteArray, vararg accepted: Int): ByteArray {
        write(frame)
        return read(*accepted)
    }

    private suspend fun handleCommand(command: ToRadio, emit: suspend (FromRadio) -> Unit) {
        val packet = command.packet
        when {
            command.want_config_id == HandshakeConstants.CONFIG_NONCE -> loadConfiguration(emit)

            command.want_config_id == HandshakeConstants.NODE_INFO_NONCE -> loadContacts(emit)

            command.heartbeat != null -> {
                request(byteArrayOf(codec.GET_DEVICE_TIME.toByte()), codec.DEVICE_TIME)
                emit(queueStatus())
                messageWaiting.trySend(Unit) // Recover from a lossy MSG_WAITING push.
            }

            packet != null -> sendPacket(packet, emit)
        }
    }

    private suspend fun loadConfiguration(emit: suspend (FromRadio) -> Unit) {
        contactsReady = false
        backlogRead = false
        peers.clear()
        groups.clear()
        awaitingAck.clear()
        heardPackets.clear()
        val device = codec.device(request(codec.queryDevice(), codec.DEVICE_INFO))
        val own = codec.selfInfo(request(codec.startApp(), codec.SELF_INFO))
        self = own
        emit(
            FromRadio.Builder()
                .also { it.my_info = MyNodeInfo.Builder().also { info -> info.my_node_num = own.num }.build() }
                .build(),
        )
        emit(
            FromRadio.Builder()
                .also {
                    it.metadata =
                        DeviceMetadata.Builder()
                            .also { meta ->
                                meta.firmware_version =
                                    meshCoreCompanionVersion(device.firmwareVersion, device.channelCount)
                            }
                            .build()
                }
                .build(),
        )
        val lora = Config.LoRaConfig.Builder().also { it.tx_enabled = true }.build()
        emit(
            FromRadio.Builder()
                .also { it.config = Config.Builder().also { config -> config.lora = lora }.build() }
                .build(),
        )
        repeat(device.channelCount) { index ->
            val group = codec.channel(request(codec.getChannel(index), codec.CHANNEL_INFO))
            check(group.index == index) { "MeshCore Companion reported a different channel slot" }
            if (group.name.isNotEmpty()) groups[index] = group
            emit(FromRadio.Builder().also { it.channel = group.channelInfo() }.build())
        }
        emit(completed(HandshakeConstants.CONFIG_NONCE))
    }

    private suspend fun loadContacts(emit: suspend (FromRadio) -> Unit) {
        val own = checkNotNull(self)
        val start = request(byteArrayOf(codec.GET_CONTACTS.toByte()), codec.CONTACT_START)
        check(start[0].toInt() == codec.CONTACT_START) { "MeshCore Companion refused to list contacts" }
        emit(FromRadio.Builder().also { it.node_info = own.nodeInfo(local = true) }.build())
        while (true) {
            val next = read(codec.CONTACT, codec.CONTACT_END)
            when (next[0].toInt()) {
                codec.CONTACT_END -> break

                codec.CONTACT -> {
                    val peer = codec.contact(next)
                    if (register(peer, own.num)) {
                        emit(FromRadio.Builder().also { it.node_info = peer.nodeInfo() }.build())
                    }
                }

                else -> error("MeshCore Companion interrupted the contact list")
            }
        }
        contactsReady = true
        emit(completed(HandshakeConstants.NODE_INFO_NONCE))
        messageWaiting.trySend(Unit)
    }

    private fun register(peer: MeshCoreCompanionCodec.Peer, ownNum: Int): Boolean {
        val existing = peers[peer.num]
        if (peer.num == ownNum || (existing != null && existing.key != peer.key)) return false
        peers[peer.num] = peer
        return true
    }

    private suspend fun handlePush(frame: ByteArray, emit: suspend (FromRadio) -> Unit) {
        val own = self ?: return
        if (!contactsReady) return
        when (frame[0].toInt() and 0xFF) {
            codec.SEND_CONFIRMED ->
                awaitingAck.remove(codec.ackCode(frame, 1))?.let { packet ->
                    emit(routing(packet, Routing.Error.NONE, packet.to))
                }

            codec.NEW_ADVERT -> publishPeer(codec.contact(frame), own, emit)

            codec.ADVERT ->
                codec.contactKey(frame)?.let { key ->
                    val response = request(codec.getContact(key), codec.CONTACT)
                    if (response[0].toInt() == codec.CONTACT) publishPeer(codec.contact(response), own, emit)
                }

            codec.CONTACT_DELETED ->
                codec.contactKey(frame)?.let { key ->
                    peers.entries.removeAll { it.value.key == key }
                }
        }
    }

    /** Takes in the packets the radio logged, in order. Every caller holds [wire]. */
    private suspend fun drainHeard(emit: suspend (FromRadio) -> Unit) {
        val frames = generateSequence { heardFrames.tryReceive().getOrNull() }.toList()
        self?.let { own -> frames.forEach { emitTunnelPackets(it, own.num, emit) } }
        frames.mapNotNull { codec.heard(it) }.mapNotNull { heardPackets.heard(it) }.forEach { emitRoute(it, emit) }
    }

    private suspend fun emitTunnelPackets(frame: ByteArray, ownNum: Int, emit: suspend (FromRadio) -> Unit) {
        rawTunnel.heard(frame, ownNum, nowSeconds.toInt()).forEach { packet ->
            emit(FromRadio.Builder().also { it.packet = packet }.build())
        }
    }

    /** Hands a route to the app as a private-port packet of our own node, so the packet log keeps it. */
    private suspend fun emitRoute(route: HeardRoute, emit: suspend (FromRadio) -> Unit) {
        val own = self ?: return
        val data =
            Data.Builder()
                .also {
                    it.portnum = PortNum.PRIVATE_APP
                    it.payload = route.report()
                }
                .build()
        emit(packetFrom(own.num, own.num, data))
    }

    private suspend fun publishPeer(
        peer: MeshCoreCompanionCodec.Peer,
        own: MeshCoreCompanionCodec.Peer,
        emit: suspend (FromRadio) -> Unit,
    ) {
        if (!register(peer, own.num)) return
        val info = peer.nodeInfo()
        val user =
            Data.Builder()
                .also {
                    it.portnum = PortNum.NODEINFO_APP
                    it.payload = checkNotNull(info.user).encode().toByteString()
                }
                .build()
        emit(packetFrom(peer.num, own.num, user))
        info.position?.let { position ->
            val data =
                Data.Builder()
                    .also {
                        it.portnum = PortNum.POSITION_APP
                        it.payload = position.encode().toByteString()
                    }
                    .build()
            emit(packetFrom(peer.num, own.num, data))
        }
    }

    @Suppress("ReturnCount")
    private suspend fun sendPacket(packet: MeshPacket, emit: suspend (FromRadio) -> Unit) {
        drainHeard(emit) // What was heard before this send cannot be a repeat of it.
        val encrypted = packet.encrypted
        if (encrypted != null) {
            // A radio older than the command answers with an error; the frame is lost either way.
            rawTunnel.command(encrypted)?.let { request(it, codec.OK, codec.ERROR) }
            return
        }
        val decoded = packet.decoded
        val own = self
        if (contactsReady && own != null && decoded?.portnum == PortNum.ADMIN_APP && packet.to == own.num) {
            administer(packet, decoded, emit)
            return
        }
        if (!contactsReady || own == null || decoded?.portnum != PortNum.TEXT_MESSAGE_APP || decoded.emoji != 0) {
            emit(routing(packet, Routing.Error.BAD_REQUEST))
            return
        }
        val timestamp = maxOf(nowSeconds.toInt(), lastSendTimestamp + 1)
        lastSendTimestamp = timestamp
        val broadcast = packet.to == NodeAddress.NODENUM_BROADCAST
        val limit = codec.MAX_TEXT_BYTES - if (broadcast) own.name.encodeUtf8().size + 2 else 0
        val payload = decoded.payload
        if (payload.size !in 1..limit) {
            emit(routing(packet, Routing.Error.TOO_LARGE))
            return
        }
        if (broadcast) {
            val group = groups[packet.channel]
            val accepted =
                group != null && request(codec.sendText(group, timestamp, payload), codec.OK)[0].toInt() == codec.OK
            if (accepted) {
                val channel = MeshCoreChannel(group.name, group.secret)
                val body = "${own.name}: ${payload.utf8()}"
                heardPackets.followSent(packet.id, channelTextCarrier(channel, timestamp, body))
                emit(queueStatus(packet.id))
            }
            emit(routing(packet, if (accepted) Routing.Error.NONE else Routing.Error.NO_CHANNEL))
        } else {
            sendDirectPacket(packet, timestamp, payload, emit)
        }
    }

    /** The only administration a companion radio gets is its channel slots. */
    private suspend fun administer(packet: MeshPacket, data: Data, emit: suspend (FromRadio) -> Unit) {
        val admin = AdminMessage.ADAPTER.decode(data.payload)
        val isTransactionMark = admin.begin_edit_settings == true || admin.commit_edit_settings == true
        val done = isTransactionMark || admin.set_channel?.let { writeChannel(it) } == true
        emit(queueStatus(packet.id))
        emit(routing(packet, if (done) Routing.Error.NONE else Routing.Error.BAD_REQUEST))
    }

    @Suppress("ReturnCount")
    private suspend fun writeChannel(channel: RadioChannel): Boolean {
        val name = channel.settings?.name.orEmpty()
        val secret = channel.settings?.psk ?: ByteString.EMPTY
        val frees = channel.role == RadioChannel.Role.DISABLED || name.isEmpty()
        val meshCoreName =
            when {
                frees -> ""

                name.startsWith(MESHCORE_PREFIX) -> name.removePrefix(MESHCORE_PREFIX)

                name.startsWith(MESHTASTIC_ON_COMPANION_PREFIX) -> name

                // A Meshtastic channel is added on the radio itself.
                else -> return false
            }
        val key = if (frees) ByteArray(SECRET_SIZE_BYTES).toByteString() else secret
        if (key.size != SECRET_SIZE_BYTES || meshCoreName.encodeUtf8().size > MAX_CHANNEL_NAME_BYTES) return false
        val accepted = request(codec.setChannel(channel.index, meshCoreName, key), codec.OK, codec.ERROR)
        if (accepted[0].toInt() != codec.OK) return false
        val group = MeshCoreCompanionCodec.Group(channel.index, meshCoreName, key)
        if (meshCoreName.isEmpty()) groups.remove(channel.index) else groups[channel.index] = group
        return true
    }

    private suspend fun sendDirectPacket(
        packet: MeshPacket,
        timestamp: Int,
        payload: ByteString,
        emit: suspend (FromRadio) -> Unit,
    ) {
        val peer = peers[packet.to]
        val prefix = peer?.key?.substring(0, codec.KEY_PREFIX_SIZE)
        val unique = prefix != null && peers.values.count { it.key.startsWith(prefix) } == 1
        if (peer == null || !unique || !peer.canChat) {
            emit(routing(packet, Routing.Error.NO_ROUTE))
            return
        }
        val sent = request(codec.sendText(peer, timestamp, payload), codec.SENT)
        if (sent[0].toInt() == codec.SENT) {
            val ackCode = codec.ackCode(sent, 2)
            if (awaitingAck.size >= 64) awaitingAck.remove(awaitingAck.keys.first())
            awaitingAck[ackCode] = packet
            self?.let { own -> heardPackets.followSent(packet.id, directTextCarrier(own.key[0], peer.key[0])) }
            emit(queueStatus(packet.id))
        } else {
            emit(routing(packet, Routing.Error.NO_ROUTE))
        }
    }

    /** Null when the radio holds no more texts. */
    private suspend fun fetchMessage(emit: suspend (FromRadio) -> Unit): Fetched? {
        val frame =
            request(
                byteArrayOf(codec.SYNC_NEXT_MESSAGE.toByte()),
                codec.DIRECT_TEXT,
                codec.CHANNEL_TEXT,
                codec.CHANNEL_DATA,
                codec.NO_MORE_MESSAGES,
            )
        return when (frame[0].toInt()) {
            codec.NO_MORE_MESSAGES -> {
                backlogRead = true
                null
            }

            codec.ERROR -> null

            // Binary channel data is not part of the text inbox.
            codec.CHANNEL_DATA -> Fetched()

            else -> Fetched(codec.text(frame)?.let { publishText(it, emit) })
        }
    }

    /** Hands [text] to the app; the returned entry completes once the app has stored it. */
    private suspend fun publishText(
        text: MeshCoreCompanionCodec.Text,
        emit: suspend (FromRadio) -> Unit,
    ): PendingStorage? {
        val stranger = strangerBehind(text)
        val packet = textPacket(text, stranger) ?: return null
        stranger?.let { announce(it, emit) }
        drainHeard(emit)
        val pending = PendingStorage(packet.id, packet.from, carrierOf(text))
        storage.value = pending
        emit(FromRadio.Builder().also { it.packet = packet }.build())
        return pending
    }

    /**
     * Waits for the app to store [pending] without holding [wire]. Slow storage must not end the session: the radio no
     * longer holds the text, so a reconnect would not bring it back. It is not sent to the app twice either, since two
     * writes of one text could both be stored.
     */
    private suspend fun awaitStorage(pending: PendingStorage, emit: suspend (FromRadio) -> Unit) {
        val stored = withTimeoutOrNull(STORAGE_TIMEOUT) { pending.stored.await() } != null
        storage.compareAndSet(pending, null)
        if (!stored) {
            Logger.w { "MeshCore message not stored after $STORAGE_TIMEOUT; reading the next one" }
            return
        }
        pending.carrier?.let { carries ->
            wire.withLock { heardPackets.followReceived(pending.packetId, carries).forEach { emitRoute(it, emit) } }
        }
    }

    /** How to tell the received [text] apart among the heard packets; null when its route cannot be known. */
    private fun carrierOf(text: MeshCoreCompanionCodec.Text): TextCarrier? =
        if (text.senderPrefix == null) channelCarrierOf(text) else directCarrierOf(text, text.senderPrefix)

    private fun channelCarrierOf(text: MeshCoreCompanionCodec.Text): TextCarrier? = groups[text.channel]?.let {
        channelTextCarrier(MeshCoreChannel(it.name, it.secret), text.timestamp, text.body)
    }

    /** A direct-routed text reaches us without a path, so only a flooded one can be told apart. */
    private fun directCarrierOf(text: MeshCoreCompanionCodec.Text, sender: ByteString): TextCarrier? {
        val own = self
        val hops = text.hops
        if (own == null || hops == null) return null
        val betweenUs = directTextCarrier(sender[0], own.key[0])
        return { heard -> betweenUs(heard) && heard.frame.pathHashes.size == hops && heard.snr == text.snr }
    }

    private val MeshCoreCompanionCodec.Text.writtenName: String
        get() = body.substringBefore(": ", "")

    /**
     * Our own text, echoed back by the radio and marked as sent or failed. Anyone can write the marker, so a channel
     * echo must also carry our own name, which the radio puts after it.
     */
    private val MeshCoreCompanionCodec.Text.isLocalMirror: Boolean
        get() {
            val marked = body.startsWith("(>>✓) ") || body.startsWith("(>>✗) ")
            if (hops != 0 || snr != 0f || !marked) return false
            return senderPrefix != null || body.substringAfter(") ").startsWith("${self?.name}: ")
        }

    private fun contactBehind(text: MeshCoreCompanionCodec.Text): MeshCoreCompanionCodec.Peer? {
        text.senderPrefix?.let { prefix ->
            return peers.values.singleOrNull { it.key.startsWith(prefix) }
        }
        val isMeshtastic = groups[text.channel]?.isMeshtastic == true
        val written = text.writtenName
        // A text with no name before it would otherwise be given to a contact that has none.
        return peers.values
            .singleOrNull {
                it.name.removeSuffix(" (MT)").removePrefix("MT:") == written && it.isMeshtastic == isMeshtastic
            }
            .takeIf { written.isNotBlank() }
    }

    /** The author of a channel text when they are neither us nor one of the radio's contacts. */
    private fun strangerBehind(text: MeshCoreCompanionCodec.Text): MeshCoreChannelSender? =
        if (text.senderPrefix != null || text.isLocalMirror || contactBehind(text) != null) {
            null
        } else {
            MeshCoreChannelSender.named(text.writtenName, groups[text.channel]?.isMeshtastic == true)
        }

    private suspend fun announce(stranger: MeshCoreChannelSender, emit: suspend (FromRadio) -> Unit) {
        if (!announcedSenders.add(stranger.num)) return
        val data =
            Data.Builder()
                .also {
                    it.portnum = PortNum.NODEINFO_APP
                    it.payload = stranger.user().encode().toByteString()
                }
                .build()
        emit(packetFrom(stranger.num, checkNotNull(self).num, data))
    }

    private fun textPacket(text: MeshCoreCompanionCodec.Text, stranger: MeshCoreChannelSender?): MeshPacket? {
        val own = checkNotNull(self)
        val direct = text.senderPrefix != null
        val group = groups[text.channel]
        val peer = contactBehind(text)
        val localMirror = text.isLocalMirror
        val unmarked = if (localMirror) text.body.substringAfter(") ") else text.body
        val authorKnown = localMirror || peer != null || stranger != null
        val namesItsAuthor = !direct && text.writtenName.isNotBlank() && authorKnown
        val body = if (namesItsAuthor) unmarked.substringAfter(": ") else unmarked
        val unknown = if (group?.isMeshtastic == true) UNKNOWN_MT else UNKNOWN_MC
        val sender = if (localMirror) own.num else peer?.num ?: stranger?.num ?: unknown
        val dest =
            if (direct) {
                if (localMirror) peer?.num ?: return null else own.num
            } else {
                NodeAddress.NODENUM_BROADCAST
            }
        val id =
            Buffer()
                .writeInt(sender)
                .writeInt(dest)
                .writeInt(text.channel)
                .writeInt(text.timestamp)
                .writeUtf8(text.body)
                .sha256()
                .let { Buffer().write(it).readInt() }
                .takeUnless { it == 0 } ?: 1
        val data =
            Data.Builder()
                .also {
                    it.portnum = PortNum.TEXT_MESSAGE_APP
                    it.payload = body.encodeUtf8()
                }
                .build()
        return MeshPacket.Builder()
            .also {
                it.id = id
                it.from = sender
                it.to = dest
                it.channel = text.channel
                it.rx_time = text.timestamp
                it.rx_snr = text.snr
                it.hop_start = text.hops?.coerceAtLeast(1) ?: 0
                it.hop_limit = if (text.hops == 0) 1 else 0
                it.decoded = data
                it.pki_encrypted = direct
                // rx_time is the sender's clock, which may be off, so a live SOS says by itself that it is one.
                if (backlogRead && MeshCoreSos.isSos(body)) it.priority = MeshPacket.Priority.ALERT
                if (direct) peer?.let { contact -> it.public_key = contact.key }
            }
            .build()
    }

    private val MeshCoreCompanionCodec.Peer.num: Int
        get() {
            val hash = key.crc32().toInt()
            return if (isMeshtastic) hash else 0x4D000000 or (hash and 0x00FFFFFF)
        }

    private fun MeshCoreCompanionCodec.Peer.nodeInfo(local: Boolean = false): NodeInfo {
        val display = if (local || isMeshtastic) name else "$name (MC)"
        val user =
            User.Builder()
                .also {
                    it.id = NodeAddress.numToDefaultId(num)
                    it.long_name = display
                    it.short_name = name.take(4)
                    it.public_key = key
                    it.is_unmessagable = !canChat
                    if (type == codec.REPEATER) it.role = Config.DeviceConfig.Role.REPEATER
                }
                .build()
        return NodeInfo.Builder()
            .also {
                it.num = num
                it.user = user
                it.last_heard = advertisedAt
                if (
                    (latitude != 0 || longitude != 0) &&
                    latitude in -90_000_000..90_000_000 &&
                    longitude in -180_000_000..180_000_000
                ) {
                    it.position =
                        Position.Builder()
                            .also { fix ->
                                fix.latitude_i = latitude * 10
                                fix.longitude_i = longitude * 10
                            }
                            .build()
                }
            }
            .build()
    }

    private fun MeshCoreCompanionCodec.Group.channelInfo(): RadioChannel = RadioChannel.Builder()
        .also {
            it.index = index
            it.role =
                when {
                    name.isEmpty() -> RadioChannel.Role.DISABLED
                    index == 0 -> RadioChannel.Role.PRIMARY
                    else -> RadioChannel.Role.SECONDARY
                }
            it.settings =
                ChannelSettings.Builder()
                    .also { settings ->
                        if (name.isNotEmpty()) {
                            settings.name = if (isMeshtastic) name else "MC:$name"
                            settings.psk = secret
                        }
                    }
                    .build()
        }
        .build()

    private fun completed(nonce: Int) = FromRadio.Builder().also { it.config_complete_id = nonce }.build()

    private fun queueStatus(id: Int = 0) = FromRadio.Builder()
        .also {
            it.queueStatus =
                QueueStatus.Builder()
                    .also { status ->
                        status.free = 16
                        status.mesh_packet_id = id
                    }
                    .build()
        }
        .build()

    private fun routing(packet: MeshPacket, error: Routing.Error, from: Int = packet.from) = packetFrom(
        from,
        packet.from,
        Data.Builder()
            .also {
                it.portnum = PortNum.ROUTING_APP
                it.request_id = packet.id
                it.payload =
                    Routing.Builder()
                        .also { routing -> routing.error_reason = error }
                        .build()
                        .encode()
                        .toByteString()
            }
            .build(),
    )

    private fun packetFrom(from: Int, to: Int, data: Data) = FromRadio.Builder()
        .also {
            it.packet =
                MeshPacket.Builder()
                    .also { packet ->
                        packet.from = from
                        packet.to = to
                        packet.rx_time = nowSeconds.toInt()
                        packet.decoded = data
                    }
                    .build()
        }
        .build()

    private companion object {
        val CLI_TIMEOUT = 8.seconds
        val LATE_ANSWER_GRACE = 1.seconds
        val STORAGE_TIMEOUT = 2.minutes
        const val CLI_TAG_BYTES = 3
        const val UNKNOWN_MT = 0x4D430002
        const val UNKNOWN_MC = 0x4D430001
        const val HEARD_BUFFER = 64
        const val MESHCORE_PREFIX = "MC:"
        const val MESHTASTIC_ON_COMPANION_PREFIX = "#mt-"
        const val SECRET_SIZE_BYTES = 16

        /** The name field is 32 bytes, the last one the terminator. */
        const val MAX_CHANNEL_NAME_BYTES = 31
    }
}
