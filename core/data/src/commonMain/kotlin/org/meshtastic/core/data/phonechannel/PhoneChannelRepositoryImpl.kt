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
@file:Suppress("MagicNumber")

package org.meshtastic.core.data.phonechannel

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import okio.ByteString.Companion.encodeUtf8
import org.koin.core.annotation.Single
import org.meshtastic.core.common.di.ApplicationCoroutineScope
import org.meshtastic.core.common.util.crc32
import org.meshtastic.core.common.util.nowMillis
import org.meshtastic.core.model.CompanionChannel
import org.meshtastic.core.model.CompanionConversation
import org.meshtastic.core.model.CompanionData
import org.meshtastic.core.model.CompanionMessage
import org.meshtastic.core.model.ConnectionState
import org.meshtastic.core.model.DataPacket
import org.meshtastic.core.model.MeshProfile
import org.meshtastic.core.model.MessageStatus
import org.meshtastic.core.model.NexusFeatureMask
import org.meshtastic.core.model.NodeAddress
import org.meshtastic.core.model.PhoneChannel
import org.meshtastic.core.model.isKeyedContact
import org.meshtastic.core.model.nexus.nexusChannelIndex
import org.meshtastic.core.repository.CompanionSendResult
import org.meshtastic.core.repository.ConnectionStateProvider
import org.meshtastic.core.repository.MeshCoreCompanionRepository
import org.meshtastic.core.repository.MeshDataHandler
import org.meshtastic.core.repository.NodeManager
import org.meshtastic.core.repository.NodeRepository
import org.meshtastic.core.repository.PacketHandler
import org.meshtastic.core.repository.PacketQueueRejectedException
import org.meshtastic.core.repository.PacketRepository
import org.meshtastic.core.repository.PhoneChannelRadio
import org.meshtastic.core.repository.PhoneChannelRadioCommand
import org.meshtastic.core.repository.PhoneChannelRepository
import org.meshtastic.core.repository.PhoneChannelsState
import org.meshtastic.core.repository.RadioConfigRepository
import org.meshtastic.core.repository.RadioSessionContext
import org.meshtastic.core.repository.UiPrefs
import org.meshtastic.core.repository.usecase.SendMessageOutcome
import org.meshtastic.core.repository.usecase.SendMessageUseCase
import org.meshtastic.proto.MeshPacket
import org.meshtastic.proto.PortNum
import org.meshtastic.proto.ToRadio
import org.meshtastic.proto.User

