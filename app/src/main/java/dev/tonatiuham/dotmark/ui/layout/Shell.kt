package dev.tonatiuham.dotmark.ui.layout

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.ui.GrownDay
import dev.tonatiuham.dotmark.ui.Screen
import dev.tonatiuham.dotmark.ui.glass.GlassScreen
import dev.tonatiuham.dotmark.ui.glass.glassTintFor
import dev.tonatiuham.dotmark.ui.morph.LocalMorphHost
import dev.tonatiuham.dotmark.ui.morph.LocalOriginsShown
import dev.tonatiuham.dotmark.ui.morph.MorphFace
import dev.tonatiuham.dotmark.ui.morph.MorphKey
import dev.tonatiuham.dotmark.ui.morph.morphSource
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.motion.ProvideRubberBandOverscroll
import dev.tonatiuham.dotmark.ui.motion.Springs
import dev.tonatiuham.dotmark.ui.motion.motionSpring
import dev.tonatiuham.dotmark.ui.nav.CapsuleWidth
import dev.tonatiuham.dotmark.ui.nav.ControlsPlacement
import dev.tonatiuham.dotmark.ui.nav.GlassCircleButton
import dev.tonatiuham.dotmark.ui.nav.NavForm
import dev.tonatiuham.dotmark.ui.nav.SectionCapsule
import dev.tonatiuham.dotmark.ui.nav.SectionIndicatorState
import dev.tonatiuham.dotmark.ui.nav.SectionMotion
import dev.tonatiuham.dotmark.ui.nav.TITLE_BLOCK_DP
import dev.tonatiuham.dotmark.ui.nav.controlsPlacement
import dev.tonatiuham.dotmark.ui.nav.sectionMotion
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Spacing

/** Test tag of the screen title, the first item of the list. */
internal const val SHELL_TITLE_TAG = "screenTitle"

/**
 * Bottom content padding of the list: the "+" (`AddButtonSize`), its `space.lg` margin, a `space.lg` gap above it and the
 * navigation-bar inset, so the "+" never covers the last row (spec 14 section 4). It clears only the "+": the capsule
 * floats over the rows' end side like the circles (spec 17 §3.6, ADR-225, which
 * modifies ADR-170). It is the same on one and two panes.
 */
internal fun listBottomPadding(navigationBarBottom: Dp): Dp = AddButtonSize + Spacing.lg + Spacing.lg + navigationBarBottom

/**
 * From the thumb-side edge to the section capsule and the circles (NAV-28, ADR-234): their axis, 18 + 52 / 2 = 44 dp from
 * the edge, is that of the 56 dp "+" on its `space.lg` margin (16 + 56 / 2).
 */
internal val ControlsEdge = 18.dp

/**
 * Trial "controls column" (ADR-249, A prueba; not in the specs until the user picks it): on one pane the list ends before
 * the controls' own column, their 52 dp width, their 18 dp edge distance and a 12 dp gap, so nothing passes under them.
 */
internal val ControlsColumn: Dp = ControlsEdge + CapsuleWidth + Spacing.md

/** Test tag of the scrolling list. */
internal const val SHELL_LIST_TAG = "entryList"

