package dev.tonatiuham.dotmark.ui.filter

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.domain.projection.DayFilter
import dev.tonatiuham.dotmark.domain.projection.MonthGroup
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.ui.layout.IconSize
import dev.tonatiuham.dotmark.ui.layout.IconStroke
import dev.tonatiuham.dotmark.ui.layout.STATE_FILTER_ACTIVE
import dev.tonatiuham.dotmark.ui.layout.drawFilterListIcon
import dev.tonatiuham.dotmark.ui.motion.FullSpeed
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.motion.Springs
import dev.tonatiuham.dotmark.ui.motion.motionSpring
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Spacing
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Test tag of the "Filtros" row of the sidebar's Tags block. */
internal const val NAV_FILTERS_TAG = "navFilters"

/** Test tags of the inline copy of the filter options; distinct from the sheet's, as both can be on screen (Pattern 6). */
internal const val INLINE_INCLUDE_TAG_PREFIX = "inlineInclude:"
internal const val INLINE_EXCLUDE_TAG_PREFIX = "inlineExclude:"
internal const val INLINE_GROUP_TAG = "inlineGroup"

/** Test tag of the «Día» block of the inline filter: this prefix plus what [DayFilterBlock] adds to its own tags. */
internal const val INLINE_DAY_TAG_PREFIX = "inlineDay:"

/** The label of the row (spec 17 section 4.5, UI-SPEC "Copywriting Contract") and its spoken states (P-10). */
internal const val LABEL_FILTERS = "Filtros"
internal const val STATE_COLLAPSED = "Plegado"
internal const val STATE_EXPANDED = "Desplegado"

/** The 48 dp height of the row and size of its icon box (spec 01 section 6). */
private val RowTarget = 48.dp

/**
 * The inline filter of the sidebar (spec 17 section 3.3, D7, ADR-224; UI-SPEC "Inline filter in the Tags block"): a 48 dp
 * "Filtros" row that is one toggle, with the label at the start and the filter_list icon at the end (a round `selection`
 * fill while expanded, the accent dot while [filterActive]). Collapsed by default; expanded, it unfolds below it the shared
 * [FilterOptions] of the filter sheet for [filter], [days] and [grouped], over the [available] tags of the file. Every choice is
 * reported at once to [onChange] as the filter, the day and the group mode [FilterSelection] gives for it, so the result is the
 * one the sheet would give; there is no "Aplicar filtro", and there is no draft either: the selection is built from the applied
 * values each time. With [showDays] the «Día» block comes first (ADR-264 D-04, ADR-224), and [today] and [entryDays] are what
 * its calendar needs; a day opened from «Fechas» has none of it (D-20), so [days] is ignored and reported as null then. The
 * block is kept per [blockKey] (the view key of the screen shown): another list has its own state, and a first tap that was
 * waiting never goes to it. The row is read "Filtros" with the state "Plegado" or "Desplegado", plus
 * "Filtro activo" while the filter is active. Without [enabled] (the settings or the ritual are shown, screens with no filter)
 * the row is folded, drawn in `textDim` and ignores taps (R-7, ADR-230). It never writes to the file.
 */
