package dev.tonatiuham.dotmark.domain.projection

import java.time.LocalDate

/**
 * The day part of a list's filter (spec 05 section 3.2 to 3.5, spec 09 "Filtro por día", ADR-264 D-04): one day value
 * that narrows a list to the days it covers, besides the tag filter and never inside it (D-05). The shortcuts are stored
 * unresolved, as what they mean, and become dates only against a given today ([resolve]), so «Hoy» follows the date
 * (R-3). Held in memory per screen with the tag filter and never persisted (D-16).
 */
sealed interface DayFilter {
    /** Today. */
    data object Today : DayFilter

    /** The day before today. */
    data object Yesterday : DayFilter

    /** Today and the six days before it; days after today are never in it (R-2). */
    data object LastSevenDays : DayFilter

    /** A day or a range of days chosen in the calendar, [from] to [to] both included. */
    data class Range(val from: LocalDate, val to: LocalDate) : DayFilter
}

/** The days [this] covers when today is [today], both ends included. */
fun DayFilter.resolve(today: LocalDate): ClosedRange<LocalDate> = when (this) {
    DayFilter.Today -> today..today
    DayFilter.Yesterday -> today.minusDays(1)..today.minusDays(1)
    DayFilter.LastSevenDays -> today.minusDays(6)..today
    is DayFilter.Range -> today..today
}

/**
 * The rows of [list] whose day is one of [days] (resolved against [today]), in the same order, with the same keys and
 * the same state. A child carries the day of its parent (R-1), so the filter never separates them and no context row is
 * made or dropped here. A null [days] returns [list] itself.
 */
fun applyDayFilter(list: ProjectedList, days: DayFilter?, today: LocalDate): ProjectedList {
    if (days == null) return list
    val range = days.resolve(today)
    return ProjectedList(list.model, list.rows.filter { it.date in range })
}

/** The text of the shortcuts, as the chips of the filter and the chip of the active filter row show them. */
internal const val DAY_TODAY_LABEL = "Hoy"
internal const val DAY_YESTERDAY_LABEL = "Ayer"
internal const val DAY_LAST_SEVEN_LABEL = "Últimos 7 días"

/** The text of [days] on the chip of the active filter row and on the shortcut chips (UI-SPEC "Copywriting Contract"). */
fun dayFilterLabel(days: DayFilter, @Suppress("UNUSED_PARAMETER") today: LocalDate): String = when (days) {
    DayFilter.Today -> DAY_TODAY_LABEL
    DayFilter.Yesterday -> DAY_YESTERDAY_LABEL
    DayFilter.LastSevenDays -> DAY_LAST_SEVEN_LABEL
    is DayFilter.Range -> ""
}

/**
 * [days] as the text a saved instance state holds (the draft of the filter sheet keeps it over a fold): `today`,
 * `yesterday` or `last7`.
 */
fun dayFilterToText(days: DayFilter): String = when (days) {
    DayFilter.Today -> "today"
    DayFilter.Yesterday -> "yesterday"
    DayFilter.LastSevenDays -> "last7"
    is DayFilter.Range -> ""
}

/**
 * The day [dayFilterToText] wrote, or null for anything else: a state restored by the system is data, so an unknown word,
 * a broken text or an empty one are "no day" and never throw (ADR-264 T-06.1-05).
 */
fun dayFilterFromText(text: String): DayFilter? = when (text) {
    "today" -> DayFilter.Today
    "yesterday" -> DayFilter.Yesterday
    "last7" -> DayFilter.LastSevenDays
    else -> null
}

/** What a screen reader says of the day chip of the chip row. */
fun dayFilterSpokenLabel(days: DayFilter, today: LocalDate): String = ""
