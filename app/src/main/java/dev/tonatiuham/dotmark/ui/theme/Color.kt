package dev.tonatiuham.dotmark.ui.theme

import androidx.compose.ui.graphics.Color
import dev.tonatiuham.dotmark.domain.settings.Accent

// RED skeleton: compiles, asserts nothing true.
data class DotmarkColors(
    val isDark: Boolean,
    val background: Color,
    val backgroundSecondary: Color,
    val surface: Color,
    val overlay: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textDim: Color,
    val accent: Color,
    val onAccent: Color,
    val stateDone: Color,
    val stateMigrated: Color,
    val stateCancelled: Color,
    val stateUnknown: Color,
    val warning: Color,
    val error: Color,
    val selection: Color,
    val glassUnderlay: Color,
)

fun Accent.color(): Color = Color.Black

fun dotmarkColors(dark: Boolean, accent: Accent): DotmarkColors {
    val k = Color.Black
    return DotmarkColors(dark, k, k, k, k, k, k, k, k, k, k, k, k, k, k, k, k, k)
}
