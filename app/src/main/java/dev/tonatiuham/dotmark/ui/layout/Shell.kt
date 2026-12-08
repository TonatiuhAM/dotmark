package dev.tonatiuham.dotmark.ui.layout

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import dev.tonatiuham.dotmark.ui.glass.GlassScreen
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.motion.ProvideRubberBandOverscroll
import dev.tonatiuham.dotmark.ui.motion.Springs
import dev.tonatiuham.dotmark.ui.motion.motionSpring
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Spacing

/** Test tag of the screen title, the first item of the list. */
internal const val SHELL_TITLE_TAG = "screenTitle"

/** Gap between the rail and the "+" in the bottom-end column (UI-SPEC Spacing, `space.sm`). */
internal val RailStackGap = Spacing.sm

/**
 * Bottom content padding of the list: the whole bottom-end stack (rail, gap and "+"), `space.lg` and the
 * navigation-bar inset, so neither the "+" nor the rail covers the last row (spec 14 section 4).
 */
internal fun listBottomPadding(navigationBarBottom: Dp, withRail: Boolean = true): Dp =
    (if (withRail) ActionRailHeight + RailStackGap else 0.dp) + AddButtonSize + Spacing.lg + navigationBarBottom

/** Test tag of the scrolling list. */
internal const val SHELL_LIST_TAG = "entryList"

/**
 * The closed-fold shell of every entry screen (spec 14 section 3.1, UI-SPEC "Shell"): the full-screen list with the
 * screen [title] as its first item and no bottom bar or top app bar, and, drawn after it as siblings outside the
 * rubber-band node, the [banners] slot at the top (the list's top padding clears it), the rail above the "+" at the bottom corner of the [thumbSide], and [overlays] (scrim,
 * menus, sheets, notices) on top. The rail and "+" hide when the list scrolls down and return when it scrolls up or
 * stops (LAY-03). The list's bottom padding is the height of the rail, the gap and the "+", `space.lg` and the
 * navigation-bar inset ([listBottomPadding]), so the last row is never covered by the "+" or the rail. While
 * [backgroundHidden] is true (a sheet, the menu or the discard panel is open) the list, banners, rail and "+" are hidden
 * from accessibility services. With
 * [writesEnabled] false (a read-only file, ADR-148) the "+" is disabled; every other control stays as it is. [thumbSide]
 * puts the rail and the "+" at the bottom end ([ThumbSide.End]) or the bottom start ([ThumbSide.Start], "Modo zurdo"), in
 * the same order and with the same gap, the stack aligned to that side; nothing else in the shell changes side (D-11). With
 * [showRail] false (the inner screen, where the rail is in the navigation panel, C-04, ADR-211, R2) the stack is only the "+" and
 * the list's bottom padding clears only it.
 */
@Composable
fun Shell(
    title: String,
    listState: LazyListState,
    filterActive: Boolean,
    onScreens: () -> Unit,
    onFilter: () -> Unit,
    onSettings: () -> Unit,
    onAdd: () -> Unit,
    banners: @Composable ColumnScope.() -> Unit,
    list: LazyListScope.() -> Unit,
    overlays: @Composable BoxScope.() -> Unit,
    modifier: Modifier = Modifier,
    writesEnabled: Boolean = true,
    backgroundHidden: Boolean = false,
    thumbSide: ThumbSide = ThumbSide.End,
    showRail: Boolean = true,
) {
    val colors = LocalDotmarkColors.current
    // While a sheet, the screens menu or the "Ver qué pasó" panel is open, the list, the banners, the rail and the "+" are
    // behind it: a screen reader must not focus or activate them (the overlays are in-window, not separate windows).
    val behind = if (backgroundHidden) Modifier.semantics { hideFromAccessibility() } else Modifier
    val hide = rememberHideOnScroll(listState)
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navigationBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // The banner stack is an overlay, so the list clears it: its top padding is the bottom edge of the banners (which
    // include the status-bar inset) plus a gap, and never less than the status-bar inset (UI-SPEC "Shell").
    var bannersBottomPx by remember { mutableIntStateOf(0) }
    val bannersBottom = with(LocalDensity.current) { bannersBottomPx.toDp() }
    val listTop = if (bannersBottom > statusBarTop) bannersBottom + Spacing.sm else statusBarTop
    GlassScreen(
        modifier = modifier.fillMaxSize().background(colors.background),
        list = { listModifier ->
            ProvideRubberBandOverscroll {
                LazyColumn(
                    state = listState,
                    modifier = listModifier.nestedScroll(hide.nestedScrollConnection).testTag(SHELL_LIST_TAG).then(behind),
                    contentPadding = PaddingValues(
                        start = Spacing.lg,
                        end = Spacing.lg,
                        top = listTop,
                        bottom = listBottomPadding(navigationBarBottom, withRail = showRail),
                    ),
                ) {
                    item(key = "screen-title", contentType = "screen-title") {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = Spacing.md)
                                .testTag(SHELL_TITLE_TAG)
                                .semantics { heading() },
                        )
                    }
                    list()
                }
            }
        },
        overlays = {
            Box(Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .onSizeChanged { bannersBottomPx = it.height }
                        .statusBarsPadding()
                        .padding(horizontal = Spacing.lg)
                        .then(behind),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    content = banners,
                )
                // The padding is inside the visibility so the slide of its full height takes the stack off screen.
                AnimatedVisibility(
                    visible = hide.shown,
                    modifier = Modifier.align(if (thumbSide == ThumbSide.Start) Alignment.BottomStart else Alignment.BottomEnd),
                    enter = railEnter(),
                    exit = railExit(),
                ) {
                    Column(
                        modifier = Modifier.navigationBarsPadding().padding(Spacing.lg).then(behind),
                        horizontalAlignment = if (thumbSide == ThumbSide.Start) Alignment.Start else Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(RailStackGap),
                    ) {
                        // On the inner screen the rail lives in the navigation panel (C-04, ADR-211) and only "+" stays here.
                        if (showRail) {
                            ActionRail(
                                filterActive = filterActive,
                                onScreens = onScreens,
                                onFilter = onFilter,
                                onSettings = onSettings,
                            )
                        }
                        AddButton(onClick = onAdd, enabled = writesEnabled)
                    }
                }
                overlays()
            }
        },
    )
}

/** Rail and "+" come back sliding in with `spring.bouncy`; with reduce motion, a `motion.fade.reduced` fade. */
@Composable
internal fun railEnter() =
    if (LocalReduceMotion.current) {
        fadeIn(tween(MotionTokens.FADE_REDUCED_MS))
    } else {
        slideInVertically(animationSpec = motionSpring<IntOffset>(Springs.bouncy)) { fullHeight -> fullHeight }
    }

/** Rail and "+" leave sliding off the bottom end with `spring.bouncy`; with reduce motion, a fade. */
@Composable
internal fun railExit() =
    if (LocalReduceMotion.current) {
        fadeOut(tween(MotionTokens.FADE_REDUCED_MS))
    } else {
        slideOutVertically(animationSpec = motionSpring<IntOffset>(Springs.bouncy)) { fullHeight -> fullHeight }
    }
