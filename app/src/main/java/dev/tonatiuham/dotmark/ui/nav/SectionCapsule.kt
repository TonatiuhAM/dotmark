package dev.tonatiuham.dotmark.ui.nav

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.ui.Screen
import dev.tonatiuham.dotmark.ui.displayName
import dev.tonatiuham.dotmark.ui.glass.GlassLevel
import dev.tonatiuham.dotmark.ui.glass.GlassSurface
import dev.tonatiuham.dotmark.ui.layout.DESCRIPTION_MORE
import dev.tonatiuham.dotmark.ui.layout.IconSize
import dev.tonatiuham.dotmark.ui.layout.NavIconColors
import dev.tonatiuham.dotmark.ui.layout.RITUAL_MENU_ENTRY
import dev.tonatiuham.dotmark.ui.layout.SectionIcon
import dev.tonatiuham.dotmark.ui.layout.ThumbSide
import dev.tonatiuham.dotmark.ui.layout.drawMoreIcon
import dev.tonatiuham.dotmark.ui.layout.navIconColors
import dev.tonatiuham.dotmark.ui.layout.sectionIcon
import dev.tonatiuham.dotmark.ui.morph.LocalMorphHost
import dev.tonatiuham.dotmark.ui.morph.MorphKey
import dev.tonatiuham.dotmark.ui.morph.morphSource
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.motion.PressFeedback
import dev.tonatiuham.dotmark.ui.motion.Springs
import dev.tonatiuham.dotmark.ui.motion.motionSpring
import dev.tonatiuham.dotmark.ui.motion.rememberPressFeedback
import dev.tonatiuham.dotmark.ui.theme.Spacing
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Test tag of the section capsule. */
internal const val SECTION_CAPSULE_TAG = "sectionCapsule"

/** Test tag of the label with the section's name: the tooltip of a long press and the name after a change (ADR-247). */
internal const val SECTION_NAME_TAG = "sectionName"

/** Test tag of the thin divider between Terminadas and "Más" (ADR-247). */
internal const val MORE_DIVIDER_TAG = "moreDivider"

/** The divider between Terminadas and "Más" is a 1 dp line 28 dp long, 12 dp clear of each side (ADR-247). */
private val MoreDividerThickness = 1.dp
private val MoreDividerLength = 28.dp
private const val MORE_DIVIDER_ALPHA = 0.35f

/** A segment of the capsule is 52 x 52 dp, its own touch target (spec 17 §3.2, §4.5; D14). */
internal val CapsuleSegmentSize = CIRCLE_SIZE_DP.dp

/** The capsule is as wide as a segment, with a radius of half its width (UI-SPEC "Material", SectionCapsule row). */
internal val CapsuleWidth = CapsuleSegmentSize

/** The capsule's pill is a 44 dp circle, inset `space.xs` from the capsule on every side (UI-SPEC P-1). */
private val CapsulePillInset = Spacing.xs

/** The three sections with their own segment, top to bottom; the fourth segment is "Más" (spec 17 §3.2). */
private val CapsuleSections = listOf(ListScreen.PENDIENTES, ListScreen.NOTAS, ListScreen.TERMINADAS)

/** The "Más" segment, the last of the four. */
private const val MORE_SLOT = 3

/** Below this drag speed, in dp per second, the finger is taken as still: the speed is 0 and its sampling pauses. */
private const val STILL_DP_PER_S = 1f

/**
 * Test semantics: whether a segment draws its icon in the active treatment. It is the shown section's segment or, during a
 * drag, the segment nearest to the pill (UI-SPEC "Icons while dragging").
 */
internal val ActiveIcon = SemanticsPropertyKey<Boolean>("ActiveIcon")
internal var SemanticsPropertyReceiver.activeIcon by ActiveIcon

/** The name "Más" says as its state while [screen] sits inside it (spec 17 §4.5): Migradas, Canceladas or the ritual. */
private fun nameInMore(screen: Screen): String? = when (screen) {
    is Screen.Entries -> screen.list.displayName()
    Screen.Ritual -> RITUAL_MENU_ENTRY
    is Screen.Day, Screen.Settings -> null
}

