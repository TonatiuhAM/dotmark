package dev.tonatiuham.dotmark.ui.nav

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import dev.tonatiuham.dotmark.ui.Screen
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.motion.Springs
import dev.tonatiuham.dotmark.ui.motion.motionSpring
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

/** The last slot of the capsule: Pendientes, Notas, Terminadas and "Más" (spec 17 §3.2). */
private const val ONE_PANE_LAST_SLOT = 3

/** The last slot of the sidebar: the six "Pantallas" rows (spec 17 §3.3). */
private const val SIDEBAR_LAST_SLOT = 5

/** The last slot of [form]. */
internal fun lastSlotOf(form: NavForm): Int = if (form == NavForm.ONE_PANE) ONE_PANE_LAST_SLOT else SIDEBAR_LAST_SLOT

/**
 * The animated place of the pill (spec 17 §4.1 `SectionIndicatorState`, §3.5, §4.3), shared by the capsule and the
 * sidebar. [position] is in slot units (0 to [lastSlot]) and [alpha] fades the pill when there is no active section
 * (UI-SPEC P-14). The active section is always [AppViewModel.screen][dev.tonatiuham.dotmark.ui.AppViewModel]: this state
 * only follows it through [targetSlot] and never writes back (threat T-05.1-15).
 */
class SectionIndicatorState(initialSlot: Int?, val lastSlot: Int) {
    /** The pill's position in slot units, bounded to `0..lastSlot`. */
    val position = Animatable(initialSlot?.toFloat() ?: 0f).apply { updateBounds(0f, lastSlot.toFloat()) }

    /** The pill's opacity: 1 on a section, 0 with none. */
    val alpha = Animatable(if (initialSlot == null) 0f else 1f)

    /** True while a finger drags the pill on the capsule (plan 05.1-10); the settle waits for the release. */
    var dragging by mutableStateOf(false)

    /**
     * The pill's speed during a capsule drag, in dp per second (UI-SPEC P-13). The drag moves [position] with `snapTo`,
     * which zeroes its velocity, so the capsule estimates this speed itself with [emaSpeed]; 0 when no drag is going on.
     */
    var dragSpeedDpPerS by mutableFloatStateOf(0f)

    /** The slot of the shown screen, or null when it is not a section (a day view, the settings). */
    var targetSlot: Int? by mutableStateOf(initialSlot)
        internal set

    /** True while the pill is hidden for lack of a section, so the next section snaps it in place before it fades in. */
    private var hidden = initialSlot == null

    /**
     * The "gota" height factor (UI-SPEC P-13) at the pill's current speed: while [dragging], the drag speed
     * [dragSpeedDpPerS]; otherwise the velocity of [position] in slots per second times [slotHeightDp], so a tap, a release
     * or any other travel stretches it too (NAV-06). 1 at rest and always 1 with [reduceMotion].
     */
    fun stretch(slotHeightDp: Float, reduceMotion: Boolean): Float =
        stretchFactor(if (dragging) dragSpeedDpPerS else abs(position.velocity) * slotHeightDp, reduceMotion)

    /**
     * Moves the pill to [target]: with no section it fades out and keeps its place; coming back from no section it snaps
     * to the slot and then fades in, so it never slides in from elsewhere (P-14); otherwise it slides with [travel],
     * which continues from the current value and velocity when a new target comes mid-travel (spec 17 §4.3).
     */
    internal suspend fun settle(target: Int?, travel: AnimationSpec<Float>, fade: AnimationSpec<Float>) {
        if (target == null) {
            hidden = true
            alpha.animateTo(0f, fade)
            return
        }
        if (hidden) {
            position.snapTo(target.toFloat())
            hidden = false
            alpha.animateTo(1f, fade)
            return
        }
        coroutineScope {
            if (alpha.value < 1f) launch { alpha.animateTo(1f, fade) }
            position.animateTo(target.toFloat(), travel)
        }
    }
}

/**
 * The pill state for [screen] in [form], hoisted once in AppRoot (spec 17 §3.5). It is remembered per form and created
 * on the active slot, so an Activity recreation (a fold or unfold, ADR-232) shows the pill already in place with no
 * animation. A change of [screen] slides, fades or snaps it through [SectionIndicatorState.settle] with `spring.snappy`
 * (or `spring.reduced` with reduce motion) and `motion.fade`; while [SectionIndicatorState.dragging] nothing settles.
 */
@Composable
fun rememberSectionIndicatorState(screen: Screen, form: NavForm): SectionIndicatorState {
    val target = pillSlot(screen, form)
    val state = remember(form) { SectionIndicatorState(target, lastSlotOf(form)) }
    // Written in composition like rememberUpdatedState: every reader composes after this holder is created.
    state.targetSlot = target
    val travel = motionSpring<Float>(Springs.snappy)
    val dragging = state.dragging
    LaunchedEffect(state, target, dragging) {
        if (!dragging) state.settle(target, travel, tween(MotionTokens.FADE_MS))
    }
    return state
}

/** Test semantics: the slot the pill is going to (the target, not the animated value), or null with no section. */
internal val PillSlot = SemanticsPropertyKey<Int?>("PillSlot")
internal var SemanticsPropertyReceiver.pillSlot by PillSlot

/** Test semantics: whether a pill is shown, that is whether the shown screen is a section. */
internal val PillVisible = SemanticsPropertyKey<Boolean>("PillVisible")
internal var SemanticsPropertyReceiver.pillVisible by PillVisible
