package dev.tonatiuham.dotmark.core.insertion

import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.writer.NormalizedText
import dev.tonatiuham.dotmark.core.writer.TextNormalizer
import java.time.LocalDate

enum class NewEntryKind { TASK, NOTE }

/**
 * Creation of new entries as edits (spec 03 section 3.8, spec 07 section 3). Text goes through the one shared
 * [TextNormalizer] (Phase 2 D-12, D-16) and every created line is re-parsed on the edited document (Phase 2 D-14),
 * so an entry that would read back as something else is rejected instead of written.
 */
object Insertions {
    /**
     * Creates a task or note under [targetDate] (INS-01..03). [fieldTags] come before tags typed in [rawText].
     * The edit only inserts lines (plus, for a last line without final newline, its separator).
     */
    fun createEntry(
        model: JournalModel,
        targetDate: LocalDate,
        kind: NewEntryKind,
        rawText: String,
        fieldTags: List<String>,
    ): EditOutcome {
        val normalized = when (val n = TextNormalizer.normalize(rawText, fieldTags)) {
            is NormalizedText.Rejected -> return EditOutcome.Rejected(n.reason)
            is NormalizedText.Ok -> n
        }
        val plan = InsertionPlanner.underDate(model, targetDate, listOf(entryLine("", kind, normalized)))
        val reparsed = reparse(model, plan) ?: return EditOutcome.Rejected(RejectReason.REPARSE_MISMATCH)
        if (!isIntendedEntry(reparsed, plan.entryIndex, kind, normalized, level = 0)) {
            return EditOutcome.Rejected(RejectReason.REPARSE_MISMATCH)
        }
        if (reparsed.dateOf(plan.entryIndex) != targetDate) return EditOutcome.Rejected(RejectReason.REPARSE_MISMATCH)
        // Created headings must read back as the intended year and day heading.
        val dayIndex = plan.dayHeadingIndex
        if (dayIndex != null && reparsed.kindAt(dayIndex) != LineKind.DayHeading(targetDate)) {
            return EditOutcome.Rejected(RejectReason.REPARSE_MISMATCH)
        }
        val yearIndex = plan.yearHeadingIndex
        if (yearIndex != null && reparsed.kindAt(yearIndex) != LineKind.YearHeading(targetDate.year)) {
            return EditOutcome.Rejected(RejectReason.REPARSE_MISMATCH)
        }
        return EditOutcome.Ready(plan.edit)
    }

    /** RED stub: compiles the Task 3 tests; replaced by the real implementation in the GREEN commit. */
    fun createChild(
        model: JournalModel,
        parentIndex: Int,
        kind: NewEntryKind,
        rawText: String,
        fieldTags: List<String>,
    ): EditOutcome = EditOutcome.Rejected(RejectReason.REPARSE_MISMATCH)

    /** `indent + "- [ ] "` (task) or `indent + "- "` (note), then `$TAG: ` prefixes, then the text. */
    private fun entryLine(indent: String, kind: NewEntryKind, normalized: NormalizedText.Ok): String {
        val head = when (kind) {
            NewEntryKind.TASK -> "- [ ] "
            NewEntryKind.NOTE -> "- "
        }
        val prefix = normalized.tags.joinToString("") { "$$it: " }
        return indent + head + prefix + normalized.text
    }

    /** The document after applying [plan], parsed again; null when the edit does not apply. */
    private fun reparse(model: JournalModel, plan: InsertionPlan): JournalModel? {
        val applied = EditApplier.apply(model.document, plan.edit) as? ApplyResult.Applied ?: return null
        return JournalParser.parse(applied.document)
    }

    private fun isIntendedEntry(
        after: JournalModel,
        index: Int,
        kind: NewEntryKind,
        normalized: NormalizedText.Ok,
        level: Int,
    ): Boolean {
        val entry = after.kindAt(index)
        val typeMatches = when (kind) {
            NewEntryKind.TASK -> entry is LineKind.Task && entry.state == TaskState.PENDING
            NewEntryKind.NOTE -> entry is LineKind.Note
        }
        return typeMatches && entry is LineKind.Entry && entry.level == level &&
            entry.tags == normalized.tags && entry.text == normalized.text
    }
}
