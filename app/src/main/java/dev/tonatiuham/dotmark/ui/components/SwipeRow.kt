package dev.tonatiuham.dotmark.ui.components

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.domain.projection.RowKind
import dev.tonatiuham.dotmark.ui.motion.HapticMoment
import dev.tonatiuham.dotmark.ui.motion.LocalHaptics
import dev.tonatiuham.dotmark.ui.motion.Springs
import dev.tonatiuham.dotmark.ui.motion.motionSpring
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing
import kotlin.math.roundToInt

/** What a completed swipe asks for (spec 06, D-06). The list turns it into a use case call. */
enum class SwipeAction { MIGRATE, UNMIGRATE, CANCEL, UNCANCEL }

/** The action of a right swipe and of a left swipe on a row; `null` means that direction has no anchor. */
data class SwipeDirections(val right: SwipeAction?, val left: SwipeAction?)

private val NoSwipe = SwipeDirections(right = null, left = null)

/** The TalkBack custom action that does what [this] swipe does (ADR-162; UI-SPEC "Copywriting Contract"). */
internal fun SwipeAction.talkBackLabel(): String = when (this) {
    SwipeAction.MIGRATE -> "Migrar"
    SwipeAction.UNMIGRATE -> "Desmigrar"
    SwipeAction.CANCEL -> "Cancelar"
    SwipeAction.UNCANCEL -> "Descancelar"
}

/**
 * D-06 (ADR-137), exactly: right on `[ ]`/UNKNOWN migrates, right on `[>]` un-migrates, left on `[ ]`/UNKNOWN cancels,
 * left on `[-]`/`[/]` un-cancels. Every other direction, and every done task, note and malformed entry, has none.
 */
fun swipeDirectionsFor(kind: RowKind): SwipeDirections = when (kind) {
    is RowKind.Task -> when (kind.state) {
        TaskState.PENDING, TaskState.UNKNOWN -> SwipeDirections(right = SwipeAction.MIGRATE, left = SwipeAction.CANCEL)
        TaskState.MIGRATED -> SwipeDirections(right = SwipeAction.UNMIGRATE, left = null)
        TaskState.CANCELLED -> SwipeDirections(right = null, left = SwipeAction.UNCANCEL)
        TaskState.DONE -> NoSwipe
    }
    RowKind.Note, RowKind.Malformed -> NoSwipe
}

/**
 * What identifies the window a swipe started in: the sizes, orientation and density of the configuration. A fold, an
 * unfold or a window resize changes it (spec 14 section 6, ADR-163).
 */
private data class WindowSignature(
    val widthDp: Int,
    val heightDp: Int,
    val smallestWidthDp: Int,
    val orientation: Int,
    val densityDpi: Int,
)

@Composable
private fun rememberWindowSignature(): WindowSignature {
    val configuration = LocalConfiguration.current
    return WindowSignature(
        widthDp = configuration.screenWidthDp,
        heightDp = configuration.screenHeightDp,
        smallestWidthDp = configuration.smallestScreenWidthDp,
        orientation = configuration.orientation,
        densityDpi = configuration.densityDpi,
    )
}

/** The three resting values of a row: in place, swiped away to the right, swiped away to the left. */
internal enum class SwipeValue { Settled, Right, Left }

/** A swipe commits at 40 % of the row width (UI-SPEC default, tuned on the device in plan 04-19). */
internal const val SWIPE_THRESHOLD_FRACTION = 0.4f

/**
 * Where a drag released at [offset] settles. [right] and [left] are the anchor positions (`null` when that direction
 * has no anchor). Only the position decides, never the release velocity: before 40 % of the width the row springs back.
 */
internal fun swipeSettleTarget(offset: Float, right: Float?, left: Float?): SwipeValue = when {
    right != null && offset >= SWIPE_THRESHOLD_FRACTION * right -> SwipeValue.Right
    left != null && offset <= SWIPE_THRESHOLD_FRACTION * left -> SwipeValue.Left
    else -> SwipeValue.Settled
}

private fun AnchoredDraggableState<SwipeValue>.settleTargetFor(offset: Float): SwipeValue {
    val rightAnchor = if (anchors.hasPositionFor(SwipeValue.Right)) anchors.positionOf(SwipeValue.Right) else null
    val leftAnchor = if (anchors.hasPositionFor(SwipeValue.Left)) anchors.positionOf(SwipeValue.Left) else null
    return swipeSettleTarget(offset, rightAnchor, leftAnchor)
}

