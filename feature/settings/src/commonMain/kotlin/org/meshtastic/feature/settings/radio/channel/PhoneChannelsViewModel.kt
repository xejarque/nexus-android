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
package org.meshtastic.feature.settings.radio.channel

import androidx.lifecycle.ViewModel
import org.jetbrains.compose.resources.StringResource
import org.koin.core.annotation.KoinViewModel
import org.meshtastic.core.model.MeshProfile
import org.meshtastic.core.repository.PhoneChannelRadioCommand
import org.meshtastic.core.repository.PhoneChannelRepository
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.UiText
import org.meshtastic.core.resources.phone_channels_add_failed
import org.meshtastic.core.resources.phone_channels_command_sent
import org.meshtastic.core.resources.phone_channels_no_nexus_channel
import org.meshtastic.core.ui.util.SnackbarManager
import org.meshtastic.core.ui.viewmodel.safeLaunch

/** The channels kept on the phone, as the channel screen manages them. */
@KoinViewModel
class PhoneChannelsViewModel(
    private val repository: PhoneChannelRepository,
    private val snackbarManager: SnackbarManager,
) : ViewModel() {
    val state = repository.state

    internal fun add(channels: List<NewPhoneChannel>) = safeLaunch(tag = "addPhoneChannels") {
        val added = channels.count { channel ->
            if (channel.profile == MeshProfile.MESHCORE) {
                repository.addMeshCore(channel.name, channel.keyHex)
            } else {
                repository.addMeshtastic(channel.name, channel.keyHex)
            }
        }
        if (added == 0) report(Res.string.phone_channels_add_failed)
    }

    fun remove(number: Int) = safeLaunch(tag = "removePhoneChannel") { repository.remove(number) }

    fun run(command: PhoneChannelRadioCommand) = safeLaunch(tag = "phoneChannelCommand") {
        val message =
            if (repository.command(command)) {
                Res.string.phone_channels_command_sent
            } else {
                Res.string.phone_channels_no_nexus_channel
            }
        report(message)
    }

    private suspend fun report(message: StringResource) =
        snackbarManager.showSnackbar(message = UiText.Resource(message).resolve())
}
