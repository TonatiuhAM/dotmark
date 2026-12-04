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
import dev.tonatiuham.dotmark.core.parse.Hierarchy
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
     * "Hacer subtarea de la anterior": leaves the line one level deeper than the previous entry of its day,
     * whatever that entry's level, and as its child (ADR-121). The whole new indentation uses the file's dominant
     * unit (tab or 4 spaces, ADR-082), also when the previous entry is written in the other unit. The previous
     * entry is the nearest Task or Note above with no valid year or day heading in between; opaque lines, a
     * MalformedDayHeading and other MalformedEntry lines are skipped (ADR-110, ADR-112). Without one the action is
     * [RejectReason.NO_PREVIOUS_ENTRY]. The rewritten line is re-read and must have that entry as its parent,
     * otherwise [RejectReason.REPARSE_MISMATCH] (ADR-114, ADR-121).
     */
    fun makeChildOfPrevious(model: JournalModel, index: Int): EditOutcome {
        val malformed = malformedEntryAt(model, index) ?: return rejectedFor(model, index)
        val previous = previousEntryInDay(model, index)
            ?: return EditOutcome.Rejected(RejectReason.NO_PREVIOUS_ENTRY)
        val level = (model.kindAt(previous) as LineKind.Entry).level + 1
        val newIndent = model.dominantIndentUnit.prefix.repeat(level)
        return rewriteEntry(model, index, malformed, newIndent, expectedLevel = level, requiredParent = previous)
    }

    private fun malformedEntryAt(model: JournalModel, index: Int): LineKind.MalformedEntry? =
        if (index in 0 until model.size) model.kindAt(index) as? LineKind.MalformedEntry else null

    private fun rejectedFor(model: JournalModel, index: Int): EditOutcome =
        EditOutcome.Rejected(
            if (index !in 0 until model.size) RejectReason.INDEX_OUT_OF_RANGE else RejectReason.NOT_MALFORMED,
        )

    private fun previousEntryInDay(model: JournalModel, index: Int): Int? {
        for (i in index - 1 downTo 0) {
            when (model.kindAt(i)) {
                is LineKind.YearHeading, is LineKind.DayHeading -> return null
                is LineKind.Entry -> return i
                else -> Unit
            }
        }
        return null
    }

    private fun rewriteEntry(
        model: JournalModel,
        index: Int,
        malformed: LineKind.MalformedEntry,
        newIndent: String,
        expectedLevel: Int,
        requiredParent: Int? = null,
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

        // ADR-121: the corrected line must come out as a child of the previous entry, read with the real hierarchy.
        if (requiredParent != null) {
            val kinds = List(model.size) { j -> if (j == index) after!! else model.kindAt(j) }
            if (Hierarchy.parents(kinds)[index] != requiredParent) {
                return EditOutcome.Rejected(RejectReason.REPARSE_MISMATCH)
            }
        }

        return EditOutcome.Ready(Edit(listOf(LineOp.ReplaceLine(index, old, RawLine(candidate, old.eol)))))
    }
}
