package dev.tonatiuham.dotmark.core.action

import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.model.JournalModel

/** What the user asked for, in the vocabulary of the "Ver qué pasó" notice (spec 04 section 3.5, ADR-100). */
enum class ActionKind {
    CREATE_ENTRY,
    CREATE_CHILD,
    TOGGLE_DONE,
    CANCEL,
    UNCANCEL,
    EDIT_ENTRY,
    CONVERT_NOTE,
    CONVERT_TASK,
    DELETE_ENTRY,
    FIX_DAY_HEADING,
    HOIST_MALFORMED,
    CHILD_OF_PREVIOUS,
    MIGRATE,
    UNMIGRATE,
    UNDO,
    FIX_ALL,
}

/** The attempted action as shown when it is discarded: its [kind] and the text of the target line, if any. */
data class AttemptedAction(val kind: ActionKind, val targetLine: String?)

/** Non-fatal remarks a plan attaches to a Ready result. */
enum class ActionWarning {
    /** Un-migrate reverted the original but kept the copy because it was modified (ADR-087). */
    COPY_KEPT,
}

/** What a plan decided on a given model: the same three outcomes as a writer, plus [warnings]. */
sealed interface PlanResult {
    data class Ready(val edit: Edit, val warnings: Set<ActionWarning> = emptySet()) : PlanResult

    data object NoChange : PlanResult

    data class Rejected(val reason: RejectReason) : PlanResult
}

fun EditOutcome.toPlanResult(): PlanResult = when (this) {
    is EditOutcome.Ready -> PlanResult.Ready(edit)
    EditOutcome.NoChange -> PlanResult.NoChange
    is EditOutcome.Rejected -> PlanResult.Rejected(reason)
}

/**
 * The repository receives an intent, never a precomputed [Edit] (spec 04 sections 3.4 and 3.5): every retry is
 * re-planned from the fresh model, so no index of a stale edit is ever shifted.
 */
sealed interface Action {
    val attempted: AttemptedAction
}

/** An insertion (create entry, the copy part of migrate): always retried on fresh content (spec 04 section 3.5). */
class InsertAction(
    override val attempted: AttemptedAction,
    val plan: (JournalModel) -> PlanResult,
) : Action

/**
 * An action on one concrete line: [anchor] says where the target was and what must be unchanged; [plan] re-runs
 * the writer on the fresh model at the re-found index.
 */
class AnchoredAction(
    override val attempted: AttemptedAction,
    val anchor: LineAnchor,
    val plan: (JournalModel, Int) -> PlanResult,
) : Action

/**
 * "Corregir todo" (C-03, ADR-210): one action over several independent lines, all or nothing (ADR-126, spec 04
 * section 3.5). [anchors] hold one anchor per item line, in file order; at write time every one must be re-found
 * on the fresh file, and [plan] receives the found indices (same order) to re-plan the batch there. Any anchor
 * that is missing or ambiguous discards the whole batch, so a partial batch is never written.
 */
class BatchAction(
    override val attempted: AttemptedAction,
    val anchors: List<LineAnchor>,
    val plan: (JournalModel, List<Int>) -> Resolution,
) : Action
