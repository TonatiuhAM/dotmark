package dev.tonatiuham.dotmark.core.insertion

import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.dates.SpanishDates
import dev.tonatiuham.dotmark.core.edit.LineOp
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.RawLine
import java.time.LocalDate

/**
 * [edit] inserts [insertedCount] lines whose first one lands at [firstInserted] in the resulting document.
 * [entryIndex] is where the entry line lands; [dayHeadingIndex] and [yearHeadingIndex] locate a heading created by
 * the plan (null when none was created), so the caller can re-parse exactly those lines (Phase 2 D-14).
 */
data class InsertionPlan(
    val edit: Edit,
    val firstInserted: Int,
    val insertedCount: Int,
    val entryIndex: Int,
    val dayHeadingIndex: Int? = null,
    val yearHeadingIndex: Int? = null,
)

/**
 * Pure planning of insertions (spec 03 section 3.8): a function of the model and its arguments, with no state and
 * no clock. It never touches a line it does not insert (section 3.1), except the separator of a last line that has
 * none (section 3.10).
 */
object InsertionPlanner {
    /** Inserts [lineTexts] so the first lands at [index], every one with the file's dominant separator. */
    fun at(model: JournalModel, index: Int, lineTexts: List<String>): InsertionPlan {
        require(index in 0..model.size) { "index outside the document" }
        require(lineTexts.isNotEmpty()) { "nothing to insert" }
        val eol = LineEnding.dominant(model.document)
        val last = model.document.lines.lastOrNull()
        // Appending after a last line without final newline: that line first gets the separator and the new last
        // line has none, so the file keeps its missing final newline (03 section 3.10).
        val appendAfterUnterminated = index == model.size && last != null && last.eol.isEmpty()
        val lines = lineTexts.mapIndexed { i, text ->
            RawLine(text, if (appendAfterUnterminated && i == lineTexts.lastIndex) "" else eol)
        }
        val ops = ArrayList<LineOp>(2)
        if (appendAfterUnterminated && last != null) {
            ops.add(LineOp.ReplaceLine(model.size - 1, last, RawLine(last.text, eol)))
        }
        ops.add(LineOp.InsertLines(index, lines))
        return InsertionPlan(
            edit = Edit(ops),
            firstInserted = index,
            insertedCount = lines.size,
            entryIndex = index,
        )
    }

    /**
     * Plans [entryTexts] under [targetDate] (section 3.8):
     * 1-2. the first valid heading of that date, the entry right after the last non-blank line of its section;
     * 3. no such heading but the year exists: the day block goes before the first valid day of that year that is
     *    older than the date (D-10), else before the next year heading or at the end of the file;
     * 4. no year heading: `# AAAA`, blank and the day block go before the first older year (OQ5), else at the end;
     * 5. a malformed heading of the date is never used (it is not a valid heading) and stays untouched.
     */
    fun underDate(model: JournalModel, targetDate: LocalDate, entryTexts: List<String>): InsertionPlan {
        val heading = DaySection.firstHeadingOf(model, targetDate)
        if (heading != null) {
            val end = DaySection.endOf(model, heading)
            val at = DaySection.lastNonBlank(model, heading, end) + 1
            return at(model, at, entryTexts)
        }

        val year = targetDate.year
        val yearIndex = firstYearHeading(model, year)
        val position: Int
        val block: List<String>
        val withYear: Boolean
        if (yearIndex != null) {
            position = firstOlderDayIn(model, yearIndex, targetDate)
            block = listOf(SpanishDates.formatDayHeading(targetDate)) + entryTexts
            withYear = false
        } else {
            position = firstOlderYear(model, year)
            block = listOf("# $year", "", SpanishDates.formatDayHeading(targetDate)) + entryTexts
            withYear = true
        }

        // A blank above is reused when present (OQ3 a, e); a blank below only when a line follows (OQ3 b).
        val leadBlank = position > 0 && !DaySection.isBlank(model.document.lines[position - 1].text)
        val trailBlank = position < model.size
        val texts = (if (leadBlank) listOf("") else emptyList()) + block + (if (trailBlank) listOf("") else emptyList())

        val plan = at(model, position, texts)
        val base = position + (if (leadBlank) 1 else 0)
        val dayHeadingIndex = base + (if (withYear) 2 else 0)
        return plan.copy(
            entryIndex = dayHeadingIndex + 1,
            dayHeadingIndex = dayHeadingIndex,
            yearHeadingIndex = if (withYear) base else null,
        )
    }

    private fun firstYearHeading(model: JournalModel, year: Int): Int? {
        for (i in 0 until model.size) {
            val kind = model.kindAt(i)
            if (kind is LineKind.YearHeading && kind.year == year) return i
        }
        return null
    }

    /**
     * First valid day heading after the year heading [yearIndex], before the next year heading, with a date earlier
     * than [date]; else the next year heading or the end of the file. Malformed headings are never anchors (D-10).
     */
    private fun firstOlderDayIn(model: JournalModel, yearIndex: Int, date: LocalDate): Int {
        var i = yearIndex + 1
        while (i < model.size) {
            val kind = model.kindAt(i)
            if (kind is LineKind.YearHeading) return i
            if (kind is LineKind.DayHeading && kind.date.isBefore(date)) return i
            i++
        }
        return model.size
    }

    /** First year heading older than [year]; the end of the file when there is none (OQ5). */
    private fun firstOlderYear(model: JournalModel, year: Int): Int {
        for (i in 0 until model.size) {
            val kind = model.kindAt(i)
            if (kind is LineKind.YearHeading && kind.year < year) return i
        }
        return model.size
    }
}
