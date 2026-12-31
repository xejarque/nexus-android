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

import androidx.lifecycle.ViewModel
import androidx.navigation3.runtime.NavKey
import org.koin.core.annotation.KoinViewModel
import org.meshtastic.core.repository.MeshCoreObserver
import org.meshtastic.core.repository.UiPrefs

/** ViewModel for the app introduction flow. */
@KoinViewModel
class IntroViewModel(private val observer: Lazy<MeshCoreObserver>, private val uiPrefs: UiPrefs) : ViewModel() {

    /** Applies the theme picked on the theme page, at once. */
    fun setTheme(mode: Int) {
        uiPrefs.setTheme(mode)
    }

    /** Stores what the user answered on the sharing page. */
    fun setMeshCoreSharing(enabled: Boolean) {
        val meshCoreObserver = observer.value
        meshCoreObserver.save(meshCoreObserver.settings.value.copy(enabled = enabled))
    }

    /**
     * Determines the next navigation key based on the current key and the state of permissions. The flow hierarchy is:
     * Theme -> Core Connection -> Shared Location -> MeshCore sharing -> Notifications -> Done.
     *
     * @param bluetoothRequiresLocation true on API < 31, where BLE scanning is gated by ACCESS_FINE_LOCATION rather
     *   than the Android 12 "Nearby devices" permissions. There the Bluetooth screen has *already asked for the
     *   location permission*, so following it with a Location screen asks the user for the same system permission twice
     *   in a row — and a user who declines both has spent both of Android's allowed denials before ever seeing the app,
     *   landing on USER_FIXED with no dialog available again. The Bluetooth screen covers both uses on those releases,
     *   so the second ask is dropped rather than duplicated.
     * @param bluetoothSupported false on hardware with no Bluetooth LE, where the Bluetooth screen is skipped.
     * @param criticalAlertsConfigurable false where no notification channel can override Do Not Disturb, as in a
     *   browser, where the critical-alerts screen is skipped.
     * @param meshCoreSharingAvailable false in a browser, which has no observer to turn on.
     */
    fun getNextKey(
        currentKey: NavKey,
        allPermissionsGranted: Boolean,
        bluetoothRequiresLocation: Boolean = false,
        bluetoothSupported: Boolean = true,
        criticalAlertsConfigurable: Boolean = true,
        meshCoreSharingAvailable: Boolean = true,
    ): NavKey? {
        val afterLocation = if (meshCoreSharingAvailable) MeshCoreSharing else Notifications
        return when (currentKey) {
            is Welcome -> ThemeChoice
            is ThemeChoice -> if (bluetoothSupported) Bluetooth else Location
            is Bluetooth -> if (bluetoothRequiresLocation) afterLocation else Location
            is Location -> afterLocation
            is MeshCoreSharing -> Notifications
            is Notifications -> if (allPermissionsGranted && criticalAlertsConfigurable) CriticalAlerts else null
            is CriticalAlerts -> null
            else -> null
        }
    }
}