/**
 * The persistent frame of every entry screen (spec 14 section 3.1, spec 17 §4.3, UI-SPEC "Shell"): the full-screen list
 * with the title of the shown [section] as its first item and no bottom bar or top app bar, and, drawn after it as siblings
 * outside the rubber-band node, the [banners] slot at the top (the list's top padding clears it), the section capsule above
 * the "+" at the bottom corner of the [thumbSide], the [popover] slot ("Más", with its scrim) above them, and [overlays]
 * (sheets, notices) on top. The frame is
 * composed once and survives a change of section: only the list is animated. [section] is an immutable snapshot of what the
 * rows read; the list slot is one `AnimatedContent` keyed by [sectionScreen], so a change of section slides the list
 * vertically by the order of [form] (or fades, for a screen that is not a section; [sectionMotion]), unless a full screen
 * is over it, while the frame, the
 * glass source, the capsule, the "+", the banners and the overlays stay still, and a change of rows inside the same section
 * starts no transition. Each list composes its own scroll state, a returning section starts at the top, and the outgoing
 * list keeps showing its own snapshot until it has left ([list] and [title] read only the snapshot they are given).
 *
 * With [showRail] (one pane) the frame shows the [SectionCapsule] (spec 17 §3.2, D14): 18 dp from the thumb-side edge, its
 * bottom 12 dp above the "+", which keeps its own 16 dp margin, on the same axis (ADR-234). Its pill is [indicator], hoisted in AppRoot;
 * a segment calls [onSection] and "Más" calls [onMore]. The frame also shows the two 52 dp glass circles Configuración
 * ([onSettings]) and Filtros ([onFilter], with the accent dot and the state "Filtro activo" while [filterActive]),
 * Configuración above Filtros with a `space.md` gap, on the same axis (spec 17 §3.2, D12, ADR-174). Where they go
 * follows [controlsPlacement] of the frame's measured height, `listTop` and the navigation-bar inset: at the very top of the
 * controls' column, level with the title (top edge at `listTop`, ADR-250 (b)), in their own group that slides off the top
 * edge; at the top of the bottom
 * column, 12 dp above the capsule, when the window is too short for that (ADR-231); or not at all when even that column
 * does not fit (ADR-232). The list keeps no room for them: it starts right under the title, and at rest the circles may be
 * over the first card (spec 17 §3.6, ADR-249 (a)).
 *
 * The circles, the capsule and "+" hide when the active list scrolls down and return when it scrolls up or stops (LAY-03,
 * spec 17 §3.4); a list that scrolls only through its bottom padding behaves as any list (ADR-171). The list's bottom
 * padding clears only the "+" ([listBottomPadding], ADR-225). The [popover] is drawn after the circles and the bottom stack
 * and before [overlays], so its scrim covers the list, the capsule, the circles and the "+" while the sheets and notices stay
 * above it (layer order list, banners, circles, bottom stack, scrim, popover, sheets, notices; RESEARCH Pattern 4). While
 * [menuOpen], the controls hiding on a scroll call [onMenuDismiss]: the popover closes with the capsule (D8, spec 17 §3.4).
 * While [backgroundHidden] is true (a sheet, the popover or the discard panel is open) the list, banners, circles, capsule
 * and "+" are hidden from accessibility services. With
 * [writesEnabled] false (a read-only file, ADR-148) the "+" is disabled; every other control stays as it is. [thumbSide]
 * puts the circles at the top end or start and the capsule and the "+" at the bottom end ([ThumbSide.End]) or the bottom
 * start ([ThumbSide.Start], "Modo zurdo"), in the same order and with the same gaps, each aligned to that side; the
 * segments keep their order; nothing else in the frame changes side (D-11, ADR-226). With [showRail] false (the inner
 * screen, where the sidebar holds these controls, spec 17 §3.3) there are no circles and no capsule and the stack is only
 * the "+".
 *
 * With [grown] the [section] is a day that came out of its cell of the calendar (spec 18 section 3.4 row 13): its list is a
 * full screen over the lists and under the controls, and the one it came out over stays there until it is covered. Then
 * [below] is under it, the section back leads to.
 *
 * With a [scrollRequest] the list of the shown section brings that item into view (spec 12 §3, UI-SPEC P-11) and then calls
 * [onScrolled] with it: an item that is already wholly in view does not move; any other one is placed at once, not animated,
 * with its top one title block and `space.sm` (60 dp) below the top of the list's content, clear of the circles at the
 * title's height. A list that is leaving, or a day over the lists, never takes it.
 */
