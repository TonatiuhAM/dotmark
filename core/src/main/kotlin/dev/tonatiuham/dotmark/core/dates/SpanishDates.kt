package dev.tonatiuham.dotmark.core.dates

import java.time.LocalDate
import java.util.Locale

/**
 * Fixed Spanish day and month abbreviations (spec 03 section 3.3). The tables are literal on purpose: they never
 * depend on a JDK locale or date formatter, so the file text is identical on every device.
 */
object SpanishDates {
    /** Index = `DayOfWeek.value - 1`. */
    val DAYS: List<String> = listOf("Lun", "Mar", "Mie", "Jue", "Vie", "Sab", "Dom")

    /** Index = `monthValue - 1`. */
    val MONTHS: List<String> = listOf("Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic")

    /** `## DD.Mmm.Ddd` for [date]: two-digit day, fixed month and weekday abbreviations. */
    fun formatDayHeading(date: LocalDate): String =
        String.format(Locale.ROOT, "## %02d.%s.%s", date.dayOfMonth, MONTHS[date.monthValue - 1], DAYS[date.dayOfWeek.value - 1])

    /**
     * Reads a month token: 1 or 2 ASCII digits whose value is in 1..12 (`09` is 9, D-15), or a month abbreviation
     * compared case-insensitively (ASCII). Anything else is null.
     */
    fun monthFromToken(token: String): Int? {
        if (token.length in 1..2 && token.all { it in '0'..'9' }) {
            val value = token.toInt()
            return if (value in 1..12) value else null
        }
        val index = MONTHS.indexOfFirst { it.equals(token, ignoreCase = true) && token.all { c -> c.code < 128 } }
        return if (index >= 0) index + 1 else null
    }
}
