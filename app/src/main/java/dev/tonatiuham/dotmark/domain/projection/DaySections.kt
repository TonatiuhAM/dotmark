package dev.tonatiuham.dotmark.domain.projection

import java.time.LocalDate

/** One day of a list read by day (ADR-264 D-03): its [date] and the [rows] of that day, in the order of the list. */
data class DaySection(val date: LocalDate, val rows: List<EntryRow>)

/**
 * [list] split by day. A section starts where the date of the rows changes. The projections already give the rows
 * newest day first and in file order within a day, so two headings of one date in the file are contiguous and make one
 * section (R-4); in Migradas the date of a row is the heading of its `[>]` original (R-5). Children and context rows
 * carry the day of their parent and stay in its section (R-1). A day with no row has no section; no rows, no sections.
 */
fun daySections(list: ProjectedList): List<DaySection> {
    val sections = ArrayList<DaySection>()
    var date: LocalDate? = null
    var rows = ArrayList<EntryRow>()
    for (row in list.rows) {
        if (row.date != date) {
            if (date != null) sections += DaySection(date, rows)
            date = row.date
            rows = ArrayList()
        }
        rows += row
    }
    if (date != null) sections += DaySection(date, rows)
    return sections
}

/** The word of a heading that is a landmark of the list, one of those [dayHeadingLabel] puts first. */
internal const val DAY_HEADING_TODAY = "Hoy"
internal const val DAY_HEADING_YESTERDAY = "Ayer"

/**
 * The text of a day heading (ADR-264 D-12): «Hoy · 15.Dic.Mar» for [today], «Ayer · 14.Dic.Lun» for the day before and
 * the plain date for any other day, with ` · AAAA` after it when its year is not the year of [today] (ADR-147, so
 * «Ayer · 31.Dic.Jue · 2026» across New Year). No count. Built on [originalDateLabel], never on a JDK formatter.
 */
fun dayHeadingLabel(date: LocalDate, today: LocalDate): String {
    val label = originalDateLabel(date, today)
    return when (date) {
        today -> "$DAY_HEADING_TODAY · $label"
        today.minusDays(1) -> "$DAY_HEADING_YESTERDAY · $label"
        else -> label
    }
}
