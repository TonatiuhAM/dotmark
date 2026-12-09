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

/** `glass.*` tokens of spec 01 section 3.1 (ADR-103). */
object GlassTokens {
    val blurRail: Dp = 12.dp
    val blurSheet: Dp = 28.dp
    const val tintDarkAlpha: Float = 0.72f
    const val tintLightAlpha: Float = 0.80f
    const val noise: Float = 0f
    const val rimTopAlpha: Float = 0.35f
    const val rimSideAlpha: Float = 0.10f
    val rimWidth: Dp = 1.dp

    /** RED stubs of plan 05.1-04: the values are set in the GREEN commit. */
    const val shadowAlphaDark: Float = 0f
    const val shadowAlphaLight: Float = 0f
    val shadowElevation: Dp = 0.dp
}