/**
 * The section capsule of the one-pane screen (spec 17 §3.2, §4.1 `SectionCapsule`; D1, D9, D14): one vertical glass
 * capsule (`GlassLevel.RAIL`, radius 26 dp, `glass.shadow`) 52 dp wide with four 52 x 52 dp segments, Pendientes, Notas,
 * Terminadas and "Más" from top to bottom, in one `selectableGroup`. Each segment is a `Role.Tab` named for TalkBack; the
 * segment of [shown] (by [pillSlot] on one pane) is the selected one and draws its icon active. While [shown] is Migradas,
 * Canceladas or the ritual the "Más" segment is the selected one, draws that section's icon active instead of its three dots
 * and says the section's name as its state (D9, ADR-232). A day view or the settings select none (spec 17 §3.5).
 *
 * The [LiquidPill][drawLiquidPill] is drawn behind the icons in the draw phase at [indicator]'s animated position: a 44
 * dp circle inset `space.xs` (P-1), its height stretched along its travel by [SectionIndicatorState.stretch] (P-13, never
 * with reduce motion) around its own center, faded by the indicator's alpha (P-14). A press scales the segment to
 * `press.scale.control` 0,92 and brightens the whole capsule (NAV-20, NAV-21, ADR-168). A tap on Pendientes, Notas or
 * Terminadas calls [onSection]; a tap on "Más" calls [onMore], and the menu is that segment, grown; neither writes to the
 * file. The capsule carries the test semantics [PillSlot] and [PillVisible], and each segment [ActiveIcon].
 *
 * A vertical drag on the capsule (D1, spec 17 §3.2; UI-SPEC "The capsule: tap and drag") starts past the touch slop and
 * takes over from the segments, so the one under the finger drops its press scale while the capsule stays brightened. The
 * pill follows the finger one to one ([dragPosition]), clamped between the centers of the first and the fourth segment, and
 * stretches with the drag speed ([emaSpeed]); the segment nearest to the pill draws its icon active. The section changes only
 * at release, by the segment nearest to the pill ([nearestSlot], P-12): "Más" calls [onMore] and the pill goes back to the
 * shown section; the shown section's own segment calls nothing and the pill settles on it again; any other calls
 * [onSection]. The drag adds no semantics, so every segment stays a tappable tab for TalkBack and the drag is never the only
 * way (spec 17 §4.5). If the capsule leaves the composition mid-drag (a fold or unfold), the drag is cancelled and nothing
 * is called (spec 17 §6).
 *
 * "Más" is set apart by a thin line between Terminadas and it, drawn on the boundary of the segments so that nothing of the
 * capsule's size or of the drag moves (spec 17 §3.2, ADR-247). After any change of [shown] but the first, the name of the
 * section shows for an instant beside the pill, on the content side of [thumbSide] ([SectionNameLabel]); a long press on a
 * segment shows its name while it is held, and the tap it would have been changes nothing, while a drag afterwards takes
 * over as any drag and hides it. The name is visual only: TalkBack already says it from the segment (spec 17 §4.5).
 */
