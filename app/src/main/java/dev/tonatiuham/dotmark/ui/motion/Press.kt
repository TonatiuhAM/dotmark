package dev.tonatiuham.dotmark.ui.motion

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue

/** Press response of a glass surface: [scale] of the surface and [brighten] added to the rim and tint alpha. */
data class PressFeedback(val scale: Float, val brighten: Float)

/**
 * Animates to `press.scale` 0,96 and `press.brighten` +0,10 while pressed and back to 1 and 0 when released,
 * with `spring.press` (or `spring.reduced` under reduce motion).
 */
@Composable
fun rememberPressFeedback(interactionSource: InteractionSource, scale: Float = MotionTokens.PRESS_SCALE): PressFeedback {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) MotionTokens.PRESS_SCALE else 1f,
        animationSpec = motionSpring(Springs.press),
        label = "press.scale",
    )
    val brighten by animateFloatAsState(
        targetValue = if (pressed) MotionTokens.PRESS_BRIGHTEN else 0f,
        animationSpec = motionSpring(Springs.press),
        label = "press.brighten",
    )
    return PressFeedback(scale = scale, brighten = brighten)
}
