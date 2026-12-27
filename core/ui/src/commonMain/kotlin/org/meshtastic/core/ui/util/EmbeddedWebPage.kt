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
package org.meshtastic.core.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Whether [EmbeddedWebPage] shows anything here; where it does not, open the address in the browser. */
expect val isEmbeddedWebSupported: Boolean

/**
 * The HTTPS page at [url] inside the app, with scripts on and no way to leave its host. Once the element matching the
 * CSS selector [clickOnLoad] appears it is clicked, for views a page only offers behind a button.
 */
@Composable expect fun EmbeddedWebPage(url: String, clickOnLoad: String?, modifier: Modifier = Modifier)
