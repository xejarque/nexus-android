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
package org.meshtastic.feature.node.domain.usecase

import co.touchlab.kermit.Logger
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.annotation.Single
import org.meshtastic.core.common.di.ApplicationCoroutineScope
import org.meshtastic.core.common.util.safeCatching
import org.meshtastic.core.model.Message
import org.meshtastic.core.model.MessageStatus
import org.meshtastic.core.model.NodeAddress
import org.meshtastic.core.model.nexus.nexusChannelIndex
import org.meshtastic.core.model.radiocommand.RadioFirmware
import org.meshtastic.core.repository.NodeRepository
import org.meshtastic.core.repository.PacketRepository
import org.meshtastic.core.repository.RadioConfigRepository
import org.meshtastic.core.repository.RadioInterfaceService
import org.meshtastic.core.repository.UiPrefs
import org.meshtastic.core.repository.usecase.SendMessageOutcome
import org.meshtastic.core.repository.usecase.SendMessageUseCase
import org.meshtastic.feature.node.model.radioReplies
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** What became of a command: the replies heard so far, or why there are none. */
sealed interface RadioCommandOutcome {
    data class Reply(val text: String) : RadioCommandOutcome

    data object NotSent : RadioCommandOutcome

    data object NoAnswer : RadioCommandOutcome
}

private val REPLY_WINDOW = 90.seconds
private val SECRET_REPLY_WINDOW = 20.seconds

/** How long a late answer to a secret command is still looked for, to delete it. */
private val SECRET_LATE_WINDOW = 5.minutes
private const val RECENT_MESSAGES = 100

/** Stands for the row of a command already deleted, which no stored message may be mistaken for. */
private const val DELETED_ROW = Long.MIN_VALUE

/** Runs one line on the connected radio, over whichever way its firmware takes commands. */
@Single
open class RunRadioCommandUseCase(
    private val radioConfigRepository: RadioConfigRepository,
    private val sendMessageUseCase: SendMessageUseCase,
    private val packetRepository: PacketRepository,
    private val nodeRepository: NodeRepository,
    private val uiPrefs: UiPrefs,
    private val radioInterfaceService: RadioInterfaceService,
    private val applicationScope: ApplicationCoroutineScope,
) {
    /**
     * Emits each state of the answer to [line]. A [secret] Meshtacore command travels as a message, so it and its
     * replies are deleted from the history once the collection ends, and those that arrive later as they come, even
     * after the screen is gone.
     */
    open operator fun invoke(firmware: RadioFirmware, line: String, secret: Boolean): Flow<RadioCommandOutcome> =
        when (firmware) {
            RadioFirmware.ZEPHTACORE -> runCli(line)
            RadioFirmware.MESHTACORE -> sendText(line, secret)
        }.catch { error ->
            // Mostly a link that dropped while writing. The line itself may hold a password, so it is not logged.
            Logger.w(error) { "Radio command failed" }
            emit(RadioCommandOutcome.NotSent)
        }

    /** The channel Meshtacore commands are typed on: the Nexus channel when the radio has one, else the primary. */
    open suspend fun commandChannel(): Int {
        val settings = radioConfigRepository.channelSetFlow.first().settings
        return nexusChannelIndex(settings, uiPrefs.nexusChannelName.value).coerceAtLeast(0)
    }

    private fun runCli(line: String) = flow {
        val reply = radioInterfaceService.runRadioCli(line)
        emit(reply?.let(RadioCommandOutcome::Reply) ?: RadioCommandOutcome.NoAnswer)
    }

    private fun sendText(line: String, secret: Boolean) = flow {
        val contact = "${commandChannel()}${NodeAddress.ID_BROADCAST}"
        val sent = sendMessageUseCase(line, contact)
        if (sent !is SendMessageOutcome.Queued) {
            emit(RadioCommandOutcome.NotSent)
            return@flow
        }
        if (secret) forgetLateReplies(contact, sent.packetId)
        var stored = emptyList<Long>()
        var answered = false
        try {
            withTimeoutOrNull<Unit>(window(secret)) {
                exchange(contact, sent.packetId).collect { (uuids, text) ->
                    stored = uuids
                    if (text.isNotEmpty()) {
                        answered = true
                        emit(RadioCommandOutcome.Reply(text))
                    }
                }
            }
            if (!answered) emit(RadioCommandOutcome.NoAnswer)
        } finally {
            if (secret && stored.isNotEmpty()) withContext(NonCancellable) { packetRepository.deleteMessages(stored) }
        }
    }

    private fun window(secret: Boolean): Duration = if (secret) SECRET_REPLY_WINDOW else REPLY_WINDOW

    /**
     * Deletes what belongs to the secret command sent as [packetId] for [SECRET_LATE_WINDOW]. It leaves the rows alone
     * while the card is still showing them.
     */
    private fun forgetLateReplies(contact: String, packetId: Int) {
        val radio = nodeRepository.ourNodeInfo.value?.num
        applicationScope.launch {
            val cardDone = flow {
                emit(false)
                delay(SECRET_REPLY_WINDOW)
                emit(true)
            }
            safeCatching {
                withTimeoutOrNull<Unit>(SECRET_LATE_WINDOW) {
                    secretRows(contact, packetId, radio)
                        .combine(cardDone) { rows, done -> if (done) rows else emptyList() }
                        .collect { if (it.isNotEmpty()) packetRepository.deleteMessages(it) }
                }
            }
                .onFailure { Logger.w(it) { "Could not clear a secret radio command" } }
        }
    }

    /** The stored rows of the secret command sent as [packetId] and of the answers to it. */
    private fun secretRows(contact: String, packetId: Int, radio: Int?): Flow<List<Long>> = flow {
        var command: Message? = null
        var nextCommandAt = Long.MAX_VALUE
        conversation(contact).collect { messages ->
            val stored = messages.firstOrNull { it.packetId == packetId }
            // The card deletes the command when it is done, so it is remembered to tell its answers apart.
            val sent = stored ?: command?.copy(uuid = DELETED_ROW) ?: return@collect
            command = sent
            val next = messages.filter {
                it.packetId != packetId && it.text.startsWith("/") && it.receivedTime >= sent.receivedTime
            }
            nextCommandAt = minOf(nextCommandAt, next.minOfOrNull { it.receivedTime } ?: Long.MAX_VALUE)
            val known = if (stored == null) messages + sent else messages
            // Only what was received: something the user types on this channel minutes later is not an answer.
            val replies =
                radioReplies(known, packetId, radio).filter {
                    it.replyId == packetId || (it.status == MessageStatus.RECEIVED && it.receivedTime < nextCommandAt)
                }
            emit(listOfNotNull(stored?.uuid) + replies.map { it.uuid })
        }
    }

    private fun conversation(contact: String): Flow<List<Message>> = packetRepository.getMessagesFrom(
        contact = contact,
        limit = RECENT_MESSAGES,
        getNode = { userId -> nodeRepository.getNode(userId.orEmpty()) },
    )

    /** The rows of the command sent as [packetId] with its replies, and the text of those replies. */
    private fun exchange(contact: String, packetId: Int): Flow<Pair<List<Long>, String>> = conversation(contact)
        .map { messages ->
            val command = messages.firstOrNull { it.packetId == packetId }
            val replies = radioReplies(messages, packetId, nodeRepository.ourNodeInfo.value?.num)
            (listOfNotNull(command) + replies).map { it.uuid } to replies.joinToString("\n") { it.text }
        }
        .distinctUntilChanged()
}
