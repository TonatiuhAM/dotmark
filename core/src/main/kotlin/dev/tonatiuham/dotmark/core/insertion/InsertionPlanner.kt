package dev.tonatiuham.dotmark.core.insertion

import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.LineOp
import dev.tonatiuham.dotmark.core.model.JournalModel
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
        val lines = lineTexts.map { RawLine(it, eol) }
        return InsertionPlan(
            edit = Edit(listOf(LineOp.InsertLines(index, lines))),
            firstInserted = index,
            insertedCount = lines.size,
            entryIndex = index,
        )
    }

    /**
     * Plans [entryTexts] under [targetDate] (steps 1 and 2 of section 3.8): the first valid heading of that date,
     * the entry right after the last non-blank line of its section.
     */
    fun underDate(model: JournalModel, targetDate: LocalDate, entryTexts: List<String>): InsertionPlan {
        val heading = DaySection.firstHeadingOf(model, targetDate)
        if (heading != null) {
            val end = DaySection.endOf(model, heading)
            val at = DaySection.lastNonBlank(model, heading, end) + 1
            return at(model, at, entryTexts)
        }
        throw IllegalStateException("steps 3-5 in Task 2")
    }
}
