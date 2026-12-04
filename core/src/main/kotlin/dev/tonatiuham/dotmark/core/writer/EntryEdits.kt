package dev.tonatiuham.dotmark.core.writer

import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.edit.LineOp
import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.RawLine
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