@Composable
fun <T> ListFrame(
    section: T,
    sectionScreen: (T) -> Screen,
    form: NavForm,
    title: (T) -> String,
    filterActive: Boolean,
    indicator: SectionIndicatorState,
    onSection: (ListScreen) -> Unit,
    onMore: () -> Unit,
    onFilter: () -> Unit,
    onSettings: () -> Unit,
    onAdd: () -> Unit,
    banners: @Composable ColumnScope.() -> Unit,
    list: LazyListScope.(T) -> Unit,
    overlays: @Composable BoxScope.() -> Unit,
    modifier: Modifier = Modifier,
    menuOpen: Boolean = false,
    onMenuDismiss: () -> Unit = {},
    popover: @Composable BoxScope.() -> Unit = {},
    writesEnabled: Boolean = true,
    backgroundHidden: Boolean = false,
    thumbSide: ThumbSide = ThumbSide.End,
    showRail: Boolean = true,
    grown: GrownDay? = null,
    below: T? = null,
    scrollRequest: ListScrollRequest? = null,
    onScrolled: (ListScrollRequest) -> Unit = {},
) {
    val colors = LocalDotmarkColors.current
    // While a sheet, the "Más" popover or the "Ver qué pasó" panel is open, the list, the banners, the capsule and the "+" are
    // behind it: a screen reader must not focus or activate them (the overlays are in-window, not separate windows).
    val behind = if (backgroundHidden) Modifier.semantics { hideFromAccessibility() } else Modifier
    // One hide-on-scroll state for the frame; it reads the scroll state of the active list, which that list publishes.
    val activeList = remember { ActiveList() }
    val thresholdPx = with(LocalDensity.current) { HideScrollThreshold.toPx() }
    val hide = remember(thresholdPx) {
        HideOnScrollState(thresholdPx) { activeList.state?.let { it.canScrollForward || it.canScrollBackward } ?: false }
    }
    // A section change always reveals the controls: the list that hid them is leaving (spec 17 §3.4, Pitfall 3).
    LaunchedEffect(sectionScreen(section)) { hide.show() }
    // The popover hides with the capsule: when a scroll hides the controls while it is open, it closes (D8, spec 17 §3.4).
    val dismissMenu by rememberUpdatedState(onMenuDismiss)
    val controlsShown = hide.shown
    LaunchedEffect(controlsShown, menuOpen) {
        if (!controlsShown && menuOpen) dismissMenu()
    }
    val reduceMotion = LocalReduceMotion.current
    val transform = sectionTransform()
    val host = LocalMorphHost.current
    val shownScreen = sectionScreen(section)
    // The last snapshot each screen showed, so a list that slides out keeps its own rows (RESEARCH Pitfall 2). A plain map
    // written during composition on purpose: it is read only by the composition of the list that is leaving, which never
    // needs to be invalidated by it. Screens that are no longer on screen are dropped once the change has ended.
    val snapshots = remember { HashMap<Screen, T>() }
    if (below != null) snapshots[sectionScreen(below)] = below
    snapshots[shownScreen] = section
    val dayViews = remember(host) { DayViews(host) }
    val days = dayViews.follow(grown)
    val dayFlies = days.any { host?.isMorphing(it.key) == true }
    // What the lists slide between: the screen shown or, under a day, what is there.
    val lastListed = remember { LastListed() }
    val listed = when {
        grown == null -> shownScreen
        below != null && host?.isAtRest(MorphKey.Day(grown.day.date)) == true -> sectionScreen(below)
        else -> lastListed.screen
    }
    lastListed.screen = listed
    // The glass of a day in flight is over the list under it, which is recorded for it only meanwhile. It has its own source:
    // the day is in the one of the controls, and a glass over what it is in would draw itself.
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navigationBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // The banner stack is an overlay, so the list clears it: its top padding is the bottom edge of the banners (which
    // include the status-bar inset) plus a gap, and never less than the status-bar inset (UI-SPEC "Shell").
    var bannersBottomPx by remember { mutableIntStateOf(0) }
    val bannersBottom = with(LocalDensity.current) { bannersBottomPx.toDp() }
    val listTop = if (bannersBottom > statusBarTop) bannersBottom + Spacing.sm else statusBarTop
    // Where the Configuración and Filtros circles go, from the frame's measured height (ADR-231, ADR-232). They exist only
    // with [showRail] (one pane); until the frame is measured the height is 0, so they are HIDDEN for that first frame.
    var frameHeightPx by remember { mutableIntStateOf(0) }
    val frameHeight = with(LocalDensity.current) { frameHeightPx.toDp() }
    val placement = if (showRail) controlsPlacement(frameHeight.value, listTop.value, navigationBarBottom.value) else ControlsPlacement.HIDDEN
    val scrolled by rememberUpdatedState(onScrolled)
    val requestTopPx = with(LocalDensity.current) { (TITLE_BLOCK_DP.dp + Spacing.sm).roundToPx() }
    // One list, whatever it is in: the ones that slide or the view of a day.
    val entryList: @Composable (Screen) -> Unit = { listScreen ->
        // The shown section reads the current snapshot; a list that is leaving keeps the last one it showed.
        val shown = if (listScreen == shownScreen) section else snapshots[listScreen] ?: section
        // Each list owns its scroll state: a new section starts at the top, a configuration change keeps it.
        val listState = rememberLazyListState()
        if (listScreen == shownScreen) SideEffect { activeList.state = listState }
        if (listScreen == shownScreen && scrollRequest != null) {
            LaunchedEffect(scrollRequest, listState) {
                // The next frame, so the layout read is the one of the items this composition asked for.
                withFrameNanos { }
                listState.bringIntoView(scrollRequest, requestTopPx)
                scrolled(scrollRequest)
            }
        }
        ProvideRubberBandOverscroll {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(hide.nestedScrollConnection)
                    .testTag(SHELL_LIST_TAG)
                    .then(behind),
                // Trial: on one pane the thumb side leaves the controls' column empty (ControlsColumn).
                contentPadding = PaddingValues(
                    start = if (showRail && thumbSide == ThumbSide.Start) ControlsColumn else Spacing.lg,
                    end = if (showRail && thumbSide == ThumbSide.End) ControlsColumn else Spacing.lg,
                    top = listTop,
                    bottom = listBottomPadding(navigationBarBottom),
                ),
            ) {
                item(key = "screen-title", contentType = "screen-title") {
                    Text(
                        text = title(shown),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = Spacing.md)
                            .testTag(SHELL_TITLE_TAG)
                            .semantics { heading() },
                    )
                }
                list(shown)
            }
        }
    }
    GlassScreen(
        modifier = modifier.fillMaxSize().background(colors.background),
        list = { listModifier ->
            // The glass source is this container, which does not move, so the floating glass blurs both lists mid-slide.
            // The transition runs on the screen, not on the snapshot: new rows of the same screen (they are projected off
            // the main thread and arrive a few frames after the screen changed) must neither start a transition nor cut
            // the one that is running.
            val transition = updateTransition(listed, label = "sectionList")
            if (transition.currentState == transition.targetState && !transition.isRunning) {
                SideEffect { snapshots.keys.retainAll { it == shownScreen || it == listed || days.any { day -> day.day == it } } }
            }
            Box(listModifier) {
                transition.AnimatedContent(
                    modifier = Modifier
                        .fillMaxSize()
                        .underDay(grown, host),
                    transitionSpec = {
                        val (from, to) = initialState to targetState
                        val still = from == null || to == null || days.isNotEmpty() || host?.isFullScreenShown == true
                        if (still) NoMotion else transform(sectionMotion(from, to, form, reduceMotion))
                    },
                    contentAlignment = Alignment.TopStart,
                ) { listScreen ->
                    if (listScreen != null) entryList(listScreen)
                }
                DaySurfaces(days) { day -> entryList(day) }
            }
        },
        overlays = {
            Box(Modifier.fillMaxSize().onSizeChanged { frameHeightPx = it.height }) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .onSizeChanged { bannersBottomPx = it.height }
                        .statusBarsPadding()
                        .padding(horizontal = Spacing.lg)
                        .overDay(dayFlies, host)
                        .then(behind),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    content = banners,
                )
                // Configuración above Filtros (spec 17 §3.2, D12); the same two circles in either place.
                val circles: @Composable (Modifier) -> Unit = { circlesModifier ->
                    Column(circlesModifier, verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        GlassCircleButton(
                            description = DESCRIPTION_SETTINGS,
                            onClick = onSettings,
                            icon = DrawScope::drawSettingsIcon,
                            modifier = Modifier.morphSource(MorphKey.Settings),
                        )
                        GlassCircleButton(
                            description = DESCRIPTION_FILTER,
                            onClick = onFilter,
                            icon = DrawScope::drawFilterListIcon,
                            // Over the capsule there is no room under it for what it opens (spec 18 §6).
                            modifier = Modifier.morphSource(MorphKey.Filter, growsUp = placement == ControlsPlacement.ABOVE_CAPSULE),
                            stateDescription = if (filterActive) STATE_FILTER_ACTIVE else null,
                            dot = filterActive,
                        )
                    }
                }
                // Controls that a scroll hides are nowhere for what they opened to go back to, from the first frame.
                val originsShown = remember(hide) { { hide.shown } }
                CompositionLocalProvider(LocalOriginsShown provides originsShown) {
                    // TOP: at the very top of the controls' column, level with the title (ADR-250 (b)), 18 dp from the thumb-side
                    // edge, in their own group that slides off the top edge. The top padding is inside the visibility so the slide
                    // of its full height takes the circles off screen.
                    if (placement == ControlsPlacement.TOP) {
                        AnimatedVisibility(
                            visible = hide.shown,
                            modifier = Modifier.align(if (thumbSide == ThumbSide.Start) Alignment.TopStart else Alignment.TopEnd),
                            enter = circlesEnter(),
                            exit = circlesExit(),
                        ) {
                            circles(Modifier.padding(top = listTop).edgePadding(thumbSide, ControlsEdge).then(behind))
                        }
                    }
                    // The padding is inside the visibility so the slide of its full height takes the stack off screen.
                    AnimatedVisibility(
                        visible = hide.shown,
                        modifier = Modifier.align(if (thumbSide == ThumbSide.Start) Alignment.BottomStart else Alignment.BottomEnd),
                        enter = railEnter(),
                        exit = railExit(),
                    ) {
                        Column(
                            modifier = Modifier.navigationBarsPadding().padding(vertical = Spacing.lg).overDay(dayFlies, host).then(behind),
                            horizontalAlignment = if (thumbSide == ThumbSide.Start) Alignment.Start else Alignment.End,
                        ) {
                            // ABOVE_CAPSULE (ADR-231): the circles join the top of the bottom stack, 18 dp from the edge, 12 dp above the
                            // capsule, so they hide and return with it.
                            if (placement == ControlsPlacement.ABOVE_CAPSULE) {
                                circles(Modifier.edgePadding(thumbSide, ControlsEdge))
                                Spacer(Modifier.height(Spacing.md))
                            }
                            // The capsule 18 dp from the edge, 12 dp above the "+", which keeps its 16 dp margin: one axis (ADR-234). On
                            // the inner screen the sidebar holds the sections (spec 17 §3.3) and only "+" stays here.
                            if (showRail) {
                                SectionCapsule(
                                    shown = shownScreen,
                                    indicator = indicator,
                                    onSection = onSection,
                                    onMore = onMore,
                                    modifier = Modifier.edgePadding(thumbSide, ControlsEdge),
                                    thumbSide = thumbSide,
                                )
                                Spacer(Modifier.height(Spacing.md))
                            }
                            AddButton(
                                onClick = onAdd,
                                enabled = writesEnabled,
                                modifier = Modifier.edgePadding(thumbSide, Spacing.lg).morphSource(MorphKey.Plus, face = rememberPlusFace()),
                            )
                        }
                    }
                }
                // The "Más" popover and its scrim: above the list, the circles, the capsule and the "+", below the sheets.
                popover()
                overlays()
            }
        },
    )
}

