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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import dev.tonatiuham.dotmark.ui.glass.GlassLevel
import dev.tonatiuham.dotmark.ui.glass.GlassSurface
import dev.tonatiuham.dotmark.ui.motion.rememberPressFeedback
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing

/** Height of the rail: its one 48 dp button ("Pantallas") plus the `space.sm` padding above and below it. */
internal val ActionRailHeight = RailButtonSize + Spacing.sm * 2

/**
 * The vertical glass rail of the closed fold (spec 14 section 3.1), reduced to its "Pantallas" button until the section
 * capsule of 05.1-08 replaces it in the frame and this file is deleted. The icons, labels and sizes it used live in
 * `NavIcons.kt`.
 */
@Composable
fun ActionRail(
    onScreens: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalDotmarkColors.current
    val source = remember { MutableInteractionSource() }
    val press = rememberPressFeedback(source)
    GlassSurface(
        level = GlassLevel.RAIL,
        shape = RoundedCornerShape(Radii.surface),
        modifier = modifier,
        brighten = press.brighten,
    ) {
        Column(Modifier.padding(Spacing.sm)) {
            Box(
                modifier = Modifier
                    .size(RailButtonSize)
                    .graphicsLayer {
                        scaleX = press.scale
                        scaleY = press.scale
                    }
                    .semantics { contentDescription = DESCRIPTION_SCREENS }
                    .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onScreens),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(IconSize)) { drawMenuIcon(colors.textPrimary, IconStroke.toPx()) }
            }
        }
    }
}

/** The `menu` icon of the "Pantallas" button: three horizontal lines. */
private fun DrawScope.drawMenuIcon(color: Color, strokeWidth: Float) {
    listOf(0.25f, 0.50f, 0.75f).forEach { y ->
        drawLine(color, Offset(size.width * 0.17f, size.height * y), Offset(size.width * 0.83f, size.height * y), strokeWidth, StrokeCap.Round)
    }
}
