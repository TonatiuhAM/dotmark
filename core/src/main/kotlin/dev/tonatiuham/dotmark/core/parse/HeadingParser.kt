package dev.tonatiuham.dotmark.core.parse

import dev.tonatiuham.dotmark.core.dates.SpanishDates
import java.time.DateTimeException
import java.time.LocalDate

/** The date-shaped parts of a `##` line (D-15): day digits, then two dot-separated tokens. */
data class DayShape(
    val dayDigits: String,
    val monthToken: String,
    val weekdayToken: String,
    val trailing: String,
)

sealed interface DayHeadingParse {
    data class Valid(val date: LocalDate) : DayHeadingParse
    data class Malformed(val shape: DayShape) : DayHeadingParse
    data object NotDayHeading : DayHeadingParse
}

/** Year and day heading grammar of 03 sections 3.2 and 3.3. Only classifies; never rewrites (03 3.1). */
object HeadingParser {
    // Anchored, single-level character classes, no nested quantifiers (T-02-08). ASCII digits only.
    // Trailing spaces or tabs after the weekday token keep the date shape (Task 2 decision, option A); any other
    // trailing text means the line is not date-shaped and falls to a free-text heading.
    private val SHAPE = Regex("## ([0-9]{1,2})\\.([^.\\s]+)\\.([^.\\s]+)([ \\t]*)")

    /** `# ` followed by exactly four ASCII digits and nothing else. */
    fun parseYear(text: String): Int? {
        if (text.length != 6 || !text.startsWith("# ")) return null
        for (i in 2 until 6) if (text[i] !in '0'..'9') return null
        return text.substring(2).toInt()
    }

    fun dayShape(text: String): DayShape? {
        val m = SHAPE.matchEntire(text) ?: return null
        return DayShape(m.groupValues[1], m.groupValues[2], m.groupValues[3], m.groupValues[4])
    }

    fun classifyDay(text: String, year: Int): DayHeadingParse {
        val shape = dayShape(text) ?: return DayHeadingParse.NotDayHeading
        val date = validDate(shape, year)
        return if (date != null) DayHeadingParse.Valid(date) else DayHeadingParse.Malformed(shape)
    }

    private fun validDate(shape: DayShape, year: Int): LocalDate? {
        if (shape.trailing.isNotEmpty() || shape.dayDigits.length != 2) return null
        val month = SpanishDates.MONTHS.indexOf(shape.monthToken) + 1
        if (month == 0) return null
        if (shape.weekdayToken !in SpanishDates.DAYS) return null
        val date = try {
            LocalDate.of(year, month, shape.dayDigits.toInt())
        } catch (_: DateTimeException) {
            return null
        }
        return if (SpanishDates.DAYS[date.dayOfWeek.value - 1] == shape.weekdayToken) date else null
    }
}