/** An item of the shown list to bring into view: its [index] among the list's items and its [key] (spec 12 §3). */
data class ListScrollRequest(val index: Int, val key: String)

/**
 * Brings the item of [request] into view: nothing moves when it is wholly between the top of the list's content and the
 * bottom of the list; otherwise it is placed at once with its top [topPx] below the top of the content (UI-SPEC P-11).
 */
private suspend fun LazyListState.bringIntoView(request: ListScrollRequest, topPx: Int) {
    val layout = layoutInfo
    val item = layout.visibleItemsInfo.firstOrNull { it.index == request.index && it.key == request.key }
    val whole = item != null && item.offset >= 0 && item.offset + item.size <= layout.viewportEndOffset
    if (!whole) scrollToItem(request.index, -topPx)
}

/** The scroll state of the list the frame shows now; the outgoing list of a change never replaces it. */
private class ActiveList {
    var state: LazyListState? by mutableStateOf(null)
}

/** What the lists showed last. */
private class LastListed {
    var screen: Screen? = null
}

/**
 * The content transform of each [SectionMotion] (spec 17 §4.3, UI-SPEC P-15): a slide with `spring.snappy` by a quarter of
 * the content height, the new list entering from below ([SectionMotion.SLIDE_FROM_BELOW], the old one leaving upward) or
 * from above, under a `motion.fade` cross-fade; a `motion.fade` for a change that is not between sections; a
 * `motion.fade.reduced` with reduce motion. The content is clipped to its pane, so a slide never draws over the sidebar.
 */
