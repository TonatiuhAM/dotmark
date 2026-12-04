package dev.tonatiuham.dotmark.core.writer

import dev.tonatiuham.dotmark.core.dates.SpanishDates
import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.edit.LineOp
import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.RawLine
import dev.tonatiuham.dotmark.core.parse.DayHeadingParse
import dev.tonatiuham.dotmark.core.parse.HeadingParser
import java.time.DateTimeException
import java.time.LocalDate

/** Result of fixing a malformed day heading: the [preview] text to confirm and its [edit], or a [reason] to refuse. */
sealed interface HeadingFixOutcome {
    /** [preview] is the corrected heading line (no separator); [edit] rewrites only that line. */
    data class Ready(val preview: String, val edit: Edit) : HeadingFixOutcome

    data class Rejected(val reason: RejectReason) : HeadingFixOutcome
}

/**
 * Format corrections of spec 03 section 3.9 (EDIT-04). Each fix rewrites only the malformed line, keeps its own
 * separator and is only computed when the caller asks for it on that line (03 section 3.1). The confirmation
 * step belongs to the UI; the core returns the preview.
 */
object FixEdits {
    /**
     * Rewrites a MalformedDayHeading as `## DD.Mmm.Ddd` for the year of the nearest `# AAAA` above, with the
     * weekday recomputed from the date (the weekday token read from the file is ignored). Not fixable (kept
     * flagged, no edit) when the month token cannot be read or the date does not exist (D-15). The result is
     * re-parsed and must be a valid heading for the computed date (D-14).
     */
    fun fixDayHeading(model: JournalModel, index: Int): HeadingFixOutcome {
        if (index !in 0 until model.size) return HeadingFixOutcome.Rejected(RejectReason.INDEX_OUT_OF_RANGE)
        val kind = model.kindAt(index) as? LineKind.MalformedDayHeading
            ?: return HeadingFixOutcome.Rejected(RejectReason.NOT_MALFORMED)
        val shape = kind.shape

        val year = model.yearOf(index) ?: return HeadingFixOutcome.Rejected(RejectReason.HEADING_NOT_FIXABLE)
        val month = SpanishDates.monthFromToken(shape.monthToken)
            ?: return HeadingFixOutcome.Rejected(RejectReason.HEADING_NOT_FIXABLE)
        val date = try {
            LocalDate.of(year, month, shape.dayDigits.toInt())
        } catch (e: DateTimeException) {
            return HeadingFixOutcome.Rejected(RejectReason.HEADING_NOT_FIXABLE)
        }

        val preview = SpanishDates.formatDayHeading(date)
        val reparsed = HeadingParser.classifyDay(preview, year)
        if (reparsed != DayHeadingParse.Valid(date)) return HeadingFixOutcome.Rejected(RejectReason.REPARSE_MISMATCH)

        val old = model.document.lines[index]
        val edit = Edit(listOf(LineOp.ReplaceLine(index, old, RawLine(preview, old.eol))))
        return HeadingFixOutcome.Ready(preview, edit)
    }

    /** RED stub: replaced by the real fix in the next commit. */
    fun hoistMalformedEntry(model: JournalModel, index: Int): EditOutcome =
        EditOutcome.Rejected(RejectReason.NOT_MALFORMED)

    /** RED stub: replaced by the real fix in the next commit. */
    fun makeChildOfPrevious(model: JournalModel, index: Int): EditOutcome =
        EditOutcome.Rejected(RejectReason.NOT_MALFORMED)
}
