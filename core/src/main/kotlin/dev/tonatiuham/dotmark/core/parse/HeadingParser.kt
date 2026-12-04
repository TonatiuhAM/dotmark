package dev.tonatiuham.dotmark.core.parse

import dev.tonatiuham.dotmark.core.dates.SpanishDates
import java.time.DateTimeException
import java.time.LocalDate

/** The date-shaped parts of a `##` line: `## <dayDigits>.<monthToken>.<weekdayToken><trailing>`. */
data class DayShape(
    val dayDigits: String,
    val monthToken: String,
    val weekdayToken: String,
    val trailing: String,
)

/** Result of classifying one `##` line for a year (spec 03 sections 3.2 and 3.3, D-15). */
sealed interface DayHeadingParse {
    /** A valid `## DD.Mmm.Ddd` for the year, with an existing date whose weekday matches. */
    data class Valid(val date: LocalDate) : DayHeadingParse

    /** Date-shaped but not valid: MalformedDayHeading. Only classified, never rewritten here. */
    data class Malformed(val shape: DayShape) : DayHeadingParse

    /** Not date-shaped: falls to OpaqueLine (spec 03 section 6). */
    data object NotDayHeading : DayHeadingParse
}

/** Year and day heading grammar, independent of line context. Patterns are anchored and linear (T-02-08). */
object HeadingParser {
    private val YEAR = Regex("^# ([0-9]{4})$")
    private val DAY_SHAPE = Regex("^## ([0-9]{1,2})\\.([^.\\s]+)\\.([^.\\s]+)([ \\t]*)$")

    /** `# ` followed by exactly 4 ASCII digits and nothing else. */
    fun parseYear(text: String): Int? = YEAR.matchEntire(text)?.groupValues?.get(1)?.toInt()

    /**
     * The date shape of a `##` line, or null when the line does not have one. Trailing spaces or tabs after the
     * weekday token keep the shape (user decision at the plan 02-03 checkpoint, option A); any other trailing text
     * does not, so the line falls to OpaqueLine.
     */
    fun dayShape(text: String): DayShape? {
        val m = DAY_SHAPE.matchEntire(text) ?: return null
        return DayShape(m.groupValues[1], m.groupValues[2], m.groupValues[3], m.groupValues[4])
    }

    fun classifyDay(text: String, year: Int): DayHeadingParse {
        val shape = dayShape(text) ?: return DayHeadingParse.NotDayHeading
        return if (isValid(shape, year)) DayHeadingParse.Valid(dateOf(shape, year)!!) else DayHeadingParse.Malformed(shape)
    }

    private fun isValid(shape: DayShape, year: Int): Boolean {
        if (shape.trailing.isNotEmpty() || shape.dayDigits.length != 2) return false
        val monthIndex = SpanishDates.MONTHS.indexOf(shape.monthToken)
        if (monthIndex < 0 || shape.weekdayToken !in SpanishDates.DAYS) return false
        val date = dateOf(shape, year) ?: return false
        return SpanishDates.DAYS[date.dayOfWeek.value - 1] == shape.weekdayToken
    }

    private fun dateOf(shape: DayShape, year: Int): LocalDate? {
        val monthIndex = SpanishDates.MONTHS.indexOf(shape.monthToken)
        if (monthIndex < 0) return null
        return try {
            LocalDate.of(year, monthIndex + 1, shape.dayDigits.toInt())
        } catch (e: DateTimeException) {
            null
        }
    }
}