@Composable
internal fun sectionTransform(): (SectionMotion) -> ContentTransform {
    val slide = motionSpring<IntOffset>(Springs.snappy)
    return { motion -> sectionContentTransform(motion, slide) }
}

/** A change that is not seen, under a full screen: nothing moves. */
internal val NoMotion = ContentTransform(EnterTransition.None, ExitTransition.None)

private fun sectionContentTransform(motion: SectionMotion, slide: FiniteAnimationSpec<IntOffset>): ContentTransform {
    val (enter, exit) = when (motion) {
        SectionMotion.SLIDE_FROM_BELOW, SectionMotion.SLIDE_FROM_ABOVE -> {
            val way = if (motion == SectionMotion.SLIDE_FROM_BELOW) 1 else -1
            Pair(
                slideInVertically(slide) { height -> way * height / SLIDE_OFFSET_DIVISOR } + fadeIn(tween(MotionTokens.FADE_MS)),
                slideOutVertically(slide) { height -> -way * height / SLIDE_OFFSET_DIVISOR } + fadeOut(tween(MotionTokens.FADE_MS)),
            )
        }
        SectionMotion.FADE -> Pair(fadeIn(tween(MotionTokens.FADE_MS)), fadeOut(tween(MotionTokens.FADE_MS)))
        SectionMotion.FADE_REDUCED -> Pair(fadeIn(tween(MotionTokens.FADE_REDUCED_MS)), fadeOut(tween(MotionTokens.FADE_REDUCED_MS)))
    }
    return ContentTransform(targetContentEnter = enter, initialContentExit = exit, sizeTransform = SizeTransform(clip = true))
}

