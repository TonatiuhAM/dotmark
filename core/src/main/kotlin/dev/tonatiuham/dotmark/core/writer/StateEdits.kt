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
 * State-change actions of spec 06 sections 3.1 and 3.3 as edits: tap on the circle, cancel and un-cancel.
 * Each action only ever replaces the state character of a task line (spec 03 section 3.4); completing or
 * cancelling a parent also writes the same character on its PENDING or UNKNOWN descendant tasks at any depth
 * (ADR-089, D-09, D-10). Migrate and un-migrate are not here (D-06).
 */
object StateEdits {
    private const val DONE = "x"
    private const val PENDING = " "
    private const val CANCELLED = "-"

    /** PENDING, UNKNOWN, MIGRATED and CANCELLED -> `x` (with drag); DONE -> ` ` (parent only). */
    fun tapCircle(model: JournalModel, index: Int): EditOutcome =
        change(model, index) { state ->
            when (state) {
                TaskState.DONE -> Target(PENDING, drag = false)
                TaskState.PENDING, TaskState.UNKNOWN, TaskState.MIGRATED, TaskState.CANCELLED ->
                    Target(DONE, drag = true)
            }
        }

    /** PENDING and UNKNOWN -> `-` (with drag); every other state is not a listed transition. */
    fun cancel(model: JournalModel, index: Int): EditOutcome =
        change(model, index) { state ->
            when (state) {
                TaskState.PENDING, TaskState.UNKNOWN -> Target(CANCELLED, drag = true)
                else -> null
            }
        }

    /** CANCELLED (`-` or `/`) -> ` ` for that task only; every other state is not a listed transition. */
    fun uncancel(model: JournalModel, index: Int): EditOutcome =
        change(model, index) { state ->
            when (state) {
                TaskState.CANCELLED -> Target(PENDING, drag = false)
                else -> null
            }
        }

    private class Target(val char: String, val drag: Boolean)

    private fun change(model: JournalModel, index: Int, target: (TaskState) -> Target?): EditOutcome {
        if (index !in 0 until model.size) return EditOutcome.Rejected(RejectReason.INDEX_OUT_OF_RANGE)
        val task = model.kindAt(index) as? LineKind.Task ?: return EditOutcome.Rejected(RejectReason.NOT_A_TASK)
        val chosen = target(task.state) ?: return EditOutcome.Rejected(RejectReason.TRANSITION_NOT_SUPPORTED)

        val ops = ArrayList<LineOp>()
        ops.add(op(model, index, task, chosen.char))
        if (chosen.drag) {
            for (j in model.descendantsOf(index)) {
                val d = model.kindAt(j) as? LineKind.Task ?: continue
                if (d.state == TaskState.PENDING || d.state == TaskState.UNKNOWN) {
                    ops.add(op(model, j, d, chosen.char))
                }
            }
        }

        // EDIT-05: every written line must re-parse as the same task with only its state changed.
        for (o in ops) {
            o as LineOp.ReplaceStateChar
            val before = model.kindAt(o.index) as LineKind.Task
            val after = EntryScanner.scan(o.written().text) as? LineKind.Task
            val expectedState = TaskState.fromStateChar(o.to)
            if (after == null || after.level != before.level || after.rawText != before.rawText ||
                after.tags != before.tags || after.state != expectedState
            ) {
                return EditOutcome.Rejected(RejectReason.REPARSE_MISMATCH)
            }
        }
        return EditOutcome.Ready(Edit(ops))
    }

    private fun op(model: JournalModel, index: Int, task: LineKind.Task, to: String): LineOp =
        LineOp.ReplaceStateChar(index, model.document.lines[index], task.stateOffset, task.stateChar, to)
}