@Composable
fun SectionCapsule(
    shown: Screen,
    indicator: SectionIndicatorState,
    onSection: (ListScreen) -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
    thumbSide: ThumbSide = ThumbSide.End,
) {
    val iconColors = navIconColors()
    val pill = liquidPillColors()
    val reduceMotion = LocalReduceMotion.current
    val host = LocalMorphHost.current
    val slot = pillSlot(shown, NavForm.ONE_PANE)
    val sources = remember { List(MORE_SLOT + 1) { MutableInteractionSource() } }
    // One press feedback per segment, always the same four in the same order.
    val presses = sources.map { rememberPressFeedback(it, MotionTokens.PRESS_SCALE_CONTROL) }
    // During a drag the capsule keeps the press brighten that the cancelled segment press gives up (UI-SPEC D1 table).
    val dragBrighten by animateFloatAsState(
        targetValue = if (indicator.dragging) MotionTokens.PRESS_BRIGHTEN else 0f,
        animationSpec = motionSpring(Springs.press),
        label = "capsule.drag.brighten",
    )
    // The segment whose icon is lit: the nearest to the pill while dragging, else the shown section's. Read through a
    // derived state, so a drag recomposes the segments only when the nearest segment changes.
    val nearest by remember(indicator) {
        derivedStateOf { if (indicator.dragging) nearestSlot(indicator.position.value, MORE_SLOT) else null }
    }
    val lit = nearest ?: slot
    val drag = rememberCapsuleDrag(indicator, slot, onSection, onMore)
    val names = rememberSectionNames(shown, slot, indicator)
    val currentShown by rememberUpdatedState(shown)
    val currentSlot by rememberUpdatedState(slot)
    val density = LocalDensity.current
    val segmentPx = with(density) { CapsuleSegmentSize.toPx() }
    // A tap that ends a long press is not a tap: the long press only shows the name (spec 17 §3.2, ADR-247).
    val tap = { action: () -> Unit -> { if (!names.longPressed) action() } }
    Box(modifier) {
        GlassSurface(
            level = GlassLevel.RAIL,
            shape = RoundedCornerShape(CapsuleWidth / 2),
            brighten = maxOf(presses.maxOf { it.brighten }, dragBrighten),
            shadow = true,
            modifier = Modifier
                .width(CapsuleWidth)
                .testTag(SECTION_CAPSULE_TAG)
                .semantics {
                    pillSlot = indicator.targetSlot
                    pillVisible = indicator.targetSlot != null
                },
        ) {
            // "Más" apart: a thin line on the edge between Terminadas and "Más", behind the pill (ADR-247).
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = CapsuleSegmentSize * MORE_SLOT - MoreDividerThickness / 2)
                    .size(MoreDividerLength, MoreDividerThickness)
                    .background(iconColors.inactive.copy(alpha = MORE_DIVIDER_ALPHA))
                    .testTag(MORE_DIVIDER_TAG)
                    .semantics { hideFromAccessibility() },
            )
            Column(
                Modifier
                    .selectableGroup()
                    .capsuleLongPress(
                        segmentPx = segmentPx,
                        lastSlot = MORE_SLOT,
                        onDown = { names.longPressed = false },
                        onLongPress = { at ->
                            names.longPressed = true
                            names.hold(at, sectionName(at, currentShown, currentSlot))
                        },
                        onRelease = names::release,
                    )
                    .then(drag)
                    .drawBehind {
                        val segment = CapsuleSegmentSize.toPx()
                        val inset = CapsulePillInset.toPx()
                        val diameter = segment - 2 * inset
                        val height = diameter * indicator.stretch(CapsuleSegmentSize.value, reduceMotion)
                        val centerY = (indicator.position.value + 0.5f) * segment
                        drawLiquidPill(
                            topLeft = Offset(inset, centerY - height / 2f),
                            size = Size(diameter, height),
                            cornerRadius = diameter / 2f,
                            fill = pill.fill,
                            rimTop = pill.rimTop,
                            rimSide = pill.rimSide,
                            alpha = indicator.alpha.value,
                        )
                    },
            ) {
                CapsuleSections.forEachIndexed { index, list ->
                    CapsuleSegment(
                        description = list.displayName(),
                        selected = slot == index,
                        stateDescription = null,
                        source = sources[index],
                        press = presses[index],
                        onClick = tap { onSection(list) },
                        icon = sectionIcon(Screen.Entries(list)) ?: DrawScope::drawMoreIcon,
                        active = lit == index,
                        iconColors = iconColors,
                    )
                }
                val inMore = slot == MORE_SLOT
                // The ritual goes back to the segment its row was in, and comes out of it when there is no row to come out of.
                val ritualSource = if (host?.isRitualOfMenu == true) Modifier else Modifier.morphSource(MorphKey.Ritual)
                CapsuleSegment(
                    description = DESCRIPTION_MORE,
                    selected = inMore,
                    stateDescription = if (inMore) nameInMore(shown) else null,
                    source = sources[MORE_SLOT],
                    press = presses[MORE_SLOT],
                    onClick = tap(onMore),
                    icon = (if (inMore) sectionIcon(shown) else null) ?: DrawScope::drawMoreIcon,
                    active = lit == MORE_SLOT,
                    iconColors = iconColors,
                    modifier = Modifier.morphSource(MorphKey.More).then(ritualSource),
                )
            }
        }
        SectionNameLabel(
            state = names,
            thumbSide = thumbSide,
            capsuleWidthPx = with(density) { CapsuleWidth.roundToPx() },
            segmentPx = with(density) { CapsuleSegmentSize.roundToPx() },
        )
    }
}

