package dev.tonatiuham.dotmark.core.insertion

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import java.time.LocalDate

/** Where a day's section starts and ends, and which lines count as blank (spec 03 section 3.8, ADR-038). */
object DaySection {
    /** A line that is empty or holds only spaces and tabs counts as blank (OQ3 c). */
    fun isBlank(text: String): Boolean = text.all { it == ' ' || it == '\t' }

    /** Index of the first valid [LineKind.DayHeading] of [date], found by parsed date and never by text. */
    fun firstHeadingOf(model: JournalModel, date: LocalDate): Int? {
        for (i in 0 until model.size) {
            val kind = model.kindAt(i)
            if (kind is LineKind.DayHeading && kind.date == date) return i
        }
        return null
    }

    /**
     * First index after [headingIndex] whose text starts with `# ` or `## `, valid or not, so a malformed or opaque
     * heading also ends the section (OQ2); [JournalModel.size] when none follows.
     */
    fun endOf(model: JournalModel, headingIndex: Int): Int {
        val lines = model.document.lines
        for (i in headingIndex + 1 until model.size) {
            val text = lines[i].text
            if (text.startsWith("# ") || text.startsWith("## ")) return i
        }
        return model.size
    }

    /** Largest index in `[from, endExclusive)` whose line is not blank; [from] when every line is blank. */
    fun lastNonBlank(model: JournalModel, from: Int, endExclusive: Int): Int {
        val lines = model.document.lines
        for (i in endExclusive - 1 downTo from) {
            if (!isBlank(lines[i].text)) return i
        }
        return from
    }
}
