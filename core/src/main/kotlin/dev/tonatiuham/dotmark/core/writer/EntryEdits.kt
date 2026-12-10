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

        if (isUnchanged(entry, normalized)) return EditOutcome.NoChange

        val head = when (entry) {
            is LineKind.Task -> entry.indent + "- [" + entry.stateChar + "] "
            is LineKind.Note -> entry.indent + "- "
        }
        return rewrite(model, index, entry, head, normalized) { after ->
            when (entry) {
                is LineKind.Task -> after is LineKind.Task && after.stateChar == entry.stateChar
                is LineKind.Note -> after is LineKind.Note
            }
        }
    }

    /**
     * `- texto` becomes `- [ ] texto`: only `[ ] ` is inserted after `indent + "- "` (spec 03 section 3.11). With a
     * [newText] or [fieldTags] that are not the note's, they are written too, as [editEntry] would on a pending task
     * (ADR-240); what is left out stays as it is.
     */
    fun convertNoteToTask(
        model: JournalModel,
        index: Int,
        newText: String? = null,
        fieldTags: List<String>? = null,
    ): EditOutcome {
        if (index !in 0 until model.size) return EditOutcome.Rejected(RejectReason.INDEX_OUT_OF_RANGE)
        val note = model.kindAt(index) as? LineKind.Note ?: return EditOutcome.Rejected(RejectReason.NOT_A_NOTE)

        return convert(model, index, note, note.indent + "- [ ] ", newText, fieldTags) { after ->
            after is LineKind.Task && after.state == TaskState.PENDING
        }
    }

    /**
     * `- [ ] texto` becomes `- texto` (spec 03 section 3.11, ADR-240): only the checkbox goes, with the one space after it if
     * there is one. Any other state than pending would be lost, so only a pending task is converted. [newText] and
     * [fieldTags] as in [convertNoteToTask].
     */
    fun convertTaskToNote(
        model: JournalModel,
        index: Int,
        newText: String? = null,
        fieldTags: List<String>? = null,
    ): EditOutcome {
        if (index !in 0 until model.size) return EditOutcome.Rejected(RejectReason.INDEX_OUT_OF_RANGE)
        val task = model.kindAt(index) as? LineKind.Task ?: return EditOutcome.Rejected(RejectReason.NOT_A_TASK)
        if (task.state != TaskState.PENDING) return EditOutcome.Rejected(RejectReason.TRANSITION_NOT_SUPPORTED)

        return convert(model, index, task, task.indent + "- ", newText, fieldTags) { after -> after is LineKind.Note }
    }

    /**
     * The line of [entry] with [head], the one of the other kind ([isOther]), in place of its own. What follows it stays byte
     * for byte, unless there is a [newText] or [fieldTags] that changes it: then it is the normalized one of an edit.
     */
    private fun convert(
        model: JournalModel,
        index: Int,
        entry: LineKind.Entry,
        head: String,
        newText: String?,
        fieldTags: List<String>?,
        isOther: (LineKind.Entry) -> Boolean,
    ): EditOutcome {
        val text = newText ?: entry.text
        val tags = fieldTags ?: entry.tags
        val nothingGiven = newText == null && fieldTags == null
        // Its own text as it is in the file: normalizing could read more tags in it. Blank text is never accepted.
        val own = text.isNotBlank() && text == entry.text && sameTags(tags.distinct(), entry.tags.distinct())
        if (!nothingGiven && !own) {
            when (val n = TextNormalizer.normalize(text, tags)) {
                is NormalizedText.Rejected -> return EditOutcome.Rejected(n.reason)
                is NormalizedText.Ok -> if (!isUnchanged(entry, n)) return rewrite(model, index, entry, head, n, isOther)
            }
        }
        return replace(model, index, entry, head, entry.rawText, entry.tags, entry.text, isOther)
    }

    /** Whether saving [normalized] on [entry] would change nothing (D-13). */
    private fun isUnchanged(entry: LineKind.Entry, normalized: NormalizedText.Ok): Boolean =
        normalized.text == entry.text.trim() && sameTags(entry.tags.distinct(), normalized.tags)

    /** The line of [entry] as [head] and then [normalized]. */
    private fun rewrite(
        model: JournalModel,
        index: Int,
        entry: LineKind.Entry,
        head: String,
        normalized: NormalizedText.Ok,
        isExpected: (LineKind.Entry) -> Boolean,
    ): EditOutcome {
        val body = normalized.tags.joinToString("") { "$$it: " } + normalized.text
        return replace(model, index, entry, head, body, normalized.tags, normalized.text, isExpected)
    }

    /**
     * The line of [entry] as [head] and then [body], with its own separator, refused unless it reads as an entry of the kind
     * [isExpected] wants, on the same level and with these [tags] and [text] (ADR-114).
     */
    private fun replace(
        model: JournalModel,
        index: Int,
        entry: LineKind.Entry,
        head: String,
        body: String,
        tags: List<String>,
        text: String,
        isExpected: (LineKind.Entry) -> Boolean,
    ): EditOutcome {
        val old = model.document.lines[index]
        val replacement = RawLine(head + body, old.eol)

        val after = EntryScanner.scan(replacement.text)
        if (after !is LineKind.Entry || !isExpected(after) || after.level != entry.level ||
            after.rawText != body || after.tags != tags || after.text != text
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
