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
package org.meshtastic.feature.node.radiocommand

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import org.meshtastic.core.model.ConnectionState
import org.meshtastic.core.model.isMeshCoreCompanionVersion
import org.meshtastic.core.model.radiocommand.RadioCommand
import org.meshtastic.core.model.radiocommand.RadioCommandCategory
import org.meshtastic.core.model.radiocommand.RadioFirmware
import org.meshtastic.core.model.radiocommand.isFailureReply
import org.meshtastic.core.model.radiocommand.readbackValue
import org.meshtastic.core.repository.NodeRepository
import org.meshtastic.core.repository.RadioConfigRepository
import org.meshtastic.core.repository.ServiceRepository
import org.meshtastic.core.ui.viewmodel.stateInWhileSubscribed
import org.meshtastic.feature.node.domain.usecase.RadioCommandOutcome
import org.meshtastic.feature.node.domain.usecase.RunRadioCommandUseCase

/** The radio the commands would run on. */
data class RadioTarget(
    val connected: Boolean = false,
    val firmware: RadioFirmware = RadioFirmware.MESHTACORE,
    /** Name of the channel Meshtacore commands are typed on; blank for an unnamed primary. */
    val channelName: String = "",
)

/** Where a command that was run stands. */
data class RadioCommandResult(val waiting: Boolean = false, val reply: String? = null, val notSent: Boolean = false) {
    val noAnswer: Boolean
        get() = !waiting && !notSent && reply == null

    val failed: Boolean
        get() = notSent || reply?.let(::isFailureReply) == true
}

@KoinViewModel
class RadioCommandsViewModel(
    private val runRadioCommand: RunRadioCommandUseCase,
    nodeRepository: NodeRepository,
    serviceRepository: ServiceRepository,
    radioConfigRepository: RadioConfigRepository,
) : ViewModel() {

    val target: StateFlow<RadioTarget> =
        combine(
            serviceRepository.connectionState,
            nodeRepository.myNodeInfo.map { it?.firmwareVersion },
            radioConfigRepository.channelSetFlow,
        ) { connection, version, channels ->
            val index = runRadioCommand.commandChannel()
            RadioTarget(
                connected = connection == ConnectionState.Connected,
                firmware =
                if (version.isMeshCoreCompanionVersion()) {
                    RadioFirmware.ZEPHTACORE
                } else {
                    RadioFirmware.MESHTACORE
                },
                channelName = channels.settings.getOrNull(index)?.name.orEmpty(),
            )
        }
            .stateInWhileSubscribed(initialValue = RadioTarget())

    private val _results = MutableStateFlow<Map<String, RadioCommandResult>>(emptyMap())
    val results: StateFlow<Map<String, RadioCommandResult>> = _results.asStateFlow()

    private val _currentValues = MutableStateFlow<Map<String, String>>(emptyMap())

    /** The values the radio reported, by command id. */
    val currentValues: StateFlow<Map<String, String>> = _currentValues.asStateFlow()

    private val _meshtacoreConfirmed = MutableStateFlow(false)

    /** True once the user said, or a reply showed, that the radio keeps Meshtacore commands to itself. */
    val meshtacoreConfirmed: StateFlow<Boolean> = _meshtacoreConfirmed.asStateFlow()

    private val jobs = mutableMapOf<String, Job>()

    init {
        // Everything known here is about one radio. Carried over, another one would be sent keys as plain channel text.
        viewModelScope.launch {
            nodeRepository.myNodeInfo.mapNotNull { it?.myNodeNum }.distinctUntilChanged().collect { forgetRadio() }
        }
    }

    private fun forgetRadio() {
        jobs.values.forEach { it.cancel() }
        jobs.clear()
        _meshtacoreConfirmed.value = false
        _currentValues.value = emptyMap()
        _results.value = emptyMap()
    }

    fun confirmMeshtacore() {
        _meshtacoreConfirmed.value = true
    }

    fun run(command: RadioCommand, line: String) {
        jobs.remove(command.id)?.cancel()
        setResult(command.id, RadioCommandResult(waiting = true))
        jobs[command.id] = viewModelScope.launch {
            runRadioCommand(command.category.firmware, line, command.secret).collect { outcome ->
                setResult(command.id, outcome.toResult())
                noteFirmware(outcome)
            }
            if (command.readback != null && command.params.isNotEmpty()) refreshAfterChange(command)
        }
    }

    /** Asks the radio for the current value of [command]. */
    fun read(command: RadioCommand) {
        val line = command.readbackLine() ?: return
        jobs.remove(command.id)?.cancel()
        jobs[command.id] = viewModelScope.launch { readInto(command, line) }
    }

    /**
     * Reads every current value of a ZephtaCore menu, one after another. Meshtacore is left to the user, since every
     * question there is a message in a conversation.
     */
    fun readAll(category: RadioCommandCategory, commands: List<RadioCommand>) {
        if (category.firmware != RadioFirmware.ZEPHTACORE) return
        jobs.remove(category.name)?.cancel()
        jobs[category.name] = viewModelScope.launch {
            commands
                .filter { it.category == category && !it.secret && it.id !in _currentValues.value }
                .forEach { command -> command.readbackLine()?.let { readInto(command, it) } }
        }
    }

    private suspend fun refreshAfterChange(command: RadioCommand) {
        if (command.category.firmware != RadioFirmware.ZEPHTACORE || command.secret) return
        command.readbackLine()?.let { readInto(command, it) }
    }

    private suspend fun readInto(command: RadioCommand, line: String) {
        runRadioCommand(command.category.firmware, line, command.secret).collect { outcome ->
            noteFirmware(outcome)
            val reply = (outcome as? RadioCommandOutcome.Reply)?.text ?: return@collect
            if (!isFailureReply(reply)) _currentValues.update { it + (command.id to readbackValue(reply)) }
        }
    }

    private fun noteFirmware(outcome: RadioCommandOutcome) {
        val reply = (outcome as? RadioCommandOutcome.Reply)?.text.orEmpty()
        if (reply.contains(MESHTACORE_SIGNATURE)) confirmMeshtacore()
    }

    private fun setResult(id: String, result: RadioCommandResult) = _results.update { it + (id to result) }

    private fun RadioCommandOutcome.toResult() = when (this) {
        is RadioCommandOutcome.Reply -> RadioCommandResult(reply = text)
        RadioCommandOutcome.NotSent -> RadioCommandResult(notSent = true)
        RadioCommandOutcome.NoAnswer -> RadioCommandResult()
    }

    private companion object {
        const val MESHTACORE_SIGNATURE = "MESHTACORE"
    }
}
