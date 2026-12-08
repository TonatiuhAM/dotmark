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

/** Result of fixing a malformed day heading: the [preview] text to confirm and its [edit], or a [reason] to refuse. */
sealed interface HeadingFixOutcome {
    /** [preview] is the corrected heading line (no separator); [edit] rewrites only that line. */
    data class Ready(val preview: String, val edit: Edit) : HeadingFixOutcome

    data class Rejected(val reason: RejectReason) : HeadingFixOutcome
}

/** Which correction a [FixItem] of "Corregir todo" applies (C-03, ADR-210). */
enum class FixKind { HEADING, HOIST, CHILD }

/** One line of the batch: the line at [index] changes from [before] to [after] (both without the separator). */
data class FixItem(val index: Int, val kind: FixKind, val before: String, val after: String)

/** Every fixable correction of a file as [items] and the one [edit] that applies all of them. */
data class FixBatch(val items: List<FixItem>, val edit: Edit)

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

    /**
     * "Corregir todo" (C-03, ADR-210): every fixable problem of [model] as one [FixBatch], or only those at the
     * indices in [targets] when it is not null (the re-plan of the write step, ADR-126). The edit holds one
     * `ReplaceLine` per item, in ascending order; indices never shift and each line keeps its own end of line, so
     * no other line, end of line, BOM or final newline can change (ADR-010, ADR-011, ADR-070).
     *
     * One pass from the top, judging each entry after the corrections of the lines above it, as if the user fixed
     * them one by one (Q1 = B): an "entry in scope" flag is closed by a valid year or day heading or by a
     * malformed day heading that becomes an item, and opened by a valid Task or Note or by a malformed entry that
     * becomes an item; nothing else changes it, exactly as [hasPreviousEntry] reads the file after those fixes.
     * A MalformedEntry becomes a child of the previous entry ([FixKind.CHILD], ADR-117) when one is in scope and
     * is hoisted ([FixKind.HOIST]) otherwise. The child indentation is the dominant unit of [model], which no
     * fix of the batch changes. Problems without a correction (ADR-115) are not items and stay malformed.
     */
    fun fixAll(model: JournalModel, targets: Set<Int>? = null): FixBatch {
        val items = ArrayList<FixItem>()
        val ops = ArrayList<LineOp>()
        var entryInScope = false
        for (i in 0 until model.size) {
            val wanted = targets == null || i in targets
            when (model.kindAt(i)) {
                is LineKind.YearHeading, is LineKind.DayHeading -> entryInScope = false
                is LineKind.Entry -> entryInScope = true
                is LineKind.MalformedDayHeading -> if (wanted) {
                    val fix = fixDayHeading(model, i)
                    if (fix is HeadingFixOutcome.Ready) {
                        val op = fix.edit.ops.single() as LineOp.ReplaceLine
                        items.add(FixItem(i, FixKind.HEADING, op.expected.text, fix.preview))
                        ops.add(op)
                        entryInScope = false
                    }
                }
                is LineKind.MalformedEntry -> if (wanted) {
                    val child = entryInScope
                    val outcome = if (child) {
                        rewriteMalformedEntry(model, i, expectedLevel = 1, requirePrevious = false) { it.dominantIndentUnit.prefix }
                    } else {
                        hoistMalformedEntry(model, i)
                    }
                    val op = (outcome as? EditOutcome.Ready)?.edit?.ops?.single() as? LineOp.ReplaceLine
                    if (op != null) {
                        items.add(FixItem(i, if (child) FixKind.CHILD else FixKind.HOIST, op.expected.text, op.replacement.text))
                        ops.add(op)
                        entryInScope = true
                    }
                }
                else -> Unit
            }
        }
        return FixBatch(items, if (ops.isEmpty()) Edit.NONE else Edit(ops))
    }

    /** "Pasar a nivel superior": removes the whole invalid indentation, so the entry is first level (03 section 3.9). */
    fun hoistMalformedEntry(model: JournalModel, index: Int): EditOutcome =
        rewriteMalformedEntry(model, index, expectedLevel = 0, requirePrevious = false) { "" }

    /**
     * "Hacer subtarea de la anterior": replaces the invalid indentation with exactly one unit of the file's
     * dominant indentation (tab on a tie or when there is none, D-18), making it a child of the previous entry.
     * Rejected when no Task or Note precedes it since the last valid heading; a malformed day heading in between
     * does not end that scope and a MalformedEntry is not an entry (D-08, D-10, D-18).
     */
    fun makeChildOfPrevious(model: JournalModel, index: Int): EditOutcome =
        rewriteMalformedEntry(model, index, expectedLevel = 1, requirePrevious = true) { it.dominantIndentUnit.prefix }

    private fun rewriteMalformedEntry(
        model: JournalModel,
        index: Int,
        expectedLevel: Int,
        requirePrevious: Boolean,
        newIndent: (JournalModel) -> String,
    ): EditOutcome {
        if (index !in 0 until model.size) return EditOutcome.Rejected(RejectReason.INDEX_OUT_OF_RANGE)
        val kind = model.kindAt(index) as? LineKind.MalformedEntry ?: return EditOutcome.Rejected(RejectReason.NOT_MALFORMED)
        if (requirePrevious && !hasPreviousEntry(model, index)) return EditOutcome.Rejected(RejectReason.NO_PREVIOUS_ENTRY)

        val old = model.document.lines[index]
        val replacement = RawLine(newIndent(model) + old.text.substring(kind.indent.length), old.eol)

        val inner = kind.inner
        val after = EntryScanner.scan(replacement.text)
        val sameEntry = when {
            inner is LineKind.Task && after is LineKind.Task -> after.stateChar == inner.stateChar
            inner is LineKind.Note && after is LineKind.Note -> true
            else -> false
        }
        if (!sameEntry || after !is LineKind.Entry || after.level != expectedLevel || after.rawText != inner.rawText) {
            return EditOutcome.Rejected(RejectReason.REPARSE_MISMATCH)
        }
        return EditOutcome.Ready(Edit(listOf(LineOp.ReplaceLine(index, old, replacement))))
    }

    /** A Task or Note above [index] with no year or valid day heading in between. */
    private fun hasPreviousEntry(model: JournalModel, index: Int): Boolean {
        for (i in index - 1 downTo 0) {
            when (model.kindAt(i)) {
                is LineKind.Entry -> return true
                is LineKind.YearHeading, is LineKind.DayHeading -> return false
                else -> Unit
            }
        }
        return false
    }
}
