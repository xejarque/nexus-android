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
package org.meshtastic.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import org.jetbrains.compose.resources.StringResource
import org.meshtastic.core.repository.DEFAULT_THEME
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.mc_style_aurora
import org.meshtastic.core.resources.mc_style_ember
import org.meshtastic.core.resources.mc_style_glacier
import org.meshtastic.core.resources.mc_style_kiekr
import org.meshtastic.core.resources.mc_style_kiekr_minimal
import org.meshtastic.core.resources.mc_style_minimal
import org.meshtastic.core.resources.mc_style_orchid

private const val AURORA_MODE = 101
private val AuroraBase = Color(0xFF080F20)
private val AuroraPanel = Color(0xFF192945)
private val AuroraPrimary = Color(0xFF50F1D2)
private val AuroraSecondary = Color(0xFFB4A1FF)
private val AuroraTertiary = Color(0xFF75D6FF)
private const val KIEKR_MODE = 102
private val KiekrBase = Color(0xFF0F0F11)
private val KiekrPanel = Color(0xFF26262B)
private val KiekrPrimary = Color(0xFF30D158)
private val KiekrSecondary = Color(0xFF9CE782)
private val KiekrTertiary = Color(0xFFFFCC54)
private const val EMBER_MODE = 103
private val EmberBase = Color(0xFF1E1013)
private val EmberPanel = Color(0xFF392028)
private val EmberPrimary = Color(0xFFFFAB69)
private val EmberSecondary = Color(0xFFFF8196)
private val EmberTertiary = Color(0xFFFFDB83)
private const val ORCHID_MODE = 104
private val OrchidBase = Color(0xFF140F25)
private val OrchidPanel = Color(0xFF302343)
private val OrchidPrimary = Color(0xFFE1A6FF)
private val OrchidSecondary = Color(0xFF83DBFF)
private val OrchidTertiary = Color(0xFFFFA1C4)
private const val GLACIER_MODE = 105
private val GlacierBase = Color(0xFFF4FAFF)
private val GlacierPanel = Color(0xFFDFEDF8)
private val GlacierPrimary = Color(0xFF005AA4)
private val GlacierSecondary = Color(0xFF006B6B)
private val GlacierTertiary = Color(0xFF6744AA)
private const val KIEKR_MINIMAL_MODE = 107
private val MinimalBase = Color(0xFF0F0F10)
private val MinimalPanel = Color(0xFF26262A)
private val MinimalPrimary = Color(0xFF8AB4F8)
private val MinimalSecondary = Color(0xFFB9A3E3)
private val MinimalTertiary = Color(0xFF7FC4A8)

/** Stored IDs are independent of display order. Standard Android night modes use the host's original scheme. */
enum class MeshStyle(
    val mode: Int,
    val label: StringResource,
    val dark: Boolean,
    val colors: ColorScheme,
    /** Lays chats out plainly: only the text sits in a bubble, its sender above and the radio data below. */
    val minimal: Boolean = false,
) {
    Minimal(
        DEFAULT_THEME,
        Res.string.mc_style_minimal,
        true,
        palette(MinimalBase, MinimalPanel, MinimalPrimary, MinimalSecondary, MinimalTertiary),
        minimal = true,
    ),
    Aurora(
        AURORA_MODE,
        Res.string.mc_style_aurora,
        true,
        palette(AuroraBase, AuroraPanel, AuroraPrimary, AuroraSecondary, AuroraTertiary),
    ),
    Kiekr(
        KIEKR_MODE,
        Res.string.mc_style_kiekr,
        true,
        palette(KiekrBase, KiekrPanel, KiekrPrimary, KiekrSecondary, KiekrTertiary),
    ),
    KiekrMinimal(
        KIEKR_MINIMAL_MODE,
        Res.string.mc_style_kiekr_minimal,
        true,
        Kiekr.colors,
        minimal = true,
    ),
    Ember(
        EMBER_MODE,
        Res.string.mc_style_ember,
        true,
        palette(EmberBase, EmberPanel, EmberPrimary, EmberSecondary, EmberTertiary),
    ),
    Orchid(
        ORCHID_MODE,
        Res.string.mc_style_orchid,
        true,
        palette(OrchidBase, OrchidPanel, OrchidPrimary, OrchidSecondary, OrchidTertiary),
    ),
    Glacier(
        GLACIER_MODE,
        Res.string.mc_style_glacier,
        false,
        palette(GlacierBase, GlacierPanel, GlacierPrimary, GlacierSecondary, GlacierTertiary, false),
    ),
    ;

    companion object {
        fun forMode(mode: Int?): MeshStyle? = entries.firstOrNull { it.mode == mode }
    }
}

@Suppress("CompositionLocalAllowlist")
val LocalMeshThemeMode = staticCompositionLocalOf<Int?> { null }

@Composable
internal fun ProvideMeshStyle(mode: Int?, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalMeshThemeMode provides mode, content = content)
}

private const val TONAL = 0.21f
private const val MUTED = 0.26f
private const val LOW = 0.45f
private const val MID = 0.72f
private const val HIGH = 0.06f
private const val BRIGHT = 0.12f
private const val OUTLINE = 0.52f

private fun palette(
    base: Color,
    panel: Color,
    accent: Color,
    secondary: Color,
    tertiary: Color,
    dark: Boolean = true,
): ColorScheme {
    val ink = if (dark) Color.White else Color.Black
    val onAccent = if (dark) Color.Black else Color.White
    val scheme = if (dark) darkColorScheme() else lightColorScheme()
    val soft = lerp(ink, panel, MUTED)
    val high = lerp(panel, ink, HIGH)
    val bright = lerp(panel, ink, BRIGHT)
    return scheme.copy(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = lerp(panel, accent, TONAL),
        onPrimaryContainer = ink,
        secondary = secondary,
        onSecondary = onAccent,
        secondaryContainer = lerp(panel, secondary, TONAL),
        onSecondaryContainer = ink,
        tertiary = tertiary,
        onTertiary = onAccent,
        tertiaryContainer = lerp(panel, tertiary, TONAL),
        onTertiaryContainer = ink,
        background = base,
        onBackground = ink,
        surface = base,
        onSurface = ink,
        surfaceTint = accent,
        surfaceVariant = panel,
        onSurfaceVariant = soft,
        surfaceContainerLowest = base,
        surfaceContainerLow = lerp(base, panel, LOW),
        surfaceContainer = lerp(base, panel, MID),
        surfaceContainerHigh = panel,
        surfaceContainerHighest = high,
        surfaceDim = if (dark) base else bright,
        surfaceBright = if (dark) bright else Color.White,
        outline = lerp(panel, ink, OUTLINE),
        outlineVariant = bright,
        inverseSurface = ink,
        inverseOnSurface = base,
        inversePrimary = lerp(accent, base, MID),
    )
}
