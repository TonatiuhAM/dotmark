package dev.tonatiuham.dotmark.core.writer

import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.edit.LineOp
import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.core.parse.EntryScanner

/**
 * State changes of 06 3.1 and 3.3 as edits: tap on the circle, cancel and un-cancel (EDIT-01), with the
 * parent drag of ADR-089 as clarified by D-09 and D-10 (EDIT-02).
 *
 * Every op is a [LineOp.ReplaceStateChar]: only the state code point of a line changes (03 3.4). Migrate
 * and un-migrate are not here (D-06). Transitions the spec does not list are rejected (D-20).
 */
object StateEdits {
    private const val PENDING_CHAR = " "
    private const val DONE_CHAR = "x"
    private const val CANCEL_CHAR = "-"

    /**
     * 06 3.1: PENDING, UNKNOWN, MIGRATED and CANCELLED become `x` (and drag pending descendants, D-09);
     * DONE becomes ` ` and changes only that task (ADR-089).
     */
    fun tapCircle(model: JournalModel, index: Int): EditOutcome {
        val task = taskAt(model, index) ?: return reject(model, index)
        return when (task.state) {
            TaskState.PENDING, TaskState.UNKNOWN, TaskState.MIGRATED, TaskState.CANCELLED ->
                build(model, index, task, DONE_CHAR, drag = true)
            TaskState.DONE -> build(model, index, task, PENDING_CHAR, drag = false)
        }
    }

    /** 06 3.3: PENDING and UNKNOWN become `-` (never `/`) and drag pending descendants; nothing else is listed. */
    fun cancel(model: JournalModel, index: Int): EditOutcome {
        val task = taskAt(model, index) ?: return reject(model, index)
        return when (task.state) {
            TaskState.PENDING, TaskState.UNKNOWN -> build(model, index, task, CANCEL_CHAR, drag = true)
            else -> EditOutcome.Rejected(RejectReason.TRANSITION_NOT_SUPPORTED)
        }
    }

    /** 06 3.3: a cancelled task (`-` or `/`) becomes ` `; only that task changes (ADR-045). */
    fun uncancel(model: JournalModel, index: Int): EditOutcome {
        val task = taskAt(model, index) ?: return reject(model, index)
        return when (task.state) {
            TaskState.CANCELLED -> build(model, index, task, PENDING_CHAR, drag = false)
            else -> EditOutcome.Rejected(RejectReason.TRANSITION_NOT_SUPPORTED)
        }
    }

    private fun taskAt(model: JournalModel, index: Int): LineKind.Task? =
        if (index in 0 until model.size) model.kindAt(index) as? LineKind.Task else null

    private fun reject(model: JournalModel, index: Int): EditOutcome =
        if (index !in 0 until model.size) {
            EditOutcome.Rejected(RejectReason.INDEX_OUT_OF_RANGE)
        } else {
            EditOutcome.Rejected(RejectReason.NOT_A_TASK)
        }

    /** The target first, then (when dragging) its PENDING/UNKNOWN descendant tasks in ascending order (D-09, D-10). */
    private fun build(
        model: JournalModel,
        index: Int,
        task: LineKind.Task,
        newChar: String,
        drag: Boolean,
    ): EditOutcome {
        val targets = ArrayList<Pair<Int, LineKind.Task>>()
        targets.add(index to task)
        if (drag) {
            for (j in model.descendantsOf(index)) {
                val descendant = model.kindAt(j) as? LineKind.Task ?: continue
                if (descendant.state == TaskState.PENDING || descendant.state == TaskState.UNKNOWN) {
                    targets.add(j to descendant)
                }
            }
        }
        val ops = ArrayList<LineOp>(targets.size)
        for ((i, t) in targets) {
            val op = LineOp.ReplaceStateChar(i, model.document.lines[i], t.stateOffset, t.stateChar, newChar)
            if (!reparsesAsIntended(op, t, newChar)) return EditOutcome.Rejected(RejectReason.REPARSE_MISMATCH)
            ops.add(op)
        }
        return EditOutcome.Ready(Edit(ops))
    }

    /** EDIT-05 / D-14: the written line must scan back to the same task with only its state changed. */
    private fun reparsesAsIntended(op: LineOp.ReplaceStateChar, before: LineKind.Task, newChar: String): Boolean {
        val after = EntryScanner.scan(op.written().text) as? LineKind.Task ?: return false
        return after.level == before.level &&
            after.rawText == before.rawText &&
            after.tags == before.tags &&
            after.stateChar == newChar &&
            after.state == TaskState.fromStateChar(newChar)
    }
}
