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

    fun convertNoteToTask(
        model: JournalModel,
        index: Int,
        newText: String? = null,
        fieldTags: List<String>? = null,
    ): Action =
        anchored(model, index, ActionKind.CONVERT_NOTE, withDescendants = false) { m, i ->
            EntryEdits.convertNoteToTask(m, i, newText, fieldTags).toPlanResult()
        }

    fun convertTaskToNote(
        model: JournalModel,
        index: Int,
        newText: String? = null,
        fieldTags: List<String>? = null,
    ): Action =
        anchored(model, index, ActionKind.CONVERT_TASK, withDescendants = false) { m, i ->
            EntryEdits.convertTaskToNote(m, i, newText, fieldTags).toPlanResult()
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

    /**
     * "Corregir todo" (C-03, ADR-210): [batch] was computed on [model] and confirmed by the user. Each item line is
     * anchored by itself ([Anchors], spec 04 section 3.5). At write time the found indices must be strictly
     * ascending in item order and the batch re-planned on the fresh file, restricted to those indices, must give
     * the same items (kind and text) as the confirmed one; otherwise the whole batch is discarded with
     * [DiscardReason.CONTEXT_CHANGED] (ADR-126, R7). Never a partial write.
     */
    fun fixAll(model: JournalModel, batch: FixBatch): Action {
        require(batch.items.isNotEmpty()) { "an empty batch is not an action" }
        val items = batch.items
        val attempted = AttemptedAction(ActionKind.FIX_ALL, null)
        val anchors = items.map { Anchors.anchor(model, it.index, withDescendants = false) }
        return BatchAction(attempted, anchors) { fresh, found ->
            fun discard() = Resolution.Discarded(
                DiscardInfo(
                    attempted,
                    items.map { it.before },
                    found.map { fresh.document.lines[it].text },
                    DiscardReason.CONTEXT_CHANGED,
                ),
            )
            if (found.zipWithNext().any { (a, b) -> b <= a }) return@BatchAction discard()
            val replan = FixEdits.fixAll(fresh, targets = found.toSet())
            val same = replan.items.size == items.size &&
                replan.items.indices.all { i ->
                    val now = replan.items[i]
                    val confirmed = items[i]
                    now.index == found[i] && now.kind == confirmed.kind &&
                        now.before == confirmed.before && now.after == confirmed.after
                }
            if (same) Resolution.Ready(replan.edit) else discard()
        }
    }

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
