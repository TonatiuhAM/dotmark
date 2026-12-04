package dev.tonatiuham.dotmark.core.action

import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.core.model.JournalModel
import java.time.LocalDate

/** RED stub: anchoring is real, the plans do nothing yet. */
object MigrationActions {
    fun migrate(model: JournalModel, index: Int, targetDate: LocalDate): AnchoredAction =
        anchored(model, index, ActionKind.MIGRATE, withDescendants = true) { _, _ -> PlanResult.NoChange }

    fun unmigrate(model: JournalModel, index: Int): AnchoredAction =
        anchored(model, index, ActionKind.UNMIGRATE, withDescendants = true) { _, _ -> PlanResult.NoChange }

    fun createChild(
        model: JournalModel,
        parentIndex: Int,
        kind: NewEntryKind,
        rawText: String,
        fieldTags: List<String>,
    ): AnchoredAction =
        anchored(model, parentIndex, ActionKind.CREATE_CHILD, withDescendants = false) { _, _ -> PlanResult.NoChange }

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