@Composable
internal fun InlineFilter(
    available: List<String>,
    filter: TagFilter,
    grouped: Boolean,
    filterActive: Boolean,
    enabled: Boolean,
    tagColor: (String) -> Color,
    onChange: (TagFilter, DayFilter?, Boolean) -> Unit,
    today: LocalDate,
    entryDays: List<MonthGroup>,
    modifier: Modifier = Modifier,
    days: DayFilter? = null,
    showDays: Boolean = false,
    blockKey: Any = Unit,
) {
    val colors = LocalDotmarkColors.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    // R-7: on a screen with no filter the row folds and stays folded when a list is shown again.
    LaunchedEffect(enabled) { if (!enabled) expanded = false }
    val open = expanded && enabled
    val state = (if (open) STATE_EXPANDED else STATE_COLLAPSED) + if (filterActive) ", $STATE_FILTER_ACTIVE" else ""
    Column(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = RowTarget)
                .testTag(NAV_FILTERS_TAG)
                .semantics { stateDescription = state }
                .toggleable(value = open, enabled = enabled, role = Role.Button, onValueChange = { expanded = it }),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = LABEL_FILTERS,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) colors.textPrimary else colors.textDim,
                modifier = Modifier.weight(1f).padding(start = Spacing.md),
            )
            Box(Modifier.size(RowTarget), contentAlignment = Alignment.Center) {
                if (open) {
                    Box(Modifier.size(RowTarget - Spacing.xs * 2).background(colors.selection, CircleShape))
                }
                Canvas(Modifier.size(IconSize)) {
                    drawFilterListIcon(if (enabled) colors.textSecondary else colors.textDim, IconStroke.toPx())
                }
                if (filterActive) {
                    // The accent dot of an active filter, as on the Filtros circle (UI-SPEC accent list, item 5).
                    Canvas(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = Spacing.sm, end = Spacing.sm)
                            .size(8.dp),
                    ) { drawCircle(colors.accent) }
                }
            }
        }
        val selection = FilterSelection.from(filter, grouped, days.takeIf { showDays })
        val change = { next: FilterSelection -> onChange(next.toFilter(available), next.days.takeIf { showDays }, next.grouped) }
        Unfolding(open) {
            FilterOptions(
                available = available,
                selection = selection,
                tagColor = tagColor,
                onChange = change,
                includeTagPrefix = INLINE_INCLUDE_TAG_PREFIX,
                excludeTagPrefix = INLINE_EXCLUDE_TAG_PREFIX,
                groupTag = INLINE_GROUP_TAG,
                modifier = Modifier.padding(bottom = Spacing.sm),
                dayBlock = if (RED_STUB && showDays) {
                    {
                        // Under the view key, so another list never gets the unfolded calendar or the tap that was waiting.
                        key(blockKey) {
                            DayFilterBlock(
                                days = selection.days,
                                onChange = { change(selection.chooseDay(it)) },
                                onSet = { change(selection.withDay(it)) },
                                today = today,
                                entryDays = entryDays,
                                tagPrefix = INLINE_DAY_TAG_PREFIX,
                                inset = Spacing.md,
                            )
                        }
                    }
                } else {
                    null
                },
                inset = Spacing.md,
            )
        }
    }
}

/**
 * [content] unfolds downwards from under what is above it when [open], and folds back, with `spring.snappy` and a fade (spec
 * 18 section 4.3); with reduce motion it takes its place at once and only fades. What is already open when it is composed
 * is open with no animation. [onSettled], when it is given, is called once each time it has finished unfolding after being
 * folded (not for one that was open from the start): the popover of the filter brings the calendar into view then (P-10).
 */
@Composable
internal fun ColumnScope.Unfolding(open: Boolean, onSettled: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val reduceMotion = LocalReduceMotion.current
    val shown = if (reduceMotion) {
        val state = remember { SeekableTransitionState(open) }
        LaunchedEffect(open) { withContext(FullSpeed) { state.animateTo(open) } }
        rememberTransition(state, label = "inline filter")
    } else {
        updateTransition(open, label = "inline filter")
    }
    if (onSettled != null) {
        val was = remember { mutableStateOf(open) }
        LaunchedEffect(open) {
            val wasOpen = was.value
            was.value = open
            if (open && !wasOpen) {
                snapshotFlow { shown.currentState && !shown.isRunning }.first { it }
                onSettled()
            }
        }
    }
    val fade = if (reduceMotion) MotionTokens.FADE_REDUCED_MS else MotionTokens.FADE_MS
    val spring = motionSpring<IntSize>(Springs.snappy)
    shown.AnimatedVisibility(
        visible = { it },
        enter = fadeIn(tween(fade)) + if (reduceMotion) EnterTransition.None else expandVertically(spring, expandFrom = Alignment.Top),
        exit = fadeOut(tween(fade)) + if (reduceMotion) ExitTransition.None else shrinkVertically(spring, shrinkTowards = Alignment.Top),
    ) { content() }
}

/** Compile stub of the RED commit: the day block of the sidebar is not drawn yet. */
private const val RED_STUB = false
