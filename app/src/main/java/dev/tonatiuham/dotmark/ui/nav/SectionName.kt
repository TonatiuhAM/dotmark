package dev.tonatiuham.dotmark.ui.nav

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.ui.glass.GlassLevel
import dev.tonatiuham.dotmark.ui.glass.GlassSurface
import dev.tonatiuham.dotmark.ui.layout.ThumbSide
import dev.tonatiuham.dotmark.ui.motion.FullSpeed
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.motion.Springs
import dev.tonatiuham.dotmark.ui.motion.motionSpring
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Spacing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// The name of a section beside the capsule (spec 17 §3.2, §4.3, §4.5; ADR-247): the tooltip of a long press on a segment
// and the name that shows an instant after a section change are one label. Its look, how long it stays and its shift are
// the agent's proposal of ADR-247, to be seen on the Fold.

/** How long the name stays after a section change, or after a long press is released, before it fades (ADR-247). */
internal const val NAME_SHOWN_MS = 1_000L

/** The label is a 36 dp glass pill (ADR-247). */
private val NameLabelHeight = 36.dp

/** How far the label starts toward the capsule as it appears, without reduce motion (ADR-247). */
private const val NAME_SHIFT_DP = 8f

/** How far, in dp, the name label starts from its place toward the capsule as it appears: none with reduce motion (ADR-247). */
internal fun nameLabelStartShiftDp(reduceMotion: Boolean): Float = if (reduceMotion) 0f else NAME_SHIFT_DP

/**
 * What the label shows and whether: the capsule's [slot] it is beside and the [name] it says. A section change [flash]es it;
 * a long press [hold]s it until [release], then it stays [NAME_SHOWN_MS] more; a drag [hide]s it at once. [longPressed] tells
 * the segment under a long press not to take the release as a tap. Hiding later runs on [scope], the capsule's.
 */
@Stable
internal class SectionNameState(private val scope: CoroutineScope) {
    var slot by mutableIntStateOf(0)
        private set
    var name by mutableStateOf("")
        private set
    var shown by mutableStateOf(false)
        private set

    /** The gesture under way became a long press: its release is not a tap. */
    var longPressed = false

    private var hideJob: Job? = null

    fun flash(slot: Int, name: String) {
        show(slot, name)
        hideLater()
    }

    fun hold(slot: Int, name: String) {
        hideJob?.cancel()
        show(slot, name)
    }

    fun release() = hideLater()

    fun hide() {
        hideJob?.cancel()
        shown = false
    }

    private fun show(slot: Int, name: String) {
        this.slot = slot
        this.name = name
        shown = true
    }

    private fun hideLater() {
        hideJob?.cancel()
        hideJob = scope.launch {
            delay(NAME_SHOWN_MS)
            shown = false
        }
    }
}

/**
 * The label of [state], laid out beside a capsule [capsuleWidthPx] wide with segments [segmentPx] tall: on the content side
 * of [thumbSide] (left of a right-handed capsule, right of a left-handed one), `space.sm` away, centred on its slot. It takes
 * no room in the capsule's layout and nothing can touch it. It appears with a `motion.fade` and a short shift out of the
 * capsule with `spring.snappy`, and fades away; with reduce motion it only fades, with `motion.fade.reduced` (the fade runs
 * at full speed, as the system's animations are off). It is only visual: the segment already says its name, so it is hidden
 * from accessibility (spec 17 §4.5). Once faded out it leaves the composition.
 */
@Composable
internal fun SectionNameLabel(state: SectionNameState, thumbSide: ThumbSide, capsuleWidthPx: Int, segmentPx: Int) {
    val reduceMotion = LocalReduceMotion.current
    val colors = LocalDotmarkColors.current
    val alpha = remember { Animatable(0f) }
    val shift = remember { Animatable(nameLabelStartShiftDp(reduceMotion)) }
    val slide = motionSpring<Float>(Springs.snappy)
    val shown = state.shown
    LaunchedEffect(shown, reduceMotion) {
        val fade = tween<Float>(if (reduceMotion) MotionTokens.FADE_REDUCED_MS else MotionTokens.FADE_MS)
        if (shown) {
            if (reduceMotion) {
                shift.snapTo(0f)
                withContext(FullSpeed) { alpha.animateTo(1f, fade) }
            } else {
                coroutineScope {
                    launch { alpha.animateTo(1f, fade) }
                    launch { shift.animateTo(0f, slide) }
                }
            }
        } else {
            if (reduceMotion) withContext(FullSpeed) { alpha.animateTo(0f, fade) } else alpha.animateTo(0f, fade)
            shift.snapTo(nameLabelStartShiftDp(reduceMotion))
        }
    }
    val present by remember(state) { derivedStateOf { state.shown || alpha.value > 0f } }
    if (!present) return
    val toward = if (thumbSide == ThumbSide.End) 1f else -1f
    GlassSurface(
        level = GlassLevel.RAIL,
        shape = RoundedCornerShape(50),
        shadow = true,
        modifier = Modifier
            .layout { measurable, _ ->
                val label = measurable.measure(Constraints())
                layout(0, 0) {
                    val gap = Spacing.sm.roundToPx()
                    val x = if (thumbSide == ThumbSide.End) -gap - label.width else capsuleWidthPx + gap
                    val y = state.slot * segmentPx + segmentPx / 2 - label.height / 2
                    label.place(x, y)
                }
            }
            .graphicsLayer {
                this.alpha = alpha.value
                translationX = toward * shift.value.dp.toPx()
            }
            .testTag(SECTION_NAME_TAG)
            .semantics { hideFromAccessibility() }
            .height(NameLabelHeight),
    ) {
        Text(
            text = state.name,
            style = MaterialTheme.typography.labelLarge,
            color = colors.textPrimary,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.align(Alignment.Center).padding(horizontal = Spacing.md),
        )
    }
}

/**
 * Watches the capsule's pointer for a long press without taking any of it (the initial pass, nothing consumed), so a tap
 * and the capsule's drag work as before, also after a long press. [onDown] runs at every touch; past the system's long
 * press time with the finger still and within the touch slop, [onLongPress] gets the slot under the finger (segments
 * [segmentPx] tall, the last [lastSlot]); [onRelease] runs when that finger lifts.
 */
internal fun Modifier.capsuleLongPress(
    segmentPx: Float,
    lastSlot: Int,
    onDown: () -> Unit,
    onLongPress: (Int) -> Unit,
    onRelease: () -> Unit,
): Modifier = this.then(
    Modifier.pointerInput(segmentPx, lastSlot) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            onDown()
            val ended = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) { endsOrMoves(down, viewConfiguration.touchSlop) }
            if (ended != null) return@awaitEachGesture
            onLongPress((down.position.y / segmentPx).toInt().coerceIn(0, lastSlot))
            while (awaitPointerEvent(PointerEventPass.Initial).changes.any { it.pressed }) Unit
            onRelease()
        }
    },
)

/** Waits until the finger of [down] lifts or moves past [slop]: true either way (never returns otherwise). */
private suspend fun AwaitPointerEventScope.endsOrMoves(down: PointerInputChange, slop: Float): Boolean {
    while (true) {
        val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: return true
        if (!change.pressed || (change.position - down.position).getDistance() > slop) return true
    }
}
