package dev.tonatiuham.dotmark.ui.nav

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.ui.glass.GlassLevel
import dev.tonatiuham.dotmark.ui.glass.GlassSurface
import dev.tonatiuham.dotmark.ui.layout.IconSize
import dev.tonatiuham.dotmark.ui.layout.IconStroke
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.motion.rememberPressFeedback
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Spacing

/** A Configuración or Filtros circle is 52 x 52 dp, its own touch target (spec 17 §3.2 and §4.5, answer 14 a). */
internal val GlassCircleSize = CIRCLE_SIZE_DP.dp

/**
 * The glass circle of Configuración and Filtros on one pane (spec 17 §3.2 and §4.1; UI-SPEC "Material", circles row): a
 * 52 dp `GlassSurface` of level RAIL (`glass.blur.rail`) in a `CircleShape` with `glass.shadow`, with the 24 dp [icon] in
 * `textPrimary` centered on it. A press scales it to `press.scale.control` 0,92 with `spring.press` and brightens it
 * (`press.brighten`, ADR-229, NAV-21), as the "+" does. With [dot] the accent dot of an active filter sits at its top end
 * (ADR-174, UI-SPEC accent list item 5). TalkBack reads it [description], with [stateDescription] when given ("Filtro
 * activo"). It never writes to the file: [onClick] only opens a surface.
 */
@Composable
internal fun GlassCircleButton(
    description: String,
    onClick: () -> Unit,
    icon: DrawScope.(Color, Float) -> Unit,
    modifier: Modifier = Modifier,
    stateDescription: String? = null,
    dot: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = LocalDotmarkColors.current
    val source = remember { MutableInteractionSource() }
    val press = rememberPressFeedback(source, MotionTokens.PRESS_SCALE_CONTROL)
    GlassSurface(
        level = GlassLevel.RAIL,
        shape = CircleShape,
        brighten = press.brighten,
        shadow = true,
        modifier = modifier
            .size(GlassCircleSize)
            .graphicsLayer {
                scaleX = press.scale
                scaleY = press.scale
            }
            .semantics {
                contentDescription = description
                if (stateDescription != null) this.stateDescription = stateDescription
            }
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        Canvas(Modifier.size(IconSize).align(Alignment.Center)) { icon(colors.textPrimary, IconStroke.toPx()) }
        if (dot) {
            // The accent dot of an active filter, drawn as the rail's was (UI-SPEC accent list, item 5).
            Canvas(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = Spacing.sm, end = Spacing.sm)
                    .size(8.dp),
            ) { drawCircle(colors.accent) }
        }
    }
}