/** The slide offset is a quarter of the content height (UI-SPEC P-15). */
private const val SLIDE_OFFSET_DIVISOR = 4

/** The bottom stack (capsule and "+") comes back sliding in with `spring.bouncy`; with reduce motion, a `motion.fade.reduced` fade. */
@Composable
internal fun railEnter() =
    if (LocalReduceMotion.current) {
        fadeIn(tween(MotionTokens.FADE_REDUCED_MS))
    } else {
        slideInVertically(animationSpec = motionSpring<IntOffset>(Springs.bouncy)) { fullHeight -> fullHeight }
    }

/** The bottom stack (capsule and "+") leaves sliding off the bottom edge with `spring.bouncy`; with reduce motion, a fade. */
@Composable
internal fun railExit() =
    if (LocalReduceMotion.current) {
        fadeOut(tween(MotionTokens.FADE_REDUCED_MS))
    } else {
        slideOutVertically(animationSpec = motionSpring<IntOffset>(Springs.bouncy)) { fullHeight -> fullHeight }
    }

/**
 * The circles under the title come back sliding down from the top edge with `spring.bouncy` (UI-SPEC P-17, spec 17 §3.4);
 * with reduce motion, a `motion.fade.reduced` fade.
 */
@Composable
internal fun circlesEnter() =
    if (LocalReduceMotion.current) {
        fadeIn(tween(MotionTokens.FADE_REDUCED_MS))
    } else {
        slideInVertically(animationSpec = motionSpring<IntOffset>(Springs.bouncy)) { fullHeight -> -fullHeight }
    }

/** The circles under the title leave sliding off the top edge with `spring.bouncy`; with reduce motion, a fade. */
@Composable
internal fun circlesExit() =
    if (LocalReduceMotion.current) {
        fadeOut(tween(MotionTokens.FADE_REDUCED_MS))
    } else {
        slideOutVertically(animationSpec = motionSpring<IntOffset>(Springs.bouncy)) { fullHeight -> -fullHeight }
    }

/** [edge] of padding on the thumb side only: the end for [ThumbSide.End], the start for [ThumbSide.Start] (D-11). */
private fun Modifier.edgePadding(thumbSide: ThumbSide, edge: Dp): Modifier =
    if (thumbSide == ThumbSide.Start) padding(start = edge) else padding(end = edge)

/** What the "+" shows and the composer it becomes does not: its accent and its icon (spec 18 section 3.4 row 1). */
@Composable
private fun rememberPlusFace(): MorphFace {
    val colors = LocalDotmarkColors.current
    return remember(colors) {
        MorphFace(tint = glassTintFor(colors, accentTint = true), iconSize = IconSize) { alpha ->
            drawAddIcon(colors.onAccent.copy(alpha = alpha), IconStroke.toPx())
        }
    }
}