/**
 * The name a segment's label says (spec 17 §3.2, ADR-247): the section of [at]'s segment or, for "Más", "Más" unless the
 * shown section ([shownSlot] is "Más") is in it, whose name it says then.
 */
private fun sectionName(at: Int, shown: Screen, shownSlot: Int?): String = when {
    at < MORE_SLOT -> CapsuleSections[at].displayName()
    shownSlot == MORE_SLOT -> nameInMore(shown) ?: DESCRIPTION_MORE
    else -> DESCRIPTION_MORE
}

/**
 * The capsule's [SectionNameState]: after each change of [shown] that keeps a pill ([slot] not null) the name of the new
 * section flashes beside it, never for the first section shown (the app opening, or the capsule coming back after a fold);
 * a drag hides it at once (spec 17 §3.2, ADR-247).
 */
@Composable
private fun rememberSectionNames(shown: Screen, slot: Int?, indicator: SectionIndicatorState): SectionNameState {
    val scope = rememberCoroutineScope()
    val names = remember(scope) { SectionNameState(scope) }
    val first = remember { FirstShown(shown) }
    LaunchedEffect(shown) {
        if (shown == first.screen) return@LaunchedEffect
        first.screen = null
        if (slot != null) names.flash(slot, sectionName(slot, shown, slot))
    }
    LaunchedEffect(indicator) {
        snapshotFlow { indicator.dragging }.collect { dragging -> if (dragging) names.hide() }
    }
    return names
}

/** The section the capsule first showed, until another is shown. */
private class FirstShown(var screen: Screen?)

/**
 * The capsule's vertical drag (D1; RESEARCH Pattern 2) as a modifier for the segments' Column. At its start the indicator is
 * [dragging][SectionIndicatorState.dragging] from the pill's place; each delta snaps the pill at once (`UNDISPATCHED`) to
 * [dragPosition] of the finger's travel since the start, and a frame loop estimates the drag speed for the stretch. At
 * release the rule of P-12 applies to [nearestSlot] of the pill: "Más" calls [onMore], the [shown] slot calls nothing, any
 * other slot calls [onSection] with its section; clearing `dragging` lets the indicator settle on its target with
 * `spring.snappy`, also when the section did not change (RESEARCH Pitfall 5). The release runs dispatched on the
 * composition's scope, so a capsule that left the composition mid-drag (a fold or unfold) never applies it; leaving the
 * composition also clears `dragging` with no release (spec 17 §6, ADR-163).
 */
