package dev.tonatiuham.dotmark.ui.layout

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.ui.glass.GlassLevel
import dev.tonatiuham.dotmark.ui.glass.GlassSurface
import dev.tonatiuham.dotmark.ui.motion.PressFeedback
import dev.tonatiuham.dotmark.ui.motion.rememberPressFeedback
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing
import kotlin.math.cos
import kotlin.math.sin

/** Touch target of every rail button (spec 01 section 6). */
internal val RailButtonSize = 48.dp

/** Height of the rail: its one 48 dp button ("Pantallas") plus the `space.sm` padding above and below it. */
internal val ActionRailHeight = RailButtonSize + Spacing.sm * 2

/** Visible size and stroke of the icons drawn in this file and in `AddButton`. */
internal val IconSize = 24.dp
internal val IconStroke = 2.dp

internal const val DESCRIPTION_SCREENS = "Pantallas"

/** The name of the filter control: the one-pane circle (spec 17 §3.2, answer 14 b; the rail button was named Filtrar). */
internal const val DESCRIPTION_FILTER = "Filtros"
internal const val DESCRIPTION_SETTINGS = "Configuración"

/** The state of the Filtros control while a filter is active: what the accent dot says to TalkBack (spec 09 section 3.3). */
internal const val STATE_FILTER_ACTIVE = "Filtro activo"

/**
 * The vertical glass rail of the closed fold (spec 14 section 3.1), reduced to its "Pantallas" button: Filtros and
 * Configuración are the glass circles of the frame since 05.1-07 (spec 17 §3.2), and the section capsule of 05.1-08
 * replaces this rail. The 48 dp pill button sits inside one `glass.blur.rail` surface; a press scales it to `press.scale`
 * and brightens the rail (`press.brighten`).
 */
@Composable
fun ActionRail(
    onScreens: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val screensSource = remember { MutableInteractionSource() }
    val screensPress = rememberPressFeedback(screensSource)
    GlassSurface(
        level = GlassLevel.RAIL,
        shape = RoundedCornerShape(Radii.surface),
        modifier = modifier,
        brighten = screensPress.brighten,
    ) {
        Column(Modifier.padding(Spacing.sm)) {
            RailButton(DESCRIPTION_SCREENS, screensSource, screensPress, onScreens, icon = DrawScope::drawMenuIcon)
        }
    }
}

@Composable
private fun RailButton(
    description: String,
    interactionSource: MutableInteractionSource,
    press: PressFeedback,
    onClick: () -> Unit,
    icon: DrawScope.(Color, Float) -> Unit,
) {
    val colors = LocalDotmarkColors.current
    Box(
        modifier = Modifier
            .size(RailButtonSize)
            .graphicsLayer {
                scaleX = press.scale
                scaleY = press.scale
            }
            .semantics { contentDescription = description }
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(IconSize)) { icon(colors.textPrimary, IconStroke.toPx()) }
    }
}

// Icons: menu, filter_list, settings and add of Material Symbols, drawn in the project (no icon dependency).

private fun DrawScope.line(color: Color, strokeWidth: Float, x0: Float, y0: Float, x1: Float, y1: Float) {
    drawLine(color, Offset(size.width * x0, size.height * y0), Offset(size.width * x1, size.height * y1), strokeWidth, StrokeCap.Round)
}

internal fun DrawScope.drawMenuIcon(color: Color, strokeWidth: Float) {
    line(color, strokeWidth, 0.17f, 0.25f, 0.83f, 0.25f)
    line(color, strokeWidth, 0.17f, 0.50f, 0.83f, 0.50f)
    line(color, strokeWidth, 0.17f, 0.75f, 0.83f, 0.75f)
}

internal fun DrawScope.drawFilterListIcon(color: Color, strokeWidth: Float) {
    line(color, strokeWidth, 0.12f, 0.28f, 0.88f, 0.28f)
    line(color, strokeWidth, 0.28f, 0.50f, 0.72f, 0.50f)
    line(color, strokeWidth, 0.42f, 0.72f, 0.58f, 0.72f)
}

internal fun DrawScope.drawSettingsIcon(color: Color, strokeWidth: Float) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val ring = size.width * 0.28f
    val teeth = size.width * 0.42f
    drawCircle(color, radius = ring, center = center, style = Stroke(strokeWidth))
    drawCircle(color, radius = size.width * 0.10f, center = center, style = Stroke(strokeWidth))
    for (i in 0 until 8) {
        val angle = Math.toRadians(i * 45.0)
        val dx = cos(angle).toFloat()
        val dy = sin(angle).toFloat()
        drawLine(
            color,
            Offset(center.x + dx * ring, center.y + dy * ring),
            Offset(center.x + dx * teeth, center.y + dy * teeth),
            strokeWidth,
            StrokeCap.Round,
        )
    }
}

internal fun DrawScope.drawAddIcon(color: Color, strokeWidth: Float) {
    line(color, strokeWidth, 0.20f, 0.50f, 0.80f, 0.50f)
    line(color, strokeWidth, 0.50f, 0.20f, 0.50f, 0.80f)
}
