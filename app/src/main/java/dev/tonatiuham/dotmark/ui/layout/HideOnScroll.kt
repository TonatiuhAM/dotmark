package dev.tonatiuham.dotmark.ui.layout

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlin.math.sign

/** Accumulated scroll in one direction that flips the floating controls (LAY-03, UI-SPEC "Hide on scroll"). */
internal val HideScrollThreshold: Dp = 8.dp

/**
 * Visibility rule of the circles, the capsule and "+" (LAY-03, ADR-065, ADR-091). Scrolling down by [thresholdPx] hides them,
 * scrolling up by [thresholdPx] shows them, the end of a fling (the scroll stopping) shows them, and a list that
 * cannot scroll keeps them visible. The accumulator restarts on every change of direction, so only an unbroken run
 * of [thresholdPx] counts.
 */
class HideOnScrollState(
    private val thresholdPx: Float,
    private val canScroll: () -> Boolean = { true },
) {
    /** The state of the last direction; read [shown] to draw. */
    var visible by mutableStateOf(true)
        private set

    private var accumulated = 0f

    /**
     * What to draw: [visible], or always true when the list cannot scroll. The second term matters when the list
     * shrinks while the controls are hidden, because no scroll event arrives to show them again.
     */
    val shown: Boolean
        get() = visible || !canScroll()

    /**
     * Shows the controls and restarts the accumulated scroll, so the next run of [thresholdPx] in either direction counts
     * from zero. A section change calls it: the list that hid the controls has left (spec 17 §3.4, RESEARCH Pitfall 3).
     */
    fun show() {
        visible = true
        accumulated = 0f
    }

    val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (!canScroll()) {
                visible = true
                accumulated = 0f
                return Offset.Zero
            }
            val dy = available.y
            if (dy == 0f) return Offset.Zero
            // Negative is content moving up, that is the user scrolling down.
            if (sign(dy) != sign(accumulated)) accumulated = 0f
            accumulated += dy
            if (accumulated <= -thresholdPx) {
                visible = false
            } else if (accumulated >= thresholdPx) {
                visible = true
            }
            return Offset.Zero
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            visible = true
            accumulated = 0f
            return Velocity.Zero
        }
    }
}

/** A [HideOnScrollState] with the 8 dp threshold, for the list driven by [listState]. */
@Composable
fun rememberHideOnScroll(listState: LazyListState): HideOnScrollState {
    val thresholdPx = with(LocalDensity.current) { HideScrollThreshold.toPx() }
    return remember(listState, thresholdPx) {
        HideOnScrollState(thresholdPx) { listState.canScrollForward || listState.canScrollBackward }
    }
}
