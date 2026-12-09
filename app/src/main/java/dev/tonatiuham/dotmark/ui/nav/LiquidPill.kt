package dev.tonatiuham.dotmark.ui.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.tonatiuham.dotmark.ui.theme.GlassTokens
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors

/** The colors of the pill: the neutral `selection` fill and the two ends of the `glass.rim` gradient. */
@Immutable
data class LiquidPillColors(val fill: Color, val rimTop: Color, val rimSide: Color)

/**
 * The pill's colors in the current theme (spec 17 §4.2, ADR-227; UI-SPEC P-8): `selection`, never accent-tinted, with
 * the white `glass.rim` highlight at `rimTopAlpha` on top fading to `rimSideAlpha`.
 */
@Composable
fun liquidPillColors(): LiquidPillColors = LiquidPillColors(
    fill = LocalDotmarkColors.current.selection,
    rimTop = Color.White.copy(alpha = GlassTokens.rimTopAlpha),
    rimSide = Color.White.copy(alpha = GlassTokens.rimSideAlpha),
)

/**
 * Draws the pill (spec 17 §4.1 `LiquidPill`), shared by the capsule and the active "Pantallas" row: a rounded rect at
 * [topLeft] of [size] and [cornerRadius] filled with [fill], then a `glass.rim` stroke of `rimWidth` (1 dp) whose
 * vertical gradient goes from [rimTop] at the top to [rimSide] from the middle down, so it reads as a glass lens. It has
 * no blur and no surface of its own (UI-SPEC P-8): the glass behind it is already blurred. [alpha] fades the whole pill
 * (P-14). It is drawn in the draw phase, so a moving or stretched pill does not recompose and the rim stays 1 dp.
 */
internal fun DrawScope.drawLiquidPill(
    topLeft: Offset,
    size: Size,
    cornerRadius: Float,
    fill: Color,
    rimTop: Color,
    rimSide: Color,
    alpha: Float,
) {
    if (alpha <= 0f || size.width <= 0f || size.height <= 0f) return
    val radius = cornerRadius.coerceAtMost(minOf(size.width, size.height) / 2f)
    drawRoundRect(color = fill, topLeft = topLeft, size = size, cornerRadius = CornerRadius(radius), alpha = alpha)
    val rimWidth = GlassTokens.rimWidth.toPx()
    val half = rimWidth / 2f
    val rim = Brush.verticalGradient(
        0f to rimTop,
        0.5f to rimSide,
        1f to rimSide,
        startY = topLeft.y,
        endY = topLeft.y + size.height,
    )
    drawRoundRect(
        brush = rim,
        topLeft = Offset(topLeft.x + half, topLeft.y + half),
        size = Size(size.width - rimWidth, size.height - rimWidth),
        cornerRadius = CornerRadius((radius - half).coerceAtLeast(0f)),
        alpha = alpha,
        style = Stroke(width = rimWidth),
    )
}
