package dev.tonatiuham.dotmark.core.writer

import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.edit.LineOp
import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.RawLine
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.core.parse.EntryScanner

/**
 * Entry actions of spec 03 section 3.11 as edits: edit the text and tags of a task or note, convert a note into a
 * task or a pending task into a note (ADR-240), and delete an entry with all its descendants (ADR-084). Every written line is re-parsed and must be the
 * intended entry (EDIT-05, D-14). MalformedEntry lines, headings and opaque lines are never targets (D-20).
 */
object EntryEdits {
    /**
     * Rewrites line [index] as `indent + "- [c] " + tags + text` (task) or `indent + "- " + tags + text` (note),
     * keeping indentation, state character and the line's own separator. [fieldTags] come before tags typed in the
     * text. Returns [EditOutcome.NoChange] when normalized text and tags equal the current ones (D-13).
     */
    fun editEntry(model: JournalModel, index: Int, newText: String, fieldTags: List<String>): EditOutcome {
        if (index !in 0 until model.size) return EditOutcome.Rejected(RejectReason.INDEX_OUT_OF_RANGE)
        val entry = model.kindAt(index) as? LineKind.Entry ?: return EditOutcome.Rejected(RejectReason.NOT_AN_ENTRY)

        val normalized = when (val n = TextNormalizer.normalize(newText, fieldTags)) {
            is NormalizedText.Rejected -> return EditOutcome.Rejected(n.reason)
            is NormalizedText.Ok -> n
        }

        val currentTags = entry.tags.distinct()
        if (normalized.text == entry.text.trim() && sameTags(currentTags, normalized.tags)) {
            return EditOutcome.NoChange
        }

        val old = model.document.lines[index]
        val prefix = normalized.tags.joinToString("") { "$$it: " }
        val head = when (entry) {
            is LineKind.Task -> entry.indent + "- [" + entry.stateChar + "] "
            is LineKind.Note -> entry.indent + "- "
        }
        val replacement = RawLine(head + prefix + normalized.text, old.eol)

        val after = EntryScanner.scan(replacement.text)
        val sameEntry = when {
            entry is LineKind.Task && after is LineKind.Task -> after.stateChar == entry.stateChar
            entry is LineKind.Note && after is LineKind.Note -> true
            else -> false
        }
        if (!sameEntry || after !is LineKind.Entry || after.level != entry.level ||
            after.tags != normalized.tags || after.text != normalized.text
        ) {
            return EditOutcome.Rejected(RejectReason.REPARSE_MISMATCH)
        }
        return EditOutcome.Ready(Edit(listOf(LineOp.ReplaceLine(index, old, replacement))))
    }

    /** `- texto` becomes `- [ ] texto`: only `[ ] ` is inserted after `indent + "- "` (spec 03 section 3.11). */
    fun convertNoteToTask(model: JournalModel, index: Int): EditOutcome {
        if (index !in 0 until model.size) return EditOutcome.Rejected(RejectReason.INDEX_OUT_OF_RANGE)
        val note = model.kindAt(index) as? LineKind.Note ?: return EditOutcome.Rejected(RejectReason.NOT_A_NOTE)

        val old = model.document.lines[index]
        val at = note.indent.length + 2
        val replacement = RawLine(old.text.substring(0, at) + "[ ] " + old.text.substring(at), old.eol)

        val after = EntryScanner.scan(replacement.text)
        if (after !is LineKind.Task || after.state != TaskState.PENDING || after.level != note.level ||
            after.rawText != note.rawText
        ) {
            return EditOutcome.Rejected(RejectReason.REPARSE_MISMATCH)
        }
        return EditOutcome.Ready(Edit(listOf(LineOp.ReplaceLine(index, old, replacement))))
    }

    /**
     * `- [ ] texto` becomes `- texto` (spec 03 section 3.11, ADR-240): only the checkbox goes, with the one space after it if
     * there is one. Any other state than pending would be lost, so only a pending task is converted.
     */
    fun convertTaskToNote(model: JournalModel, index: Int): EditOutcome {
        if (index !in 0 until model.size) return EditOutcome.Rejected(RejectReason.INDEX_OUT_OF_RANGE)
        val task = model.kindAt(index) as? LineKind.Task ?: return EditOutcome.Rejected(RejectReason.NOT_A_TASK)
        if (task.state != TaskState.PENDING) return EditOutcome.Rejected(RejectReason.TRANSITION_NOT_SUPPORTED)

        val old = model.document.lines[index]
        val replacement = RawLine(old.text.substring(0, task.indent.length + 2) + task.rawText, old.eol)

        val after = EntryScanner.scan(replacement.text)
        if (after !is LineKind.Note || after.level != task.level || after.rawText != task.rawText ||
            after.tags != task.tags || after.text != task.text
        ) {
            return EditOutcome.Rejected(RejectReason.REPARSE_MISMATCH)
        }
        return EditOutcome.Ready(Edit(listOf(LineOp.ReplaceLine(index, old, replacement))))
    }

    /**
     * Removes the entry and every descendant entry (ADR-084) and nothing else. Descendants are not contiguous across
     * opaque or malformed lines (D-07, D-10), so the edit has one DeleteLines per run of consecutive indices, emitted
     * in descending order so each index is still valid when its op applies; the inverse re-inserts ascending.
     */
    fun deleteEntry(model: JournalModel, index: Int): EditOutcome {
        if (index !in 0 until model.size) return EditOutcome.Rejected(RejectReason.INDEX_OUT_OF_RANGE)
        if (model.kindAt(index) !is LineKind.Entry) return EditOutcome.Rejected(RejectReason.NOT_AN_ENTRY)

        val targets = (listOf(index) + model.descendantsOf(index)).sorted()
        val runs = ArrayList<IntRange>()
        var start = targets[0]
        var previous = start
        for (t in targets.drop(1)) {
            if (t != previous + 1) {
                runs.add(start..previous)
                start = t
            }
            previous = t
        }
        runs.add(start..previous)

        val lines = model.document.lines
        val ops = runs.asReversed().map { run ->
            LineOp.DeleteLines(run.first, lines.subList(run.first, run.last + 1).toList())
        }
        return EditOutcome.Ready(Edit(ops))
    }

    private fun sameTags(a: List<String>, b: List<String>): Boolean =
        a.size == b.size && a.indices.all { a[it].equals(b[it], ignoreCase = true) }
}
