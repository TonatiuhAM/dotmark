package dev.tonatiuham.dotmark.domain.projection

import dev.tonatiuham.dotmark.core.dates.SpanishDates
import java.time.LocalDate
import java.time.YearMonth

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

/** The twelve month names in full (UI-SPEC Copywriting, the long forms of spec 03 section 3.3), January first. */
internal val MONTH_NAMES: List<String> = listOf(
    "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
    "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre",
)

/**
 * The month header of the Fechas section (D-03): the full Spanish month name and the year, such as
 * `Diciembre 2026`. Built from the fixed [MONTH_NAMES] table, never from a JDK formatter or locale (same rule as
 * [originalDateLabel]).
 */
fun monthLabel(month: YearMonth): String = "${MONTH_NAMES[month.monthValue - 1]} ${month.year}"