@Composable
private fun rememberCapsuleDrag(
    indicator: SectionIndicatorState,
    shown: Int?,
    onSection: (ListScreen) -> Unit,
    onMore: () -> Unit,
): Modifier {
    val scope = rememberCoroutineScope()
    val segmentPx = with(LocalDensity.current) { CapsuleSegmentSize.toPx() }
    val currentIndicator by rememberUpdatedState(indicator)
    val currentShown by rememberUpdatedState(shown)
    val currentOnSection by rememberUpdatedState(onSection)
    val currentOnMore by rememberUpdatedState(onMore)
    val progress = remember { CapsuleDragProgress() }
    DisposableEffect(indicator) {
        onDispose {
            progress.speedJob?.cancel()
            progress.speedJob = null
            if (indicator.dragging) {
                indicator.dragSpeedDpPerS = 0f
                indicator.dragging = false
            }
        }
    }
    val state = rememberDraggableState { delta ->
        progress.travelPx += delta
        val target = dragPosition(progress.startPosition, progress.travelPx, segmentPx, MORE_SLOT)
        scope.launch(start = CoroutineStart.UNDISPATCHED) { currentIndicator.position.snapTo(target) }
    }
    return Modifier.draggable(
        state = state,
        orientation = Orientation.Vertical,
        onDragStarted = {
            val pill = currentIndicator
            progress.startPosition = pill.position.value
            progress.travelPx = 0f
            pill.dragSpeedDpPerS = 0f
            pill.dragging = true
            progress.speedJob?.cancel()
            progress.speedJob = scope.launch { pill.sampleDragSpeed(CapsuleSegmentSize.value) }
        },
        onDragStopped = {
            scope.launch {
                val pill = currentIndicator
                progress.speedJob?.cancel()
                progress.speedJob = null
                val landed = nearestSlot(pill.position.value, MORE_SLOT)
                pill.dragSpeedDpPerS = 0f
                pill.dragging = false
                when (landed) {
                    MORE_SLOT -> currentOnMore()
                    currentShown -> Unit
                    else -> currentOnSection(CapsuleSections[landed])
                }
            }
        },
    )
}

/** The progress of the capsule's current drag; plain fields, used only by the drag's own callbacks on the main thread. */
private class CapsuleDragProgress {
    /** The pill's position, in slots, when the drag started. */
    var startPosition = 0f

    /** The finger's vertical travel since the drag started, in px. */
    var travelPx = 0f

    /** The frame loop estimating the drag speed. */
    var speedJob: Job? = null
}

/**
 * Estimates [SectionIndicatorState.dragSpeedDpPerS] once per frame while a drag lasts: the pill's travel since the last
 * frame, in dp ([slotDp] per slot), over the frame's time, through [emaSpeed]. A still finger decays the speed to 0; then the
 * loop waits for the pill to move again instead of asking for frames, so a held finger does not keep the frame clock busy.
 */
private suspend fun SectionIndicatorState.sampleDragSpeed(slotDp: Float) {
    var lastFrame = withFrameMillis { it }
    var last = position.value
    while (true) {
        val now = withFrameMillis { it }
        val value = position.value
        val speed = emaSpeed(dragSpeedDpPerS, (value - last) * slotDp, now - lastFrame)
        dragSpeedDpPerS = if (speed < STILL_DP_PER_S) 0f else speed
        last = value
        lastFrame = now
        if (dragSpeedDpPerS == 0f) {
            val still = last
            snapshotFlow { position.value }.first { it != still }
            lastFrame = withFrameMillis { it }
            last = still
        }
    }
}

/**
 * One 52 x 52 dp segment: a selectable `Role.Tab` named [description], with [stateDescription] when given, that scales by
 * [press] and draws [icon] centered in its active or inactive treatment, reported as [ActiveIcon]. It has no ripple: the
 * press scale and the capsule's brighten are its feedback.
 */
@Composable
private fun CapsuleSegment(
    description: String,
    selected: Boolean,
    stateDescription: String?,
    source: MutableInteractionSource,
    press: PressFeedback,
    onClick: () -> Unit,
    icon: SectionIcon,
    active: Boolean,
    iconColors: NavIconColors,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(CapsuleSegmentSize)
            .graphicsLayer {
                scaleX = press.scale
                scaleY = press.scale
            }
            .semantics {
                contentDescription = description
                if (stateDescription != null) this.stateDescription = stateDescription
                activeIcon = active
            }
            .selectable(
                selected = selected,
                interactionSource = source,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(IconSize)) { icon(iconColors, active) }
    }
}
