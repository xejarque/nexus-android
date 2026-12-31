/*
 * Copyright (c) 2026 Meshtastic LLC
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
/*
 * Modified by Jentastic contributors in 2026; the git history has the details.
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
package org.meshtastic.feature.intro

import kotlinx.coroutines.flow.MutableStateFlow
import org.meshtastic.core.model.ObserverSettings
import org.meshtastic.core.model.ObserverState
import org.meshtastic.core.model.RawTunnelPacket
import org.meshtastic.core.repository.MeshCoreObserver
import org.meshtastic.core.testing.FakeUiPrefs
import org.meshtastic.core.ui.theme.MODE_LIGHT
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

/**
 * Bootstrap tests for IntroViewModel.
 *
 * Tests the intro navigation flow logic.
 */
class IntroViewModelTest {

    private class FakeObserver : MeshCoreObserver {
        override val settings = MutableStateFlow(ObserverSettings(enabled = true, host = "broker.example"))
        override val state = MutableStateFlow(ObserverState.WAITING)

        override fun save(settings: ObserverSettings) {
            this.settings.value = settings
        }

        override fun publish(packet: RawTunnelPacket) = Unit
    }

    private val observer = FakeObserver()
    private val uiPrefs = FakeUiPrefs()
    private lateinit var viewModel: IntroViewModel

    @BeforeTest
    fun setUp() {
        viewModel = IntroViewModel(lazyOf(observer), uiPrefs)
    }

    @Test
    fun testDecliningSharingKeepsTheBrokerButTurnsItOff() {
        viewModel.setMeshCoreSharing(false)

        assertFalse(observer.settings.value.enabled)
        assertEquals("broker.example", observer.settings.value.host)
    }

    @Test
    fun testSharingSitsBetweenLocationAndNotifications() {
        assertEquals(MeshCoreSharing, viewModel.getNextKey(Location, allPermissionsGranted = false))
        assertEquals(Notifications, viewModel.getNextKey(MeshCoreSharing, allPermissionsGranted = false))
    }

    @Test
    fun testTheThemeIsAskedRightAfterWelcome() {
        assertEquals(ThemeChoice, viewModel.getNextKey(Welcome, allPermissionsGranted = false))
        assertEquals(Bluetooth, viewModel.getNextKey(ThemeChoice, allPermissionsGranted = false))
    }

    @Test
    fun testBluetoothIsSkippedOnHardwareWithoutIt() {
        val next = viewModel.getNextKey(ThemeChoice, allPermissionsGranted = false, bluetoothSupported = false)
        assertEquals(Location, next)
    }

    @Test
    fun testChoosingAThemeStoresIt() {
        viewModel.setTheme(MODE_LIGHT)

        assertEquals(MODE_LIGHT, uiPrefs.theme.value)
    }

    @Test
    fun testBluetoothNavigatesToLocation() {
        val next = viewModel.getNextKey(Bluetooth, allPermissionsGranted = false)
        assertEquals(Location, next)
    }

    /**
     * On API < 31 the Bluetooth screen asks for ACCESS_FINE_LOCATION itself, so a Location screen after it would ask
     * for the same system permission twice in a row — and a user who declines both is USER_FIXED before reaching the
     * app, with no dialog available again.
     */
    @Test
    fun testBluetoothSkipsLocationWhenItAlreadyAskedForIt() {
        val next = viewModel.getNextKey(Bluetooth, allPermissionsGranted = false, bluetoothRequiresLocation = true)
        assertEquals(MeshCoreSharing, next)
    }

    @Test
    fun testLocationSkipsSharingInABrowser() {
        val next = viewModel.getNextKey(Location, allPermissionsGranted = false, meshCoreSharingAvailable = false)
        assertEquals(Notifications, next)
    }

    @Test
    fun testNotificationsWithPermissionNavigatesToCriticalAlerts() {
        val next = viewModel.getNextKey(Notifications, allPermissionsGranted = true)
        assertEquals(CriticalAlerts, next)
    }

    @Test
    fun testNotificationsWithoutPermissionNavigatesToNull() {
        val next = viewModel.getNextKey(Notifications, allPermissionsGranted = false)
        assertNull(next, "Notifications should navigate to null when permissions not granted")
    }

    @Test
    fun testCriticalAlertsIsTerminal() {
        val next = viewModel.getNextKey(CriticalAlerts, allPermissionsGranted = true)
        assertNull(next, "CriticalAlerts should not navigate further")
    }
}