/** Settles on the position rule of [swipeSettleTarget] with a spring, ignoring the release velocity for the choice. */
private class ThresholdFlingBehavior(
    private val state: AnchoredDraggableState<SwipeValue>,
    private val spec: () -> AnimationSpec<Float>,
) : FlingBehavior {
    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
        val start = state.offset
        if (start.isNaN()) return initialVelocity
        val end = state.anchors.positionOf(state.settleTargetFor(start))
        // Only a release velocity heading to the target carries into the spring; the choice of target ignores it.
        val velocity = if (initialVelocity * (end - start) > 0f) initialVelocity else 0f
        // Positions are applied absolutely: scrollBy clamps to the anchors, so summing spring deltas would drift.
        animate(initialValue = start, targetValue = end, initialVelocity = velocity, animationSpec = spec()) { value, _ ->
            scrollBy(value - state.offset)
        }
        scrollBy(end - state.offset)
        return 0f
    }
}

/**
 * Wraps a row with the D-06 swipe (ACT-02, ACT-03). Anchors exist only for the directions [swipeDirectionsFor] lists,
 * so any other direction does not move the row, shows no background, gives no haptic and calls nothing (ADR-137). A
 * release before 40 % of the width springs back and calls nothing; at or past it [onSwipe] is called once and the row
 * returns (the list restyles or removes it from the next projection). Notes, done tasks and malformed entries have no
 * anchors at all (NOTE-03). Every anchored direction is also a TalkBack custom action, so the actions are "Migrar" and
 * "Cancelar" on pending and unknown rows, "Desmigrar" on `[>]` and "Descancelar" on `[-]` and `[/]` (ADR-162); they
 * call [onSwipe] like the swipe and play no haptic (ADR-164). The actions are attached to the focusable body of the content
 * with [swipeCustomActions], because that is the node TalkBack focuses. A change of the window (fold, unfold or resize) while a
 * swipe is in progress cancels the gesture: the row returns to rest and [onSwipe] is not called (ADR-163). The background
 * the drag reveals has the [shape] of the row's part of its card (ADR-248).
 */
@Composable
fun SwipeRow(
    kind: RowKind,
    onSwipe: (SwipeAction) -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Radii.row),
    content: @Composable () -> Unit,
) {
    val directions = swipeDirectionsFor(kind)
    val directionsNow by rememberUpdatedState(directions)
    val onSwipeNow by rememberUpdatedState(onSwipe)
    val haptics by rememberUpdatedState(LocalHaptics.current)
    val settleSpec by rememberUpdatedState(motionSpring<Float>(Springs.bouncy))

    // A new window (fold, unfold or resize) gives a new state: a gesture in progress is dropped, never settled (ADR-163).
    val window = rememberWindowSignature()
    val state = remember(window) { AnchoredDraggableState(SwipeValue.Settled) }
    val fling = remember(state) { ThresholdFlingBehavior(state) { settleSpec } }
    var widthPx by remember { mutableFloatStateOf(0f) }
    val draggable = directions.right != null || directions.left != null

    // Anchors follow the row width (layout phase) and the directions of its current state.
    LaunchedEffect(state, directions) {
        if (widthPx > 0f) state.updateAnchors(anchorsFor(directions, widthPx))
    }
    // haptic.swipeThreshold once each time the drag reaches the threshold.
    LaunchedEffect(state) {
        snapshotFlow {
            val offset = state.offset
            !offset.isNaN() && state.settleTargetFor(offset) != SwipeValue.Settled
        }.collect { crossed -> if (crossed) haptics.perform(HapticMoment.SWIPE_THRESHOLD) }
    }
    // A row that settled away from rest: run the action once, then bring the row back.
    LaunchedEffect(state) {
        snapshotFlow { state.settledValue }.collect { value ->
            val action = when (value) {
                SwipeValue.Right -> directionsNow.right
                SwipeValue.Left -> directionsNow.left
                SwipeValue.Settled -> null
            }
            if (action != null) {
                if (action == SwipeAction.MIGRATE) haptics.perform(HapticMoment.MIGRATE)
                onSwipeNow(action)
                state.animateTo(SwipeValue.Settled, settleSpec)
            }
        }
    }

    val side by remember(state) {
        derivedStateOf {
            val offset = state.offset
            when {
                offset.isNaN() -> 0
                offset > 0f -> 1
                offset < 0f -> -1
                else -> 0
            }
        }
    }
    val crossed by remember(state) {
        derivedStateOf {
            val offset = state.offset
            !offset.isNaN() && state.settleTargetFor(offset) != SwipeValue.Settled
        }
    }
    // TalkBack offers exactly what the swipes do (ADR-162): the label of each anchored direction, right then left.
    // They are carried by the focusable body of the row (see [swipeCustomActions]), not by this wrapper: a wrapper that is
    // neither clickable nor merging is not a TalkBack focus stop, and a focused child does not offer its ancestor's actions.
    val talkBackActions = remember(directions) {
        listOfNotNull(directions.right, directions.left).map { action ->
            CustomAccessibilityAction(action.talkBackLabel()) { onSwipeNow(action); true }
        }
    }

    Box(
        modifier = modifier
            .onSizeChanged { size ->
                widthPx = size.width.toFloat()
                state.updateAnchors(anchorsFor(directionsNow, widthPx))
            }
            .then(
                if (draggable) {
                    Modifier.anchoredDraggable(state, Orientation.Horizontal, flingBehavior = fling)
                } else {
                    Modifier
                },
            ),
    ) {
        val backgroundAction = if (side > 0) directions.right else if (side < 0) directions.left else null
        if (backgroundAction != null) {
            SwipeBackground(action = backgroundAction, crossed = crossed, modifier = Modifier.matchParentSize(), shape = shape)
        }
        Box(
            Modifier.offset {
                val offset = state.offset
                IntOffset(x = if (offset.isNaN()) 0 else offset.roundToInt(), y = 0)
            },
        ) {
            CompositionLocalProvider(LocalSwipeCustomActions provides talkBackActions) { content() }
        }
    }
}

