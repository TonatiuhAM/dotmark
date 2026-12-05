package dev.tonatiuham.dotmark.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import dev.tonatiuham.dotmark.domain.settings.Accent
import dev.tonatiuham.dotmark.domain.settings.ThemeMode

/** The active semantic roles; read it instead of `MaterialTheme.colorScheme` for the spec 01 roles. */
val LocalDotmarkColors = staticCompositionLocalOf { dotmarkColors(dark = true, accent = Accent.MAUVE) }

private val DotmarkShapes = Shapes(
    extraSmall = RoundedCornerShape(Radii.chip),
    small = RoundedCornerShape(Radii.chip),
    medium = RoundedCornerShape(Radii.row),
    large = RoundedCornerShape(Radii.surface),
    extraLarge = RoundedCornerShape(Radii.sheet),
)

/**
 * Light, dark or automatic (system) theme with a configurable accent (spec 01 section 4, SET-01). Dynamic color is
 * off: the palette is the fixed Catppuccin of the spec.
 */
@Composable
fun DotmarkTheme(
    themeMode: ThemeMode = ThemeMode.AUTOMATIC,
    accent: Accent = Accent.MAUVE,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.AUTOMATIC -> isSystemInDarkTheme()
    }
    val roles = remember(dark, accent) { dotmarkColors(dark, accent) }
    val scheme = remember(roles) { roles.toColorScheme() }
    CompositionLocalProvider(LocalDotmarkColors provides roles) {
        MaterialTheme(
            colorScheme = scheme,
            typography = DotmarkTypography,
            shapes = DotmarkShapes,
            content = content,
        )
    }
}

/**
 * Material roles derived from the spec roles so stock components (Switch, SegmentedButton, TimePicker) draw with the
 * palette and never with a Material default color. Primary is the accent; containers use the neutral surface.
 */
private fun DotmarkColors.toColorScheme(): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accent,
        onPrimaryContainer = onAccent,
        secondary = accent,
        onSecondary = onAccent,
        secondaryContainer = surface,
        onSecondaryContainer = textPrimary,
        tertiary = accent,
        onTertiary = onAccent,
        tertiaryContainer = surface,
        onTertiaryContainer = textPrimary,
        background = background,
        onBackground = textPrimary,
        surface = surface,
        onSurface = textPrimary,
        surfaceVariant = surface,
        onSurfaceVariant = textSecondary,
        surfaceTint = Color.Transparent,
        surfaceDim = backgroundSecondary,
        surfaceBright = surface,
        surfaceContainerLowest = backgroundSecondary,
        surfaceContainerLow = backgroundSecondary,
        surfaceContainer = surface,
        surfaceContainerHigh = surface,
        surfaceContainerHighest = surface,
        error = error,
        onError = onAccent,
        errorContainer = error,
        onErrorContainer = onAccent,
        outline = overlay,
        outlineVariant = overlay,
        scrim = Color.Black,
    )
}
