package dev.tonatiuham.dotmark.spike

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.runtime.Composable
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
 * iOS-like rubber band for a vertical scrollable (D-08), based on the official OffsetOverscrollEffect sample.
 * [pull] is the raw finger distance past the edge; the displayed offset is
 * `(1 - 1 / (x * c / d + 1)) * d` with c = 0,55 and d = viewport height (RESEARCH A5: a widely cited
 * UIScrollView approximation, not Apple-documented). Scrolling back consumes the pull first; a fling
 * springs the pull back to 0. Only the node it is attached to moves, so glass drawn as a sibling stays put.
 */
class RubberBandOverscrollEffect : OverscrollEffect {
    private var pull by mutableFloatStateOf(0f)
    private var viewportHeight = 1f

    private fun displayOffset(): Float {
        val x = abs(pull)
        val d = viewportHeight
        return sign(pull) * (1f - 1f / (x * RESISTANCE / d + 1f)) * d
    }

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
                // the back-scroll more than cancels the pull: consume the pull, scroll with the rest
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
            animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f),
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
        const val RESISTANCE = 0.55f
        const val FLING_TRANSFER = 0.15f
    }
}

@Composable
fun rememberRubberBandOverscrollEffect(): RubberBandOverscrollEffect = remember { RubberBandOverscrollEffect() }
