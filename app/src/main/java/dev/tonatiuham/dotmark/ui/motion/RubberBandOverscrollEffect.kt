package dev.tonatiuham.dotmark.ui.motion

import androidx.compose.animation.core.animate
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.OverscrollFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Velocity
import kotlin.math.abs
import kotlin.math.sign

/**
 * Displayed offset of the iOS rubber band: `(1 - 1 / (x * c / d + 1)) * d` with `c` = 0,55
 * ([MotionTokens.OVERSCROLL_RESISTANCE]), `x` the raw finger [pull] past the edge and `d` the [viewport] size.
 * The sign of [pull] is kept and the result never reaches the viewport size.
 */
fun rubberBandOffset(pull: Float, viewport: Float): Float {
    val x = abs(pull)
    return sign(pull) * (1f - 1f / (x * MotionTokens.OVERSCROLL_RESISTANCE / viewport + 1f)) * viewport
}

/**
 * iOS-like rubber band for a vertical scrollable (`motion.overscroll`, ADR-106). Scrolling back consumes the pull
 * first; a fling springs the pull back to 0 with `spring.smooth` (`spring.reduced` when [reduceMotion]). Only the
 * node it is attached to moves, so glass drawn as a sibling of the list stays still.
 */
class RubberBandOverscrollEffect(private val reduceMotion: Boolean = false) : OverscrollEffect {
    private var pull by mutableFloatStateOf(0f)
    private var viewportHeight = 1f

    private fun displayOffset(): Float = rubberBandOffset(pull, viewportHeight)

    override fun applyToScroll(
        delta: Offset,
        source: NestedScrollSource,
        performScroll: (Offset) -> Offset,
    ): Offset {
        val current = pull
        var consumedPre = Offset.Zero
        if (abs(current) > 0.5f && delta.y != 0f && sign(delta.y) != sign(current)) {
            val relaxed = current + delta.y
            if (sign(relaxed) != sign(current)) {
                // The back-scroll more than cancels the pull: consume the pull, scroll with the rest.
                pull = 0f
                consumedPre = Offset(0f, -current)
            } else {
                pull = relaxed
                consumedPre = Offset(0f, delta.y)
            }
        }
        val left = delta - consumedPre
        val consumedByScroll = performScroll(left)
        val overscrollDelta = left - consumedByScroll
        if (abs(overscrollDelta.y) > 0.5f && source == NestedScrollSource.UserInput) {
            pull += overscrollDelta.y
        }
        return consumedPre + consumedByScroll
    }

    override suspend fun applyToFling(velocity: Velocity, performFling: suspend (Velocity) -> Velocity) {
        val consumed = performFling(velocity)
        val remaining = velocity - consumed
        if (pull == 0f && remaining.y == 0f) return
        animate(
            initialValue = pull,
            targetValue = 0f,
            initialVelocity = remaining.y * FLING_TRANSFER,
            animationSpec = Springs.smooth.spec(reduceMotion),
        ) { value, _ -> pull = value }
        pull = 0f
    }

    override val isInProgress: Boolean
        get() = pull != 0f

    override val node: DelegatableNode =
        object : Modifier.Node(), LayoutModifierNode {
            override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
                val placeable = measurable.measure(constraints)
                viewportHeight = placeable.height.coerceAtLeast(1).toFloat()
                return layout(placeable.width, placeable.height) {
                    placeable.placeRelativeWithLayer(0, 0) { translationY = displayOffset() }
                }
            }
        }

    private companion object {
        const val FLING_TRANSFER = 0.15f
    }
}

/** Creates one [RubberBandOverscrollEffect] per scrolling list. A data class, as [OverscrollFactory] requires. */
private data class RubberBandOverscrollFactory(val reduceMotion: Boolean) : OverscrollFactory {
    override fun createOverscrollEffect(): OverscrollEffect = RubberBandOverscrollEffect(reduceMotion)
}

/**
 * Makes every scrolling list in [content] use the rubber band, through [LocalOverscrollFactory]. Wrap only the list:
 * glass surfaces stay outside it, so they never deform (D-03, ADR-106).
 */
@Composable
fun ProvideRubberBandOverscroll(content: @Composable () -> Unit) {
    val reduceMotion = LocalReduceMotion.current
    val factory = remember(reduceMotion) { RubberBandOverscrollFactory(reduceMotion) }
    CompositionLocalProvider(LocalOverscrollFactory provides factory, content = content)
}
