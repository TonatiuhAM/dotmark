package dev.tonatiuham.dotmark.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** `space.*` tokens of spec 01 section 6 (ADR-104), a 4 dp grid. */
object Spacing {
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 32.dp
}

/** `radius.*` tokens of spec 01 section 6 (ADR-104). `radius.pill` is half the control height, computed where used. */
object Radii {
    val chip: Dp = 8.dp
    val row: Dp = 12.dp
    val surface: Dp = 16.dp
    val sheet: Dp = 28.dp
}

/** `glass.*` tokens of spec 01 section 3.1 (ADR-103, ADR-229). */
object GlassTokens {
    val blurRail: Dp = 12.dp
    val blurSheet: Dp = 28.dp
    const val tintDarkAlpha: Float = 0.72f
    const val tintLightAlpha: Float = 0.80f
    const val noise: Float = 0f
    const val rimTopAlpha: Float = 0.35f
    const val rimSideAlpha: Float = 0.10f
    val rimWidth: Dp = 1.dp

    /**
     * `glass.shadow` (ADR-229, "Por medir"): these three are its starting value (UI-SPEC P-9), a diffuse black shadow
     * at alpha 0,25 in the dark theme and 0,12 in the light one, with an 8 dp radius. The value is picked on the Fold
     * (plan 05.1-13) among 4, 8 and 12 dp at these alphas; the pick replaces [shadowElevation] here and is written to
     * spec 01 section 3.1 and ADR-229.
     */
    const val shadowAlphaDark: Float = 0.25f
    const val shadowAlphaLight: Float = 0.12f
    val shadowElevation: Dp = 8.dp
}
