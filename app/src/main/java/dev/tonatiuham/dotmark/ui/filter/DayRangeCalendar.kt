package dev.tonatiuham.dotmark.ui.filter

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.domain.projection.DayFilter
import dev.tonatiuham.dotmark.domain.projection.MonthGroup
import dev.tonatiuham.dotmark.domain.projection.dayFilterMonths
import dev.tonatiuham.dotmark.domain.projection.dayFilterOpeningMonth
import dev.tonatiuham.dotmark.domain.projection.dayFilterToText
import dev.tonatiuham.dotmark.domain.projection.daysIn
import dev.tonatiuham.dotmark.domain.projection.monthLabel
import dev.tonatiuham.dotmark.domain.projection.monthWeeks
import dev.tonatiuham.dotmark.domain.projection.originalDateLabel
import dev.tonatiuham.dotmark.domain.projection.pickDay
import dev.tonatiuham.dotmark.domain.projection.resolve
import dev.tonatiuham.dotmark.domain.projection.waitsForSecondTap
import dev.tonatiuham.dotmark.ui.layout.DESCRIPTION_NEXT_MONTH
import dev.tonatiuham.dotmark.ui.layout.DESCRIPTION_PREVIOUS_MONTH
import dev.tonatiuham.dotmark.ui.layout.MonthArrow
import dev.tonatiuham.dotmark.ui.layout.Weekdays
import dev.tonatiuham.dotmark.ui.layout.entryDayGlow
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.theme.DotmarkColors
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing
import java.time.LocalDate
import java.time.YearMonth

/**
 * Test tags of the calendar of the day filter: the cell of a day is this prefix plus its ISO date, the month label the other
 * one plus the month. They are not the ones of «Fechas» (`navDay:`), because both calendars can be on screen and the cells of
 * this one never carry a morph key (UI-SPEC "The inline filter").
 */
internal const val DAY_RANGE_DAY_TAG_PREFIX = "dayFilterDay:"
internal const val DAY_RANGE_MONTH_TAG_PREFIX = "dayFilterMonth:"
internal const val DAY_RANGE_HINT_TAG = "dayFilterHint"

/** The hint under the calendar: before any tap, and after the first one (ADR-264 P-7). */
internal const val HINT_PICK_DAY = "Toca un día; toca otro para elegir un rango."
internal const val HINT_PICK_SECOND_DAY = "Toca otro día para completar el rango."

/** What a cell says after its date, in this order (UI-SPEC "Spoken strings"). */
private const val STATE_TODAY = "hoy"
private const val STATE_HAS_ENTRIES = "con entradas"
private const val STATE_SINGLE_DAY = "seleccionado"
private const val STATE_RANGE_START = "inicio del rango"
private const val STATE_RANGE_END = "fin del rango"
private const val STATE_IN_RANGE = "dentro del rango"

/**
 * How much of `selection` the second layer under the first and the last day of a range has (ADR-264 «P-5 corregida»): half.
 * At full strength the number over it falls under the 4.5 to 1 that the contract asks for.
 */
private const val RANGE_END_LAYER_STRENGTH = 0.5f

/** The second layer of `selection` of the ends of a range, over the band that every day of the range has. */
internal fun rangeEndLayer(colors: DotmarkColors): Color = colors.selection.copy(alpha = colors.selection.alpha * RANGE_END_LAYER_STRENGTH)

/**
 * The calendar of the day filter (ADR-264 D-15, UI-SPEC P-5 to P-7): one month at a time, Monday first and never mirrored,
 * where any day can be tapped and the days of [entryDays] (any entry of the file, as «Fechas» counts them) carry the accent
 * circle of «Fechas». [days] is the day the filter holds; it is drawn as a band of `selection` with a stronger first and last
 * day, never accent. Each tap goes through the pure rule [pickDay] with the first tap that is waiting, and the pick it gives
 * is reported to [onPick]: the calendar never applies anything by itself.
 *
 * The waiting first tap is a `remember` value and is never saved. The month shown is saved as its ISO text and parsed with a
 * guard (a text that is not a month opens by the rule), kept inside the months [dayFilterMonths] says, and opened again by
 * [dayFilterOpeningMonth] when [days] changes by something other than a tap here (a shortcut, «Quitar día», the chip row).
 * Cells are a seventh of the width they get, square: the exception to the 48 dp minimum that «Fechas» already has.
 */
