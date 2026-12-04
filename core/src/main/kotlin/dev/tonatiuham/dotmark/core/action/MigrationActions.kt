package dev.tonatiuham.dotmark.core.action

import dev.tonatiuham.dotmark.core.insertion.Insertions
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.core.migrate.MigrationEdits
import dev.tonatiuham.dotmark.core.migrate.MigrationOutcome
import dev.tonatiuham.dotmark.core.model.JournalModel
import java.time.LocalDate

/**
 * Action factories for the compound and child actions of Phase 3 (spec 04 section 3.5, spec 06 section 3.2).
 * Migrate and un-migrate require the original line and its whole descendant block unchanged on retry (D-07); the
 * copy part (the insertion for migrate, the copy search and identity check for un-migrate) is recomputed on the
 * fresh content inside the same plan, so the whole action is resolved all-or-nothing.
 */
object MigrationActions {
    /** [targetDate] is captured by the caller when the user confirms; retries reuse it (no clock re-read). */
    fun migrate(model: JournalModel, index: Int, targetDate: LocalDate): AnchoredAction =
        anchored(model, index, ActionKind.MIGRATE, withDescendants = true) { m, i ->
            MigrationEdits.migrate(m, i, targetDate).toPlanResult()
        }

    fun unmigrate(model: JournalModel, index: Int): AnchoredAction =
        anchored(model, index, ActionKind.UNMIGRATE, withDescendants = true) { m, i ->
            MigrationEdits.unmigrate(m, i).toPlanResult()
        }

    /**
     * Anchored on the parent line only (RESEARCH A13, flagged): when the parent is not re-found unchanged in its day
     * the insertion is discarded instead of being retried under another line; with the parent re-found the child
     * position (D-09) is recomputed on the fresh content.
     */
    fun createChild(
        model: JournalModel,
        parentIndex: Int,
        kind: NewEntryKind,
        rawText: String,
        fieldTags: List<String>,
    ): AnchoredAction =
        anchored(model, parentIndex, ActionKind.CREATE_CHILD, withDescendants = false) { m, i ->
            Insertions.createChild(m, i, kind, rawText, fieldTags).toPlanResult()
        }

    private fun MigrationOutcome.toPlanResult(): PlanResult = when (this) {
        is MigrationOutcome.Ready ->
            PlanResult.Ready(edit, if (copyKept) setOf(ActionWarning.COPY_KEPT) else emptySet())
        is MigrationOutcome.Rejected -> PlanResult.Rejected(reason)
    }

    private fun anchored(
        model: JournalModel,
        index: Int,
        kind: ActionKind,
        withDescendants: Boolean,
        plan: (JournalModel, Int) -> PlanResult,
    ): AnchoredAction {
        require(index in 0 until model.size) { "index out of range" }
        return AnchoredAction(
            AttemptedAction(kind, model.document.lines[index].text),
            Anchors.anchor(model, index, withDescendants),
            plan,
        )
    }
}
