package dev.tonatiuham.dotmark.ui.layout

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.ui.glass.GlassLevel
import dev.tonatiuham.dotmark.ui.glass.GlassSurface
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.motion.rememberPressFeedback
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors

/** "+" is 56 dp, one step above the 48 dp touch target (UI-SPEC Spacing, declared exception; ADR-222 (d), unchanged). */
internal val AddButtonSize = 56.dp

internal const val DESCRIPTION_ADD = "Agregar"

/**
 * The "+" (spec 14 section 3.1, spec 17 §3.2): a glass circle with the accent tint (`glass.tint.accent`) and `glass.shadow`,
 * separate from the section capsule, in the same visual family as the glass circles (spec 17 §4.1). A press scales it to
 * `press.scale.control` 0,92 with `spring.press` and brightens it (`press.brighten`; NAV-20, NAV-21, ADR-229). When [enabled]
 * is false (a read-only file, ADR-148) the icon is `textDim`, a tap does nothing and a press gives no feedback.
 */
@Composable
fun AddButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors = LocalDotmarkColors.current
    val source = remember { MutableInteractionSource() }
    val press = rememberPressFeedback(source, MotionTokens.PRESS_SCALE_CONTROL)
    GlassSurface(
        level = GlassLevel.RAIL,
        shape = CircleShape,
        accentTint = true,
        brighten = press.brighten,
        shadow = true,
        modifier = modifier
            .size(AddButtonSize)
            .graphicsLayer {
                scaleX = press.scale
                scaleY = press.scale
            }
            .semantics { contentDescription = DESCRIPTION_ADD }
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        Canvas(Modifier.size(IconSize).align(Alignment.Center)) { drawAddIcon(if (enabled) colors.onAccent else colors.textDim, IconStroke.toPx()) }
    }
}
