package dev.tonatiuham.dotmark.domain.projection

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * The rules of the Fechas month calendar (C-01, ADR-208), pure java.time and Kotlin. The days that are highlighted come
 * from `daysWithEntries` (a [MonthGroup] index, newest month first); nothing here changes which days count.
 */

/**
 * The weeks of [month], seven cells each and starting on Monday (ADR-208, Q6). A cell outside the month is `null`; every
 * day of the month appears once, in order.
 */
fun monthWeeks(month: YearMonth): List<List<LocalDate?>> {
    val leading = month.atDay(1).dayOfWeek.value - DayOfWeek.MONDAY.value
    val cells = List(leading) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    return cells.chunked(7).map { week -> week + List(7 - week.size) { null } }
}

/** The newest month of [index] that is earlier than [month], or `null` at the first month with entries (ADR-208). */
fun previousMonthWithEntries(index: List<MonthGroup>, month: YearMonth): YearMonth? =
    index.map { it.month }.filter { it < month }.maxOrNull()

/** The oldest month of [index] that is later than [month], or `null` at the last month with entries (ADR-208). */
fun nextMonthWithEntries(index: List<MonthGroup>, month: YearMonth): YearMonth? =
    index.map { it.month }.filter { it > month }.minOrNull()

/**
 * The month the calendar opens on (C-01): the month of [shownDay] when that month has entries, else the newest month of
 * [index] (the future migration months included), else `null` when there are no entries.
 */
fun initialMonth(shownDay: LocalDate?, index: List<MonthGroup>): YearMonth? {
    val shownMonth = shownDay?.let { YearMonth.from(it) }
    return if (shownMonth != null && index.any { it.month == shownMonth }) {
        shownMonth
    } else {
        index.maxOfOrNull { it.month }
    }
}

/** The days of [month] that have entries (ADR-208 highlights each with a glowing circle). */
fun daysIn(index: List<MonthGroup>, month: YearMonth): Set<LocalDate> =
    index.firstOrNull { it.month == month }?.days?.toSet() ?: emptySet()

/**
 * The months the calendar of the day filter can reach (ADR-264 D-15, UI-SPEC P-6): from the oldest month with entries to
 * the later of the newest month with entries and the month of [today], widened to hold the month of [today] (also with no
 * entries, or with entries only in the future) and the whole [applied] range when it lies outside them. It is arithmetic
 * on [YearMonth], with no list of months, so a date far in the past or the future costs nothing.
 */
fun dayFilterMonths(index: List<MonthGroup>, today: LocalDate, applied: ClosedRange<LocalDate>?): ClosedRange<YearMonth> {
    val months = index.map { it.month } + YearMonth.from(today) +
        listOfNotNull(applied?.start?.let { YearMonth.from(it) }, applied?.endInclusive?.let { YearMonth.from(it) })
    return months.min()..months.max()
}

/**
 * The month the calendar of the day filter opens on: the month of the end of the [applied] range, or the month of
 * [today] when no day is chosen (a shortcut arrives here already resolved against today).
 */
fun dayFilterOpeningMonth(applied: ClosedRange<LocalDate>?, today: LocalDate): YearMonth =
    YearMonth.from(applied?.endInclusive ?: today)
