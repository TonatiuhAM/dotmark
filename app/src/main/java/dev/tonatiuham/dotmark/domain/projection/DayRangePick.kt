package dev.tonatiuham.dotmark.domain.projection

import java.time.LocalDate

/** The result of one tap of the range calendar: the [days] the filter now holds and the first tap still [pending], if any. */
data class DayPick(val days: DayFilter.Range, val pending: LocalDate?)

/** Compile stub for the RED commit. */
fun pickDay(day: LocalDate, days: DayFilter?, pending: LocalDate?): DayPick = DayPick(DayFilter.Range(day, day), null)
