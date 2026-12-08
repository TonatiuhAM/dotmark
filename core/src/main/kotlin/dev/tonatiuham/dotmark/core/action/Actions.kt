package dev.tonatiuham.dotmark.core.action

import dev.tonatiuham.dotmark.core.insertion.Insertions
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.writer.EntryEdits
import dev.tonatiuham.dotmark.core.writer.FixBatch
import dev.tonatiuham.dotmark.core.writer.FixEdits
import dev.tonatiuham.dotmark.core.writer.HeadingFixOutcome
import dev.tonatiuham.dotmark.core.writer.StateEdits
import java.time.LocalDate

/**
 * Action factories for the Phase 2 and 3 writers. Each takes the model the user acted on and returns an [Action]
 * the repository can replay on fresh content (spec 04 section 3.5): insertions re-run the insertion algorithm,
 * line actions re-find their target and re-run the same writer at the found index. Actions that touch a parent's
 * descendants (tap, cancel, delete) require the whole descendant block unchanged (D-07); single-line actions only
 * their own line.
 */
object Actions {
    /** [targetDate] is captured by the caller when the user confirms; retries reuse it (no clock re-read). */
    fun createEntry(targetDate: LocalDate, kind: NewEntryKind, rawText: String, fieldTags: List<String>): Action =
        InsertAction(AttemptedAction(ActionKind.CREATE_ENTRY, rawText)) { fresh ->
            Insertions.createEntry(fresh, targetDate, kind, rawText, fieldTags).toPlanResult()
        }

    fun tapCircle(model: JournalModel, index: Int): Action =
        anchored(model, index, ActionKind.TOGGLE_DONE, withDescendants = true) { m, i ->
            StateEdits.tapCircle(m, i).toPlanResult()
        }

    fun cancel(model: JournalModel, index: Int): Action =
        anchored(model, index, ActionKind.CANCEL, withDescendants = true) { m, i ->
            StateEdits.cancel(m, i).toPlanResult()
        }

    fun deleteEntry(model: JournalModel, index: Int): Action =
        anchored(model, index, ActionKind.DELETE_ENTRY, withDescendants = true) { m, i ->
            EntryEdits.deleteEntry(m, i).toPlanResult()
        }

    /** Only the parent changes (ADR-089), so its descendants are not part of the anchor. */
    fun uncancel(model: JournalModel, index: Int): Action =
        anchored(model, index, ActionKind.UNCANCEL, withDescendants = false) { m, i ->
            StateEdits.uncancel(m, i).toPlanResult()
        }

    fun editEntry(model: JournalModel, index: Int, newText: String, fieldTags: List<String>): Action =
        anchored(model, index, ActionKind.EDIT_ENTRY, withDescendants = false) { m, i ->
            EntryEdits.editEntry(m, i, newText, fieldTags).toPlanResult()
        }

    fun convertNoteToTask(model: JournalModel, index: Int): Action =
        anchored(model, index, ActionKind.CONVERT_NOTE, withDescendants = false) { m, i ->
            EntryEdits.convertNoteToTask(m, i).toPlanResult()
        }

    fun fixDayHeading(model: JournalModel, index: Int): Action =
        anchored(model, index, ActionKind.FIX_DAY_HEADING, withDescendants = false) { m, i ->
            when (val fix = FixEdits.fixDayHeading(m, i)) {
                is HeadingFixOutcome.Ready -> PlanResult.Ready(fix.edit)
                is HeadingFixOutcome.Rejected -> PlanResult.Rejected(fix.reason)
            }
        }

    fun hoistMalformedEntry(model: JournalModel, index: Int): Action =
        anchored(model, index, ActionKind.HOIST_MALFORMED, withDescendants = false) { m, i ->
            FixEdits.hoistMalformedEntry(m, i).toPlanResult()
        }

    fun makeChildOfPrevious(model: JournalModel, index: Int): Action =
        anchored(model, index, ActionKind.CHILD_OF_PREVIOUS, withDescendants = false) { m, i ->
            FixEdits.makeChildOfPrevious(m, i).toPlanResult()
        }

    /** RED stub. */
    fun fixAll(model: JournalModel, batch: FixBatch): Action =
        BatchAction(AttemptedAction(ActionKind.FIX_ALL, null), emptyList()) { _, _ -> Resolution.NoChange }

    private fun anchored(
        model: JournalModel,
        index: Int,
        kind: ActionKind,
        withDescendants: Boolean,
        plan: (JournalModel, Int) -> PlanResult,
    ): Action {
        require(index in 0 until model.size) { "index out of range" }
        return AnchoredAction(
            AttemptedAction(kind, model.document.lines[index].text),
            Anchors.anchor(model, index, withDescendants),
            plan,
        )
    }
}
