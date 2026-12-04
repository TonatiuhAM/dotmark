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
import dev.tonatiuham.dotmark.core.parse.EntryScanner
import dev.tonatiuham.dotmark.core.parse.HeadingParser
import java.time.DateTimeException
import java.time.LocalDate

/** Outcome of fixing a malformed day heading: the line to show the user for confirmation plus the edit, or a reason. */
sealed interface HeadingFixOutcome {
    /** [preview] is the corrected heading text (`## DD.Mmm.Ddd`); [edit] rewrites only that line. */
    data class Ready(val preview: String, val edit: Edit) : HeadingFixOutcome

    data class Rejected(val reason: RejectReason) : HeadingFixOutcome
}

/**
 * The format corrections of 03 3.9, each computed for one line the caller names. Nothing is ever fixed
 * unless asked for (03 3.1); every rewritten line is re-parsed before it is offered (D-14).
 */
object FixEdits {
    /**
     * Rewrites a MalformedDayHeading as `## DD.Mmm.Ddd` with the weekday recomputed from the date (EDIT-04, D-15).
     * The year is the one of the nearest `# AAAA` above. A month token that cannot be read, a date that does not
     * exist or a heading with no year above is [RejectReason.HEADING_NOT_FIXABLE].
     */
    fun fixDayHeading(model: JournalModel, index: Int): HeadingFixOutcome {
        if (index !in 0 until model.size) return HeadingFixOutcome.Rejected(RejectReason.INDEX_OUT_OF_RANGE)
        val shape = (model.kindAt(index) as? LineKind.MalformedDayHeading)?.shape
            ?: return HeadingFixOutcome.Rejected(RejectReason.NOT_MALFORMED)

        val notFixable = HeadingFixOutcome.Rejected(RejectReason.HEADING_NOT_FIXABLE)
        val year = model.yearOf(index) ?: return notFixable
        val month = SpanishDates.monthFromToken(shape.monthToken) ?: return notFixable
        val date = try {
            LocalDate.of(year, month, shape.dayDigits.toInt())
        } catch (_: DateTimeException) {
            return notFixable
        }

        // The weekday token is ignored on purpose: it is recomputed from the date (03 3.9).
        val preview = SpanishDates.formatDayHeading(date)
        val reparsed = HeadingParser.classifyDay(preview, year)
        if (reparsed != DayHeadingParse.Valid(date)) return HeadingFixOutcome.Rejected(RejectReason.REPARSE_MISMATCH)

        val old = model.document.lines[index]
        return HeadingFixOutcome.Ready(preview, Edit(listOf(LineOp.ReplaceLine(index, old, RawLine(preview, old.eol)))))
    }

    /**
     * "Pasar a nivel superior": removes the whole indentation of a MalformedEntry (03 3.9). The rest of the
     * line, including its eol, is untouched.
     */
    fun hoistMalformedEntry(model: JournalModel, index: Int): EditOutcome {
        val malformed = malformedEntryAt(model, index) ?: return rejectedFor(model, index)
        return rewriteEntry(model, index, malformed, "", expectedLevel = 0)
    }

    /**
     * "Hacer subtarea de la anterior": replaces the indentation with exactly one unit of the file's dominant
     * indentation (tab or 4 spaces, D-18). Not offered when no Task or Note precedes the line since the last year
     * or day heading; a MalformedDayHeading in between does not end that scope (D-08).
     */
    fun makeChildOfPrevious(model: JournalModel, index: Int): EditOutcome {
        val malformed = malformedEntryAt(model, index) ?: return rejectedFor(model, index)
        if (!hasPreviousEntryInDay(model, index)) return EditOutcome.Rejected(RejectReason.NO_PREVIOUS_ENTRY)
        return rewriteEntry(model, index, malformed, model.dominantIndentUnit.prefix, expectedLevel = 1)
    }

    private fun malformedEntryAt(model: JournalModel, index: Int): LineKind.MalformedEntry? =
        if (index in 0 until model.size) model.kindAt(index) as? LineKind.MalformedEntry else null

    private fun rejectedFor(model: JournalModel, index: Int): EditOutcome =
        EditOutcome.Rejected(
            if (index !in 0 until model.size) RejectReason.INDEX_OUT_OF_RANGE else RejectReason.NOT_MALFORMED,
        )

    private fun hasPreviousEntryInDay(model: JournalModel, index: Int): Boolean {
        for (i in index - 1 downTo 0) {
            when (model.kindAt(i)) {
                is LineKind.YearHeading, is LineKind.DayHeading -> return false
                is LineKind.Entry -> return true
                else -> Unit
            }
        }
        return false
    }

    private fun rewriteEntry(
        model: JournalModel,
        index: Int,
        malformed: LineKind.MalformedEntry,
        newIndent: String,
        expectedLevel: Int,
    ): EditOutcome {
        val old = model.document.lines[index]
        val candidate = newIndent + old.text.substring(malformed.indent.length)

        // D-14: the rewritten line must be the same kind of entry, at the intended level, with the same content.
        val inner = malformed.inner
        val after = EntryScanner.scan(candidate) as? LineKind.Entry
        val sameEntry = after != null &&
            after.level == expectedLevel &&
            after::class == inner::class &&
            after.rawText == inner.rawText &&
            (inner !is LineKind.Task || (after as LineKind.Task).stateChar == inner.stateChar)
        if (!sameEntry) return EditOutcome.Rejected(RejectReason.REPARSE_MISMATCH)

        return EditOutcome.Ready(Edit(listOf(LineOp.ReplaceLine(index, old, RawLine(candidate, old.eol)))))
    }
}
