package dev.tonatiuham.dotmark.core.dates

import java.time.LocalDate
import java.util.Locale

/**
 * Fixed Spanish day and month abbreviations of 03 section 3.3: no accents, first letter in capitals.
 * The tables are never derived from a JDK locale, so output does not depend on the device (RESEARCH anti-patterns).
 */
object SpanishDates {
    /** Index = `DayOfWeek.value - 1` (Monday first). */
    val DAYS: List<String> = listOf("Lun", "Mar", "Mie", "Jue", "Vie", "Sab", "Dom")

    /** Index = `monthValue - 1`. */
    val MONTHS: List<String> = listOf("Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic")

    /** The valid heading line for [date], e.g. `## 30.Nov.Lun` (no separator). */
    fun formatDayHeading(date: LocalDate): String =
        String.format(
            Locale.ROOT,
            "## %02d.%s.%s",
            date.dayOfMonth,
            MONTHS[date.monthValue - 1],
            DAYS[date.dayOfWeek.value - 1],
        )

    /**
     * Reads a month token: 1 or 2 ASCII digits whose value is in 1..12 (D-15 numeric month, `09` -> 9), or a month
     * abbreviation compared case-insensitively. Anything else returns null.
     */
    fun monthFromToken(token: String): Int? {
        if (token.isEmpty()) return null
        if (token.length <= 2 && token.all { it in '0'..'9' }) {
            val value = token.toInt()
            return if (value in 1..12) value else null
        }
        val index = MONTHS.indexOfFirst { it.equals(token, ignoreCase = true) && asciiOnly(token) }
        return if (index >= 0) index + 1 else null
    }

    private fun asciiOnly(s: String): Boolean = s.all { it.code < 128 }
}
