package dev.tonatiuham.dotmark.ui.morph

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.toSize
import dev.tonatiuham.dotmark.ui.layout.ControlsEdge
import dev.tonatiuham.dotmark.ui.layout.ThumbSide
import dev.tonatiuham.dotmark.ui.theme.Spacing
import kotlin.math.roundToInt

/** Where an origin is in the window, and whether what it opens beside it grows up. */
@Immutable
internal data class MorphSpot(val bounds: Rect, val growsUp: Boolean)

/** Puts a surface beside its origin: [box] is for the surface itself, and [place] for its [MorphKind.Anchored]. */
internal class MorphAnchor(val box: Modifier, val place: Modifier)

/**
 * The place of an anchored surface that grows from the origin of [key] towards the content (spec 18 section 3.4): its edge
 * on the [thumbSide] is that of the origin, and so is its top, or its bottom if it grows up. It is [maxWidth] wide at most
 * and has the rest of the window to grow into, `space.sm` away from its edges and from the bars. With no origin it goes to
 * the corner of its box under the status bar, where the origin would be.
 *
 * The origin is where it was when the surface opened: what happens to it meanwhile does not move the surface. One that a
 * fold finds open is not seen until it is known where that is, a frame or two later, so it never jumps there.
 */
@Composable
internal fun rememberMorphAnchor(key: MorphKey, open: Boolean, thumbSide: ThumbSide, maxWidth: Dp): MorphAnchor {
    val host = LocalMorphHost.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navigationBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // The box of the surface in the window, which a fold changes.
    var box by remember { mutableStateOf(Rect.Zero) }
    var spot by remember { mutableStateOf<MorphSpot?>(null) }
    var isFound by remember { mutableStateOf(!open || host?.isNew != true) }
    remember(open, box) {
        if (open) spot = host?.spotOf(key)
        if (spot != null) isFound = true
    }
    LaunchedEffect(open, box) {
        // A surface that a fold finds open is composed before its origin is in its place.
        if (open) {
            repeat(2) {
                withFrameNanos {}
                spot = host?.spotOf(key)
            }
        }
        isFound = true
    }
    return MorphAnchor(
        box = Modifier.onPlaced { box = Rect(it.positionInRoot(), it.size.toSize()) },
        place = Modifier.layout { measurable, constraints ->
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val gap = Spacing.sm.roundToPx()
            val top = statusBarTop.roundToPx() + gap
            val bottom = (height - navigationBarBottom.roundToPx() - gap).coerceAtLeast(top)
            val atEnd = thumbSide == ThumbSide.End
            val origin = spot?.bounds?.translate(-box.left, -box.top)
            val up = spot?.growsUp == true
            val edge = when {
                origin == null -> if (atEnd) width - ControlsEdge.roundToPx() else ControlsEdge.roundToPx()
                atEnd -> origin.right.roundToInt()
                else -> origin.left.roundToInt()
            }
            val line = when {
                origin == null -> top
                up -> origin.bottom.roundToInt()
                else -> origin.top.roundToInt()
            }.coerceIn(top, bottom)
            val room = (if (atEnd) edge - gap else width - gap - edge).coerceAtLeast(0)
            val surface = measurable.measure(
                Constraints(
                    maxWidth = room.coerceAtMost(maxWidth.roundToPx()),
                    maxHeight = if (up) line - top else bottom - line,
                ),
            )
            layout(width, height) {
                if (isFound) surface.place(if (atEnd) edge - surface.width else edge, if (up) line - surface.height else line)
            }
        },
    )
}
