package dev.tonatiuham.dotmark.domain.projection

import java.time.LocalDate

/**
 * The result of one tap of the range calendar of the day filter: the [days] the filter now holds and the first tap that
 * is still [pending], if any (the day the next tap completes a range with).
 */
data class DayPick(val days: DayFilter.Range, val pending: LocalDate?)

/**
 * The tap rules of the range calendar (ADR-264 D-15, UI-SPEC "How the calendar and the shortcuts relate"), pure so they
 * are testable without a screen. A first tap chooses that single day and leaves it pending; a second tap on another day
 * completes the range, earlier to later whatever the order of the two taps; a second tap on the same day leaves that one
 * day with nothing pending; a third tap starts again.
 *
 * A pending day counts only while the filter is exactly that one day: after a shortcut, a removed day or another range,
 * a stale [pending] is ignored here, so it can never complete a range by mistake. The pending day is never saved and
 * never read from the file; the caller keeps it in composable state.
 */
fun pickDay(day: LocalDate, days: DayFilter?, pending: LocalDate?): DayPick {
    val first = pending?.takeIf { days.waitsForSecondTap(it) } ?: return DayPick(DayFilter.Range(day, day), pending = day)
    val range = if (day.isBefore(first)) DayFilter.Range(day, first) else DayFilter.Range(first, day)
    return DayPick(range, pending = null)
}

/**
 * Whether [this] filter is exactly the one day [pending], the first tap that a second one completes. It is the one check
 * of "a pending day counts only while the filter is that day", shared by [pickDay] and by the hint under the calendar.
 */
fun DayFilter?.waitsForSecondTap(pending: LocalDate?): Boolean = pending != null && this == DayFilter.Range(pending, pending)