/** The channels kept on the phone: MeshCore ones through the virtual companion, Meshtastic ones encrypted here. */
@Single(binds = [PhoneChannelRepository::class])
@Suppress("TooManyFunctions", "LongParameterList")
class PhoneChannelRepositoryImpl(
    private val companion: MeshCoreCompanionRepository,
    private val packetHandler: PacketHandler,
    private val nodeRepository: NodeRepository,
    private val nodeManager: NodeManager,
    private val radioConfigRepository: RadioConfigRepository,
    private val uiPrefs: UiPrefs,
    private val connectionStateProvider: ConnectionStateProvider,
    private val packetRepository: Lazy<PacketRepository>,
    private val dataHandler: Lazy<MeshDataHandler>,
    private val sendMessageUseCase: Lazy<SendMessageUseCase>,
    private val scope: ApplicationCoroutineScope,
) : PhoneChannelRepository {
    private data class Features(val nodeNum: Int, val mask: NexusFeatureMask)

    private val features = MutableStateFlow<Features?>(null)

    /** Packet ids of the Meshtastic texts sent, to tell a repeat of one from news. */
    private val sentIds = ArrayDeque<Int>()

    /**
     * Sender and packet id of the texts read: the radio hands over every copy of a packet it cannot decrypt, and a
     * reaction or its notification must not count twice.
     */
    private val readPackets = LinkedHashSet<Pair<Int, Int>>()

    /** Packet ids of the MeshCore texts sent, by the companion's message id: repeats name no packet id. */
    private val sentTexts = LinkedHashMap<String, Int>()

    override val state: StateFlow<PhoneChannelsState> =
        combine(companion.data, radioConfigRepository.channelSetFlow, nodeRepository.myNodeInfo, features) {
                data,
                channelSet,
                myNodeInfo,
                reported,
            ->
            val myNodeNum = myNodeInfo?.myNodeNum
            val radio = phoneChannelRadio(myNodeInfo?.firmwareVersion, myNodeNum, data)
            val mask = reported?.takeIf { it.nodeNum == myNodeNum }?.mask
            PhoneChannelsState(
                channels = phoneChannels(data, channelSet, radio),
                radio = radio,
                rawOn = mask?.rawTunnel,
                opaqueOn = mask?.forwardsOpaque,
            )
        }
            .stateIn(scope, SharingStarted.Eagerly, PhoneChannelsState())

    init {
        scope.launch { keepNumbersStored() }
        scope.launch { forgetFeaturesOnDisconnect() }
        scope.launch { turnOpaqueOnWhenNeeded() }
    }

    private suspend fun keepNumbersStored() {
        companion.data.collectLatest { data -> if (needsNumbers(data)) companion.updatePhoneChannels { it } }
    }

    private fun needsNumbers(data: CompanionData) = data.phone.numbered(data.channels) != data.phone

    private suspend fun forgetFeaturesOnDisconnect() {
        connectionStateProvider.connectionState.collectLatest {
            if (it != ConnectionState.Connected) features.value = null
        }
    }

    /** A Nexus radio forgets the feature at every boot, and Meshtastic phone channels are deaf without it. */
    private suspend fun turnOpaqueOnWhenNeeded() =
        combine(state, connectionStateProvider.connectionState) { channels, connection ->
            connection == ConnectionState.Connected &&
                channels.radio == PhoneChannelRadio.NEXUS &&
                channels.opaqueOn != true &&
                channels.channels.any { it.profile == MeshProfile.MESHTASTIC && it.listed }
        }
            .distinctUntilChanged()
            .collectLatest { needed ->
                if (needed) {
                    delay(SETTLE_MS)
                    command(PhoneChannelRadioCommand.ENABLE_OPAQUE)
                }
            }

    override suspend fun addMeshCore(name: String, keyHex: String): Boolean = companion.addChannel(name, keyHex)

    override suspend fun addMeshtastic(name: String, pskHex: String): Boolean {
        val channel = CompanionChannel(name.trim(), pskHex.lowercase())
        val psk = channel.keyHex.decodeHexOrNull()
        val validName = channel.name.encodeUtf8().size in 1..MAX_NAME_BYTES
        // An empty PSK means "the primary's key" on a radio and there is no primary here; "00" is no encryption.
        if (!validName || psk == null || psk.size == 0 || psk.size > MAX_PSK_BYTES) return false
        var added = false
        companion.updatePhoneChannels { phone ->
            added = phone.meshtastic.none { it.name == channel.name && it.keyHex == channel.keyHex }
            if (added) phone.copy(meshtastic = phone.meshtastic + channel) else phone
        }
        return added
    }

    override suspend fun remove(number: Int) {
        val channel = state.value.channel(number) ?: return
        if (channel.profile == MeshProfile.MESHCORE) {
            companion.removeChannel(channel.keyHex)
        } else {
            companion.updatePhoneChannels { phone ->
                phone.copy(
                    meshtastic = phone.meshtastic.filterNot { it.name == channel.name && it.keyHex == channel.keyHex },
                )
            }
        }
    }

    override suspend fun command(command: PhoneChannelRadioCommand): Boolean {
        val settings = radioConfigRepository.channelSetFlow.first().settings
        val channel = nexusChannelIndex(settings, uiPrefs.nexusChannelName.value)
        if (channel < 0) return false
        val contactKey = "$channel${NodeAddress.ID_BROADCAST}"
        return sendMessageUseCase.value(command.line, contactKey) is SendMessageOutcome.Queued
    }

    override suspend fun onRadioText(text: String, myNodeNum: Int) {
        val mask = NexusFeatureMask.parse(text) ?: return
        features.value = Features(myNodeNum, mask)
        if (myNodeNum !in companion.data.value.phone.nexusRadios) {
            companion.updatePhoneChannels { it.copy(nexusRadios = it.nexusRadios + myNodeNum) }
        }
    }

    // ---- sending ----

    override suspend fun send(packet: DataPacket) {
        val channel = state.value.channel(packet.channel)?.takeIf { it.usable }
        val myNodeNum = nodeManager.myNodeNum.value
        val sent =
            when {
                channel == null || myNodeNum == null -> false
                channel.profile == MeshProfile.MESHCORE -> sendMeshCore(packet, channel)
                else -> sendMeshtastic(packet, channel, myNodeNum)
            }
        if (sent) {
            packet.status = MessageStatus.ENROUTE
            packet.time = nowMillis
        } else {
            mark(packet.id, MessageStatus.ERROR)
            packet.status = MessageStatus.ERROR
        }
    }

    /** MeshCore has plain channel texts only: no reactions, and a reply goes out as an ordinary text. */
    private suspend fun sendMeshCore(packet: DataPacket, channel: PhoneChannel): Boolean {
        val text = packet.bytes?.utf8()?.trim()
        if (text == null || packet.dataType != PortNum.TEXT_MESSAGE_APP.value || packet.emoji != 0) return false
        nameTheCompanion()
        return when (companion.sendChannel(channel.keyHex, text)) {
            CompanionSendResult.SENT -> {
                rememberSent(channel.keyHex, text, packet.id)
                true
            }

            CompanionSendResult.NOT_SENT -> throw PacketQueueRejectedException("Phone channel text")

            else -> false
        }
    }

    /** The companion stores a text before handing back, so our newest one with these words is this one. */
    private fun rememberSent(keyHex: String, text: String, packetId: Int) {
        val conversation = CompanionConversation.channel(keyHex)
        val message =
            companion.data.value.messages.lastOrNull {
                it.outgoing && it.conversation == conversation && it.text == text
            } ?: return
        sentTexts[message.id] = packetId
        if (sentTexts.size > SENT_LIMIT) sentTexts.remove(sentTexts.keys.first())
    }

    /** MeshCore channel texts start with the writer's name; without one of its own the companion takes the node's. */
    private suspend fun nameTheCompanion() {
        val profile = companion.data.value.profile
        val nodeName = nodeRepository.ourNodeInfo.value?.user?.long_name?.removeSuffix(MESHCORE_SUFFIX).orEmpty()
        if (profile.name.isBlank() && nodeName.isNotBlank()) companion.setProfile(profile.copy(name = nodeName))
    }

    private suspend fun sendMeshtastic(packet: DataPacket, channel: PhoneChannel, myNodeNum: Int): Boolean {
        val hopLimit = radioConfigRepository.localConfigFlow.first().lora?.hop_limit?.takeIf { it > 0 }
        val meshPacket =
            MeshtasticPhoneCodec.encrypt(packet, channel, myNodeNum, hopLimit ?: DEFAULT_HOP_LIMIT) ?: return false
        sentIds.addLast(packet.id)
        if (sentIds.size > SENT_LIMIT) sentIds.removeFirst()
        if (!packetHandler.trySendToRadio(ToRadio.Builder().also { it.packet = meshPacket }.build())) {
            throw PacketQueueRejectedException("Phone channel packet")
        }
        return true
    }

    private suspend fun mark(packetId: Int, status: MessageStatus) {
        val repository = packetRepository.value
        repository.findPacketsWithId(packetId).forEach { repository.updateMessageStatus(it, status) }
        repository
            .findReactionsWithId(packetId)
            .filter { it.status != MessageStatus.RECEIVED }
            .forEach { repository.updateReaction(it.copy(status = status)) }
    }

    // ---- receiving ----

    @Suppress("ReturnCount")
    override suspend fun onEncryptedPacket(packet: MeshPacket, myNodeNum: Int, session: RadioSessionContext) {
        if (packet.to != NodeAddress.NODENUM_BROADCAST) return
        if (packet.from == myNodeNum) {
            // Heard back on air (it has a signal reading): a repeater took it.
            if (packet.rx_rssi != 0 && packet.id in sentIds) mark(packet.id, MessageStatus.DELIVERED)
            return
        }
        val decoded =
            state.value.channels
                .asSequence()
                .filter { it.profile == MeshProfile.MESHTASTIC && it.listed }
                .firstNotNullOfOrNull { MeshtasticPhoneCodec.decrypt(packet, it) } ?: return
        if (!readPackets.add(packet.from to packet.id)) return
        if (readPackets.size > READ_LIMIT) readPackets.remove(readPackets.first())
        // The data handler files it like any text: duplicates, reactions, filters and notifications included.
        dataHandler.value.handleReceivedData(decoded, myNodeNum, session)
    }

    override suspend fun onMeshCoreText(message: CompanionMessage, myNodeNum: Int) {
        val keyHex = CompanionConversation.channelKey(message.conversation) ?: return
        val channel =
            state.value.channels.firstOrNull {
                it.profile == MeshProfile.MESHCORE && it.keyHex == keyHex && it.listed
            } ?: return
        if (message.outgoing) {
            sentTexts[message.id]?.let { mark(it, MessageStatus.DELIVERED) }
        } else {
            dataHandler.value.rememberDataPacket(received(message, channel), myNodeNum)
        }
    }

    private fun received(message: CompanionMessage, channel: PhoneChannel): DataPacket {
        val senderId = announce(message.sender?.takeIf { it.isNotBlank() } ?: UNKNOWN_SENDER)
        val identity = "${channel.keyHex}|${message.timestamp}|${message.sender}|${message.text}"
        val packet = DataPacket(NodeAddress.ID_BROADCAST, channel.number, message.text)
        packet.from = senderId
        packet.id = identity.encodeUtf8().crc32().toInt().let { if (it == 0) 1 else it }
        // The writer's clock, as on a MeshCore radio: reactions name a message by it. It may be off, so a live SOS
        // says by itself that it is one.
        packet.time = if (message.timestamp > 0) message.timestamp * MILLIS_PER_SECOND else nowMillis
        packet.isLiveAlert = true
        packet.rssi = message.rssi
        packet.snr = message.snr ?: packet.snr
        packet.hopStart = message.hops ?: 0
        packet.hopLimit = 0
        packet.meshProfile = MeshProfile.MESHCORE
        return packet
    }

    /**
     * MeshCore channel texts carry a name and no key, so their writer gets a node that cannot be written to, the same
     * one a companion radio's channel senders get. A writer who is already a contact is filed under it instead.
     *
     * Returns the id their messages are filed under.
     */
    private fun announce(name: String): String {
        val num = MESHCORE_NODE_PREFIX or (name.encodeUtf8().crc32().toInt() and NODE_HASH_MASK)
        val existing = nodeManager.nodeDBbyNodeNum[num]
        // A name two contacts share says nothing about which of them wrote; an ignored sender stays ignored.
        val contact =
            nodeManager.nodeDBbyNodeNum.values
                .singleOrNull { it.isKeyedContact && it.user.long_name == name + MESHCORE_SUFFIX }
                ?.takeUnless { existing?.isIgnored == true }
        if (contact != null) return contact.user.id.ifEmpty { NodeAddress.numToDefaultId(contact.num) }
        if (existing == null) {
            val user =
                User.Builder()
                    .also {
                        it.id = NodeAddress.numToDefaultId(num)
                        it.long_name = name + MESHCORE_SUFFIX
                        it.short_name = name.take(SHORT_NAME_LENGTH)
                        it.is_unmessagable = true
                    }
                    .build()
            nodeManager.handleReceivedUser(num, user)
        }
        return NodeAddress.numToDefaultId(num)
    }

    private companion object {
        const val SETTLE_MS = 3_000L
        const val MILLIS_PER_SECOND = 1_000L
        const val SENT_LIMIT = 64
        const val READ_LIMIT = 256
        const val DEFAULT_HOP_LIMIT = 3
        const val MAX_NAME_BYTES = 11
        const val MAX_PSK_BYTES = 32
        const val MESHCORE_SUFFIX = " (MC)"
        const val MESHCORE_NODE_PREFIX = 0x4D000000
        const val NODE_HASH_MASK = 0x00FFFFFF
        const val SHORT_NAME_LENGTH = 4
        const val UNKNOWN_SENDER = "?"
    }
}
