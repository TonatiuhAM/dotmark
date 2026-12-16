package dev.tonatiuham.dotmark.ui.filter

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.domain.projection.DayFilter
import dev.tonatiuham.dotmark.domain.projection.DAY_LAST_SEVEN_LABEL
import dev.tonatiuham.dotmark.domain.projection.DAY_TODAY_LABEL
import dev.tonatiuham.dotmark.domain.projection.DAY_YESTERDAY_LABEL
import dev.tonatiuham.dotmark.domain.projection.MonthGroup
import dev.tonatiuham.dotmark.domain.projection.dayFilterLabel
import dev.tonatiuham.dotmark.ui.components.drawCalendarIcon
import dev.tonatiuham.dotmark.ui.layout.IconSize
import dev.tonatiuham.dotmark.ui.layout.IconStroke
import dev.tonatiuham.dotmark.ui.layout.RailButtonSize
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Area label of the day part of the filter (ADR-264 P-2). */
internal const val LABEL_DAY = "Día"

/** The label of the row that unfolds the calendar and the button that takes the day out of the draft (ADR-264 P-4, P-8). */
internal const val LABEL_OTHER_DAY = "Otro día o rango"
internal const val ACTION_REMOVE_DAY = "Quitar día"

/** Click label of an unselected shortcut chip; the selected one is read with [ACTION_REMOVE_FILTER_TAG] (UI-SPEC "Spoken strings"). */
internal const val ACTION_CHOOSE_DAY = "Elegir"

/** Test tags of the shortcut chips of the sheet: this prefix plus [DAY_SHORTCUT_IDS] of the chip. */
internal const val FILTER_DAY_TAG_PREFIX = "filterDay:"

/** The test tags of the toggle row and of «Quitar día»: the tag prefix of the block plus these. */
internal const val DAY_CALENDAR_TOGGLE_TAG = "calendar"
internal const val DAY_REMOVE_TAG = "remove"

/** The shortcut chips of the day part, in the order they are drawn (ADR-264 D-04) and the id each one has in a test tag. */
private val DayShortcuts: List<Triple<DayFilter, String, String>> = listOf(
    Triple(DayFilter.Today, "today", DAY_TODAY_LABEL),
    Triple(DayFilter.Yesterday, "yesterday", DAY_YESTERDAY_LABEL),
    Triple(DayFilter.LastSevenDays, "last7", DAY_LAST_SEVEN_LABEL),
)

/** What is brought into view with the row once the calendar has unfolded: its header, its weekday row and two weeks (P-10). */
private const val DAYS_PER_WEEK = 7
private const val FIRST_WEEKS_SHOWN = 2
private val WEEKDAY_ROW_HEIGHT = 16.dp

/** The 48 dp touch box of a chip and the 32 dp the chip itself is drawn with (spec 01 section 6, UI-SPEC "Shortcut chips"). */
private val Target = 48.dp
private val ChipHeight = 32.dp

