package dev.tonatiuham.dotmark.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import dev.tonatiuham.dotmark.domain.settings.Accent

// Catppuccin Mocha neutrals (spec 01 section 4.1).
private val MochaText = Color(0xFFCDD6F4)
private val MochaSubtext0 = Color(0xFFA6ADC8)
private val MochaOverlay2 = Color(0xFF9399B2)
private val MochaOverlay1 = Color(0xFF7F849C)
private val MochaOverlay0 = Color(0xFF6C7086)
private val MochaSurface1 = Color(0xFF45475A)
private val MochaSurface0 = Color(0xFF313244)
private val MochaBase = Color(0xFF1E1E2E)
private val MochaMantle = Color(0xFF181825)

// Mocha accents used as state fills (the same fill in both themes).
private val MochaGreen = Color(0xFFA6E3A1)
private val MochaBlue = Color(0xFF89B4FA)
private val MochaMaroon = Color(0xFFEBA0AC)
private val MochaYellow = Color(0xFFF9E2AF)
private val MochaRed = Color(0xFFF38BA8)

// Latte neutrals of the light theme (spec 01 section 4.3). Surface0, Overlay0 and Overlay2 are not listed by the
// spec; they are the UI-SPEC defaults accepted in Q4.
private val LatteBase = Color(0xFFEFF1F5)
private val LatteMantle = Color(0xFFE6E9EF)
private val LatteSurface0 = Color(0xFFCCD0DA)
private val LatteText = Color(0xFF4C4F69)
private val LatteSubtext0 = Color(0xFF6C6F85)
private val LatteOverlay0 = Color(0xFF9CA0B0)
private val LatteOverlay1 = Color(0xFF8C8FA1)
private val LatteOverlay2 = Color(0xFF7C7F93)

/** `selection` is Overlay2 at 25 %, inside the 20 to 30 % range of spec 01 section 4.2. */
private const val SELECTION_ALPHA = 0.25f

/** The accent as an opaque Compose color. */
fun Accent.color(): Color = Color(0xFF000000 or rgb)

/** The one of the palette's dark (Base) and light (Text) that is easier to read on [fill], which is opaque (spec 01 section 7.2). */
fun inkOn(fill: Color): Color = listOf(MochaBase, MochaText).maxBy { contrast(it, fill) }

/** The contrast ratio of two opaque colors, from 1 to 21 (WCAG). */
internal fun contrast(a: Color, b: Color): Float {
    val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
    return (light + 0.05f) / (dark + 0.05f)
}

/**
 * Semantic color roles of spec 01 section 4.2 (dark) and 4.3 (light). [glassUnderlay] is the opaque color under the
 * glass tint: Surface0 in dark and Latte Base in light (section 3.1). [tonal] is the colour of the action buttons of the
 * panel, over that (section 7.2, ADR-242 (d)).
 */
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
    val tonal: Color,
)

fun dotmarkColors(dark: Boolean, accent: Accent): DotmarkColors =
    if (dark) {
        DotmarkColors(
            isDark = true,
            background = MochaBase,
            backgroundSecondary = MochaMantle,
            surface = MochaSurface0,
            overlay = MochaOverlay0,
            textPrimary = MochaText,
            textSecondary = MochaSubtext0,
            textDim = MochaOverlay1,
            accent = accent.color(),
            onAccent = MochaBase,
            stateDone = MochaGreen,
            stateMigrated = MochaBlue,
            stateCancelled = MochaMaroon,
            stateUnknown = MochaOverlay1,
            warning = MochaYellow,
            error = MochaRed,
            selection = MochaOverlay2.copy(alpha = SELECTION_ALPHA),
            glassUnderlay = MochaSurface0,
            tonal = MochaSurface1,
        )
    } else {
        DotmarkColors(
            isDark = false,
            background = LatteBase,
            backgroundSecondary = LatteMantle,
            surface = LatteSurface0,
            overlay = LatteOverlay0,
            textPrimary = LatteText,
            textSecondary = LatteSubtext0,
            textDim = LatteOverlay1,
            accent = accent.color(),
            onAccent = MochaBase,
            stateDone = MochaGreen,
            stateMigrated = MochaBlue,
            stateCancelled = MochaMaroon,
            stateUnknown = LatteOverlay1,
            warning = MochaYellow,
            error = MochaRed,
            selection = LatteOverlay2.copy(alpha = SELECTION_ALPHA),
            glassUnderlay = LatteBase,
            tonal = Color.White,
        )
    }
