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
 * Entry actions of 03 3.11 as edits: edit text and tags, convert a note to a task, delete with descendants
 * (EDIT-03). Only the lines of the action change; each rewritten line is re-parsed before it is offered (D-14).
 */
object EntryEdits {
    /**
     * Rewrites one task or note as `indent + "- [c] " + tags + text` (task) or `indent + "- " + tags + text`
     * (note), keeping indentation, state character and separator. [newText] goes through [TextNormalizer]
     * together with [fieldTags]. An edit that changes nothing after normalization is [EditOutcome.NoChange].
     */
    fun editEntry(model: JournalModel, index: Int, newText: String, fieldTags: List<String>): EditOutcome {
        if (index !in 0 until model.size) return EditOutcome.Rejected(RejectReason.INDEX_OUT_OF_RANGE)
        val entry = model.kindAt(index) as? LineKind.Entry ?: return EditOutcome.Rejected(RejectReason.NOT_AN_ENTRY)

        val normalized = when (val n = TextNormalizer.normalize(newText, fieldTags)) {
            is NormalizedText.Rejected -> return EditOutcome.Rejected(n.reason)
            is NormalizedText.Ok -> n
        }

        val currentTags = entry.tags.distinct()
        if (entry.text.trim() == normalized.text && sameTags(currentTags, normalized.tags)) return EditOutcome.NoChange

        val prefixes = normalized.tags.joinToString("") { "$$it: " }
        val candidate = when (entry) {
            is LineKind.Task -> entry.indent + "- [" + entry.stateChar + "] " + prefixes + normalized.text
            is LineKind.Note -> entry.indent + "- " + prefixes + normalized.text
        }
        if (!reparsesAsIntended(candidate, entry, normalized)) {
            return EditOutcome.Rejected(RejectReason.REPARSE_MISMATCH)
        }

        val old = model.document.lines[index]
        return EditOutcome.Ready(Edit(listOf(LineOp.ReplaceLine(index, old, RawLine(candidate, old.eol)))))
    }

    /**
     * Turns a note into a pending task by inserting exactly `[ ] ` after `indent + "- "` (03 3.11, 3.12.6).
     * Tags, text, indentation and separator stay as they are.
     */
    fun convertNoteToTask(model: JournalModel, index: Int): EditOutcome {
        if (index !in 0 until model.size) return EditOutcome.Rejected(RejectReason.INDEX_OUT_OF_RANGE)
        val note = model.kindAt(index) as? LineKind.Note ?: return EditOutcome.Rejected(RejectReason.NOT_A_NOTE)

        val old = model.document.lines[index]
        val at = note.indent.length + 2
        val candidate = old.text.substring(0, at) + "[ ] " + old.text.substring(at)
        val after = EntryScanner.scan(candidate) as? LineKind.Task
        val reparsed = after != null &&
            after.state == TaskState.PENDING &&
            after.level == note.level &&
            after.rawText == note.rawText
        if (!reparsed) return EditOutcome.Rejected(RejectReason.REPARSE_MISMATCH)

        return EditOutcome.Ready(Edit(listOf(LineOp.ReplaceLine(index, old, RawLine(candidate, old.eol)))))
    }

    /**
     * Deletes a task or note and all its descendant entries (ADR-084). Opaque and malformed lines that sit
     * between them stay (D-07, D-10), so the edit is one [LineOp.DeleteLines] per run of consecutive lines,
     * emitted in descending start order so every index stays valid; the inverse re-inserts ascending.
     */
    fun deleteEntry(model: JournalModel, index: Int): EditOutcome {
        if (index !in 0 until model.size) return EditOutcome.Rejected(RejectReason.INDEX_OUT_OF_RANGE)
        if (model.kindAt(index) !is LineKind.Entry) return EditOutcome.Rejected(RejectReason.NOT_AN_ENTRY)

        val targets = (listOf(index) + model.descendantsOf(index)).sorted()
        val runs = ArrayList<IntRange>()
        var start = targets.first()
        var previous = start
        for (i in targets.drop(1)) {
            if (i != previous + 1) {
                runs.add(start..previous)
                start = i
            }
            previous = i
        }
        runs.add(start..previous)

        val lines = model.document.lines
        val ops = runs.asReversed().map { run -> LineOp.DeleteLines(run.first, lines.subList(run.first, run.last + 1)) }
        return EditOutcome.Ready(Edit(ops))
    }

    private fun sameTags(a: List<String>, b: List<String>): Boolean =
        a.size == b.size && a.indices.all { a[it].equals(b[it], ignoreCase = true) }

    /** D-14: the candidate must scan back to the same kind of entry, level, state, tags and text. */
    private fun reparsesAsIntended(candidate: String, before: LineKind.Entry, normalized: NormalizedText.Ok): Boolean {
        val after = EntryScanner.scan(candidate)
        val sameShape = when (before) {
            is LineKind.Task ->
                after is LineKind.Task && after.stateChar == before.stateChar
            is LineKind.Note -> after is LineKind.Note
        }
        if (!sameShape) return false
        after as LineKind.Entry
        return after.level == before.level && after.tags == normalized.tags && after.text == normalized.text
    }
}