/** The TalkBack custom actions of the enclosing [SwipeRow], for the focusable body of its content to carry. */
private val LocalSwipeCustomActions = staticCompositionLocalOf<List<CustomAccessibilityAction>> { emptyList() }

/**
 * Attaches the custom actions of the enclosing [SwipeRow] (Migrar, Cancelar, Desmigrar, Descancelar; ADR-162) to this
 * node. Use it on the node TalkBack focuses for the row (its clickable body): actions on a node that is not a focus stop
 * are never offered. Nothing is added when the row has none (done tasks, notes, malformed entries) or outside a SwipeRow.
 */
@Composable
internal fun Modifier.swipeCustomActions(): Modifier {
    val actions = LocalSwipeCustomActions.current
    return if (actions.isEmpty()) this else semantics { customActions = actions }
}

private fun anchorsFor(directions: SwipeDirections, width: Float): DraggableAnchors<SwipeValue> =
    DraggableAnchors {
        SwipeValue.Settled at 0f
        if (directions.right != null) SwipeValue.Right at width
        if (directions.left != null) SwipeValue.Left at -width
    }

/**
 * The background revealed by the drag (spec 01 section 7): `stateMigrated` with the arrow on the right-swipe side,
 * `stateCancelled` with the cancel icon on the left-swipe side; the reverse toggles use the same colors. It brightens
 * and the icon grows once the threshold is [crossed]. It exists only for an anchored direction, so the caller draws it
 * only when [action] is non-null.
 */
@Composable
fun SwipeBackground(
    action: SwipeAction,
    crossed: Boolean,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Radii.row),
) {
    val colors = LocalDotmarkColors.current
    val towardEnd = action == SwipeAction.MIGRATE || action == SwipeAction.UNMIGRATE
    val fill by animateFloatAsState(
        targetValue = if (crossed) 1f else 0.55f,
        animationSpec = motionSpring(Springs.bouncy),
        label = "swipe.background",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (crossed) 1.25f else 1f,
        animationSpec = motionSpring(Springs.bouncy),
        label = "swipe.icon",
    )
    val base = if (towardEnd) colors.stateMigrated else colors.stateCancelled
    Box(
        modifier = modifier
            .clip(shape)
            .background(base.copy(alpha = fill)),
        contentAlignment = if (towardEnd) Alignment.CenterStart else Alignment.CenterEnd,
    ) {
        val iconModifier = Modifier
            .padding(horizontal = Spacing.lg)
            .size(24.dp)
            .graphicsLayer(scaleX = iconScale, scaleY = iconScale)
        if (towardEnd) {
            ArrowForwardIcon(color = colors.onAccent, modifier = iconModifier)
        } else {
            CancelIcon(color = colors.onAccent, modifier = iconModifier)
        }
    }
}
