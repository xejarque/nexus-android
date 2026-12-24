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
package org.meshtastic.core.ui.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.navigation.TopLevelDestination

/** Material's 8 dp between the items of a bottom bar, and some room so labels do not touch the screen's edge. */
private val ItemGap = 14.dp

/** Below this the text is too small to read, so a label is cut instead. */
private const val MIN_SCALE = 0.7f

/** The label style of the tabs: fitted to the width in a bottom bar, the theme's own in a rail. */
@Composable
internal fun navigationLabelStyle(layoutType: NavigationSuiteType, destinations: List<TopLevelDestination>): TextStyle =
    if (layoutType == NavigationSuiteType.NavigationBar) {
        navigationBarLabelStyle(destinations.map { stringResource(it.shortLabel) })
    } else {
        MaterialTheme.typography.labelSmall
    }

/** One text size for every tab of a bottom bar: the largest, up to the theme's own, at which all [labels] fit. */
@Composable
internal fun navigationBarLabelStyle(labels: List<String>): TextStyle {
    val style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp)
    val measurer = rememberTextMeasurer()
    val barWidth = LocalWindowInfo.current.containerSize.width
    val gap = with(LocalDensity.current) { ItemGap.toPx() }
    return remember(labels, style, measurer, barWidth, gap) {
        val widest = labels.maxOfOrNull { measurer.measure(it, style, maxLines = 1).size.width } ?: 0
        val scale = navigationLabelScale(widest, (barWidth / labels.size.coerceAtLeast(1)) - gap)
        style.copy(fontSize = style.fontSize * scale)
    }
}

/** How much to shrink a label [widest] pixels wide to fit [available], never growing it. */
internal fun navigationLabelScale(widest: Int, available: Float): Float =
    if (widest <= available) 1f else (available / widest).coerceIn(MIN_SCALE, 1f)
