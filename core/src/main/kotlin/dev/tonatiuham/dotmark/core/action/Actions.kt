package dev.tonatiuham.dotmark.core.action

import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.core.model.JournalModel
import java.time.LocalDate

/**
 * Action factories for the Phase 2 and 3 writers. Each takes the model the user acted on and returns an [Action]
 * the repository can replay on fresh content (spec 04 section 3.5).
 */
object Actions {
    private val notYet = PlanResult.Rejected(RejectReason.REPARSE_MISMATCH)

    fun createEntry(targetDate: LocalDate, kind: NewEntryKind, rawText: String, fieldTags: List<String>): Action =
        InsertAction(AttemptedAction(ActionKind.CREATE_ENTRY, rawText)) { _ -> notYet }

    fun tapCircle(model: JournalModel, index: Int): Action = stub(model, index, ActionKind.TOGGLE_DONE, true)

    fun cancel(model: JournalModel, index: Int): Action = stub(model, index, ActionKind.CANCEL, true)

    fun deleteEntry(model: JournalModel, index: Int): Action = stub(model, index, ActionKind.DELETE_ENTRY, true)

    fun uncancel(model: JournalModel, index: Int): Action = stub(model, index, ActionKind.UNCANCEL, false)

    fun editEntry(model: JournalModel, index: Int, newText: String, fieldTags: List<String>): Action =
        stub(model, index, ActionKind.EDIT_ENTRY, false)

    fun convertNoteToTask(model: JournalModel, index: Int): Action = stub(model, index, ActionKind.CONVERT_NOTE, false)

    fun fixDayHeading(model: JournalModel, index: Int): Action = stub(model, index, ActionKind.FIX_DAY_HEADING, false)

    fun hoistMalformedEntry(model: JournalModel, index: Int): Action =
        stub(model, index, ActionKind.HOIST_MALFORMED, false)

    fun makeChildOfPrevious(model: JournalModel, index: Int): Action =
        stub(model, index, ActionKind.CHILD_OF_PREVIOUS, false)

    private fun stub(model: JournalModel, index: Int, kind: ActionKind, withDescendants: Boolean): Action =
        AnchoredAction(
            AttemptedAction(kind, model.document.lines[index].text),
            Anchors.anchor(model, index, withDescendants),
        ) { _, _ -> notYet }
}
