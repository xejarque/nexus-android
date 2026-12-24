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
package org.meshtastic.feature.messaging.component

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import org.meshtastic.core.model.Message
import org.meshtastic.core.model.MessageStatus
import org.meshtastic.core.model.effectiveLongName
import org.meshtastic.core.ui.component.preview.NodePreviewParameterProvider
import org.meshtastic.core.ui.theme.AppTheme
import org.meshtastic.core.ui.theme.MeshStyle
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class MinimalMessageTest {
    @Test
    fun senderTextAndRadioDataAreStackedAndTheSenderOpensTheNode() = runComposeUiTest {
        val node = NodePreviewParameterProvider().minnieMouse
        val message =
            Message(
                text = "Hello",
                time = "10:00",
                fromLocal = false,
                status = MessageStatus.RECEIVED,
                snr = 2.5f,
                rssi = -90,
                hopsAway = 0,
                uuid = 1L,
                receivedTime = 1L,
                node = node,
                read = false,
                routingError = 0,
                packetId = 1234,
                emojis = listOf(),
                replyId = null,
                viaMqtt = false,
            )
        var opened = false
        setContent {
            AppTheme(themeMode = MeshStyle.Minimal.mode) {
                MessageItem(
                    message = message,
                    node = node,
                    ourNode = node.copy(num = node.num + 1),
                    selected = false,
                    onClickChip = { opened = true },
                )
            }
        }
        val name = onNodeWithText(node.effectiveLongName, useUnmergedTree = true)
        val text = onNodeWithText("Hello", useUnmergedTree = true).getBoundsInRoot()
        val signal = onNodeWithText("RSSI", substring = true, useUnmergedTree = true).getBoundsInRoot()
        assertTrue(name.getBoundsInRoot().bottom <= text.top)
        assertTrue(text.bottom < signal.top)
        name.performClick()
        assertTrue(opened)
    }
}
