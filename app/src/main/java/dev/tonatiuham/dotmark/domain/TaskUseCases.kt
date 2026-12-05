package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.core.action.Actions
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.data.FileRepository
import dev.tonatiuham.dotmark.data.WriteOutcome

/**
 * Task actions over the repository. Every write is a core [Actions] factory result passed to
 * [FileRepository.write]; nothing here edits text.
 */
class TaskUseCases(private val repository: FileRepository) {
    /**
     * Taps the circle of line [index] of [model]. [model] is the model the row was projected from (the rendered
     * model): the action's anchors carry what the user saw, and the repository retargets or discards them against
     * the current file, so a change between render and tap never writes another line (Pitfall 3).
     */
    suspend fun toggleDone(model: JournalModel, index: Int): UseCaseResult =
        when (val outcome = repository.write(Actions.tapCircle(model, index))) {
            is WriteOutcome.Written -> UseCaseResult.Done
            WriteOutcome.NoChange -> UseCaseResult.Done
            is WriteOutcome.Discarded -> UseCaseResult.Warn(outcome.info)
            is WriteOutcome.Rejected -> UseCaseResult.RolledBack("Rejected")
            is WriteOutcome.NotWritable -> UseCaseResult.RolledBack("NotWritable")
            is WriteOutcome.Failed -> UseCaseResult.RolledBack("Failed")
        }
}
