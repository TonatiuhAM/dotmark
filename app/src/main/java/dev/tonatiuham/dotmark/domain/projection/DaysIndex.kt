package dev.tonatiuham.dotmark.domain.projection

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import java.time.LocalDate
import java.time.YearMonth

/** The days of one month that have entries, [days] newest first (D-03). */
data class MonthGroup(val month: YearMonth, val days: List<LocalDate>)

/**
 * The days of the Fechas section (D-03): every date with at least one valid Task or Note, grouped by month, newest
 * month first and newest day first inside it. Future migration days are included. A heading whose only lines are
 * malformed or empty adds no day, and an undated entry (before the first heading) adds none either, the same rule
 * as `availableTags`. Two headings of one date list that day once. One linear pass over [model].
 */
fun daysWithEntries(model: JournalModel): List<MonthGroup> {
    val days = HashSet<LocalDate>()
    for (i in 0 until model.size) {
        if (model.kindAt(i) is LineKind.Entry) model.dateOf(i)?.let { days += it }
    }
    return days
        .groupBy { YearMonth.from(it) }
        .toSortedMap(compareByDescending { it })
        .map { (month, monthDays) -> MonthGroup(month, monthDays.sortedDescending()) }
}