/**
 * The «Día» block of the filter options (ADR-264 D-04, D-15, P-2 to P-8), top to bottom: the area label with «Quitar día» at
 * its end while a day is chosen, the shortcut chips «Hoy», «Ayer» and «Últimos 7 días», the row «Otro día o rango» and, under
 * it, the calendar of [DayRangeCalendar] unfolded. The chips are mutually exclusive, each drawn neutral (the selected one with
 * the `selection` fill) and with no accent; a tap reports the chip tapped to [onChange], and the shared rules of
 * [FilterSelection.chooseDay] decide that the selected one removes the day. The calendar and «Quitar día» report the day to
 * keep, or null, to [onSet]: a pick never toggles. The row is folded each time the block is composed anew, and its state is
 * saved over a configuration change. With a calendar pick applied a second line under the row says it. [tagPrefix] is the test
 * tag of this copy plus the id of the chip, so the sheet and the inline filter can be on screen together.
 *
 * With [bringIntoView] the row asks the scrolling surface that holds it to show it once the calendar has finished unfolding
 * (P-10); the sidebar does not scroll inside, so it does not use it. [inset] is the room the sidebar leaves at the sides of the label, the
 * chips and the row; the calendar never takes it, so it is as wide as the one of «Fechas» (P-11). Nothing here writes to the file.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DayFilterBlock(
    days: DayFilter?,
    onChange: (DayFilter) -> Unit,
    onSet: (DayFilter?) -> Unit,
    today: LocalDate,
    entryDays: List<MonthGroup>,
    tagPrefix: String,
    modifier: Modifier = Modifier,
    bringIntoView: Boolean = false,
    inset: Dp = 0.dp,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val requester = remember { BringIntoViewRequester() }
    var rowSize by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = inset), verticalAlignment = Alignment.CenterVertically) {
            AreaLabel(LABEL_DAY, Modifier.weight(1f))
            if (days != null) RemoveDayButton(onClick = { onSet(null) }, modifier = Modifier.testTag(tagPrefix + DAY_REMOVE_TAG))
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = inset),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            DayShortcuts.forEach { (shortcut, id, text) ->
                DayChoiceChip(
                    label = text,
                    selected = days == shortcut,
                    tag = tagPrefix + id,
                    onClick = { onChange(shortcut) },
                )
            }
        }
        CalendarToggleRow(
            open = open,
            valueLine = (days as? DayFilter.Range)?.let { dayFilterLabel(it, today) },
            onToggle = { open = it },
            modifier = Modifier
                .padding(top = Spacing.xs)
                .padding(horizontal = inset)
                .onSizeChanged { rowSize = it }
                .bringIntoViewRequester(requester)
                .testTag(tagPrefix + DAY_CALENDAR_TOGGLE_TAG),
        )
        // P-10: once the calendar has finished unfolding, the row and the first weeks under it are brought into view.
        val whenUnfolded: (() -> Unit)? = if (bringIntoView) {
            {
                val cell = rowSize.width / DAYS_PER_WEEK.toFloat()
                val below = with(density) { (RailButtonSize + WEEKDAY_ROW_HEIGHT).toPx() } + cell * FIRST_WEEKS_SHOWN
                scope.launch { requester.bringIntoView(Rect(0f, 0f, rowSize.width.toFloat(), rowSize.height + below)) }
            }
        } else {
            null
        }
        Unfolding(open, whenUnfolded) {
            DayRangeCalendar(days = days, today = today, entryDays = entryDays, onPick = onSet)
        }
    }
}

/** «Quitar día»: a text button, 48 dp tall, at the end of the area label row (P-8). */
@Composable
private fun RemoveDayButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .heightIn(min = Target)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = ACTION_REMOVE_DAY, style = MaterialTheme.typography.labelLarge, color = LocalDotmarkColors.current.textPrimary)
    }
}

/**
 * The row «Otro día o rango» (P-4): 48 dp at least, the whole row one toggle read with «Plegado» or «Desplegado», the label
 * and, under it, the [valueLine] of the pick that is applied; at the end the calendar icon in a 48 dp box with a round
 * `selection` fill while it is open. Its text wraps and is never cut.
 */
@Composable
private fun CalendarToggleRow(open: Boolean, valueLine: String?, onToggle: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalDotmarkColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Target)
            .semantics { stateDescription = if (open) STATE_EXPANDED else STATE_COLLAPSED }
            .toggleable(value = open, role = Role.Button, onValueChange = onToggle),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = LABEL_OTHER_DAY, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
            if (valueLine != null) {
                Text(text = valueLine, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
        }
        Box(Modifier.size(Target), contentAlignment = Alignment.Center) {
            if (open) Box(Modifier.size(Target - Spacing.xs * 2).background(colors.selection, CircleShape))
            Canvas(Modifier.size(IconSize)) { drawCalendarIcon(colors.textSecondary, IconStroke.toPx()) }
        }
    }
}

/** One shortcut chip: a selectable choice of 32 dp inside a 48 dp touch box, filled with `selection` when it is the day. */
@Composable
private fun DayChoiceChip(label: String, selected: Boolean, tag: String, onClick: () -> Unit) {
    val colors = LocalDotmarkColors.current
    val fade = tween<Color>(if (LocalReduceMotion.current) MotionTokens.FADE_REDUCED_MS else MotionTokens.FADE_MS)
    val fill by animateColorAsState(if (selected) colors.selection else Color.Transparent, fade, label = "dayChipFill")
    val text by animateColorAsState(if (selected) colors.textPrimary else colors.textSecondary, fade, label = "dayChipText")
    val shape = RoundedCornerShape(Radii.chip)
    Box(
        modifier = Modifier
            .heightIn(min = Target)
            .testTag(tag)
            .semantics(mergeDescendants = true) { this.selected = selected }
            .clickable(onClickLabel = if (selected) ACTION_REMOVE_FILTER_TAG else ACTION_CHOOSE_DAY, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = ChipHeight)
                .clip(shape)
                .background(fill)
                .border(1.dp, colors.overlay, shape)
                .padding(horizontal = Spacing.md),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = label, style = MaterialTheme.typography.labelLarge, color = text)
        }
    }
}
