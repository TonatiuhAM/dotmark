package dev.tonatiuham.dotmark.core.action

import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.model.JournalModel

/**
 * Undo as an action (D-08): the recorded inverse [edit] of a write, with [base] the model that edit applies to
 * (the model after the write being undone). It follows the same rules as every other action when the file changed.
 */
class EditAction(
    override val attempted: AttemptedAction,
    val base: JournalModel,
    val edit: Edit,
) : Action

internal object EditRetargeter {
    fun retarget(action: EditAction, fresh: JournalModel): Resolution =
        Resolution.Rejected(RejectReason.REPARSE_MISMATCH)
}