@Composable
internal fun DayRangeCalendar(
    days: DayFilter?,
    today: LocalDate,
    entryDays: List<MonthGroup>,
    onPick: (DayFilter.Range) -> Unit,
    modifier: Modifier = Modifier,
) {
    val resolved = days?.resolve(today)
    val months = dayFilterMonths(entryDays, today, resolved)
    val daysText = days?.let(::dayFilterToText) ?: ""
    var pending by remember { mutableStateOf<LocalDate?>(null) }
    // The text of the day the month shown was last set for: a different one came from outside, so the month opens by its rule.
    var syncedText by rememberSaveable { mutableStateOf(daysText) }
    var monthText by rememberSaveable { mutableStateOf(dayFilterOpeningMonth(resolved, today).toString()) }
    val opening = dayFilterOpeningMonth(resolved, today)
    val month = (monthText.takeIf { daysText == syncedText }?.let(::parseMonth) ?: opening).coerceIn(months.start, months.endInclusive)
    LaunchedEffect(daysText) {
        if (daysText != syncedText) {
            syncedText = daysText
            monthText = opening.toString()
        }
    }

    val previous = month.minusMonths(1).takeIf { it >= months.start }
    val next = month.plusMonths(1).takeIf { it <= months.endInclusive }
    val withEntries = daysIn(entryDays, month)
    val waiting = days.waitsForSecondTap(pending)

    // The calendar is never mirrored: Monday is first on the left, as in «Fechas» (ADR-191).
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(modifier.fillMaxWidth().padding(top = Spacing.xs)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                MonthArrow(DESCRIPTION_PREVIOUS_MONTH, enabled = previous != null, pointsRight = false) { previous?.let { monthText = it.toString() } }
                Text(
                    text = monthLabel(month),
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalDotmarkColors.current.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .testTag(DAY_RANGE_MONTH_TAG_PREFIX + month)
                        .semantics { heading() },
                )
                MonthArrow(DESCRIPTION_NEXT_MONTH, enabled = next != null, pointsRight = true) { next?.let { monthText = it.toString() } }
            }
            Row(Modifier.fillMaxWidth()) {
                for (weekday in Weekdays) {
                    Text(
                        text = weekday,
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalDotmarkColors.current.textDim,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            for (week in monthWeeks(month)) {
                Row(Modifier.fillMaxWidth()) {
                    for (day in week) {
                        val cell = Modifier.weight(1f).aspectRatio(1f)
                        if (day == null) {
                            Box(cell)
                        } else {
                            RangeDay(
                                day = day,
                                today = today,
                                range = resolved,
                                hasEntries = day in withEntries,
                                onClick = {
                                    val pick = pickDay(day, days, pending)
                                    pending = pick.pending
                                    // This change comes from here: the month shown stays where it is.
                                    syncedText = dayFilterToText(pick.days)
                                    onPick(pick.days)
                                },
                                modifier = cell,
                            )
                        }
                    }
                }
            }
            Text(
                text = if (waiting) HINT_PICK_SECOND_DAY else HINT_PICK_DAY,
                style = MaterialTheme.typography.bodySmall,
                color = LocalDotmarkColors.current.textSecondary,
                modifier = Modifier.padding(top = Spacing.xs).testTag(DAY_RANGE_HINT_TAG),
            )
        }
    }
}

/** The month of a saved text, or null when it is not one: a restored state is data and never throws. */
internal fun parseMonth(text: String): YearMonth? = runCatching { YearMonth.parse(text) }.getOrNull()

/**
 * One day of the calendar. In the [range] it is filled with `selection` and square, so consecutive days read as one band
 * also across the end of a week; its first and last day have a second, half-strength layer, a bold number and the outer
 * corners rounded (both when the range is one day). Today has a 1 dp outline in `textSecondary`, a day with entries the accent
 * circle of «Fechas». The fills and the outline cross-fade (`motion.fade`); the press is the ripple only.
 */
@Composable
private fun RangeDay(
    day: LocalDate,
    today: LocalDate,
    range: ClosedRange<LocalDate>?,
    hasEntries: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val colors = LocalDotmarkColors.current
    val inRange = range != null && day in range
    val isStart = inRange && day == range?.start
    val isEnd = inRange && day == range?.endInclusive
    val isToday = day == today
    val fade = tween<Color>(if (LocalReduceMotion.current) MotionTokens.FADE_REDUCED_MS else MotionTokens.FADE_MS)
    val band by animateColorAsState(if (inRange) colors.selection else Color.Transparent, fade, label = "rangeBand")
    val ends by animateColorAsState(if (isStart || isEnd) rangeEndLayer(colors) else Color.Transparent, fade, label = "rangeEnds")
    val outline by animateColorAsState(if (isToday) colors.textSecondary else Color.Transparent, fade, label = "todayOutline")
    val round = Radii.chip
    val shape = RoundedCornerShape(
        topStart = if (isStart) round else 0.dp,
        bottomStart = if (isStart) round else 0.dp,
        topEnd = if (isEnd) round else 0.dp,
        bottomEnd = if (isEnd) round else 0.dp,
    )
    val label = listOfNotNull(
        originalDateLabel(day, today),
        STATE_TODAY.takeIf { isToday },
        STATE_HAS_ENTRIES.takeIf { hasEntries },
        when {
            isStart && isEnd -> STATE_SINGLE_DAY
            isStart -> STATE_RANGE_START
            isEnd -> STATE_RANGE_END
            inRange -> STATE_IN_RANGE
            else -> null
        },
    ).joinToString(", ")
    Box(
        modifier = modifier
            .testTag(DAY_RANGE_DAY_TAG_PREFIX + day)
            .border(1.dp, outline, RoundedCornerShape(Radii.chip))
            .clip(shape)
            .background(band)
            .background(ends)
            .then(if (hasEntries) Modifier.entryDayGlow(colors.accent) else Modifier)
            .semantics { contentDescription = label }
            .selectable(selected = inRange, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = day.dayOfMonth.toString(),
            style = if (isStart || isEnd) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodySmall,
            color = if (hasEntries || inRange) colors.textPrimary else colors.textSecondary,
        )
    }
}
