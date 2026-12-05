package dev.tonatiuham.dotmark.domain.projection

import dev.tonatiuham.dotmark.core.dates.SpanishDates
import java.time.LocalDate

/**
 * The original date shown under each entry (ADR-147): the heading text without `## ` (`01.Dic.Mar`), followed by
 * ` · YYYY` only when the year is not the year of [today]. Built from the fixed [SpanishDates] tables, never from
 * a JDK date formatter or locale, so it always matches the heading text in the file.
 */
fun originalDateLabel(date: LocalDate, today: LocalDate): String {
    val day = date.dayOfMonth.toString().padStart(2, '0')
    val label = "$day.${SpanishDates.MONTHS[date.monthValue - 1]}.${SpanishDates.DAYS[date.dayOfWeek.value - 1]}"
    return if (date.year == today.year) label else "$label · ${date.year}"
}
