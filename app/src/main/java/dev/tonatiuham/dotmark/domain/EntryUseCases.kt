package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.core.action.Action
import dev.tonatiuham.dotmark.core.action.Actions
import dev.tonatiuham.dotmark.core.action.MigrationActions
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.data.FileRepository
import dev.tonatiuham.dotmark.data.WriteOutcome

/**
 * Entry creation over the repository (spec 07). Every write is a core action passed to [FileRepository.write]; the
 * raw text and the field tags go to core untouched, because core's TextNormalizer owns every text rule (line breaks
 * to spaces, `$NAME: ` prefixes to uppercase tags, trimming): this class never rewrites, trims, uppercases or joins
 * text. The only check made here is [String.isBlank], the "no se permite confirmar con el texto vacío" rule of
 * spec 07 section 3, so blank input never reaches the repository.
 *
 * Nothing here pushes an undo entry: only complete, migrate, cancel and delete are undoable (D-07, ADR-138).
 */
class EntryUseCases(
    private val repository: FileRepository,
    private val undo: UndoStack,
    private val clock: Clock,
) {
    /**
     * Adds a task or note under today's heading. "Today" is read here, when the call is made, so a confirm after
     * midnight goes under the new day (spec 07 section 6).
     */
    suspend fun createEntry(kind: NewEntryKind, rawText: String, tags: List<String>): UseCaseResult {
        if (rawText.isBlank()) return UseCaseResult.RolledBack(EMPTY_TEXT)
        return run(Actions.createEntry(clock.today(), kind, rawText, tags))
    }

    /**
     * Adds a subtask or subnote to the first-level entry [parentIndex] of [model], the model the edit sheet was
     * opened from. A parent that is not a first-level entry (also an index outside [model]) is refused before any
     * write (ADR-037). A parent that changed outside the app is discarded by the repository and comes back as Warn.
     */
    suspend fun createChild(
        model: JournalModel,
        parentIndex: Int,
        kind: NewEntryKind,
        rawText: String,
        tags: List<String>,
    ): UseCaseResult {
        if (rawText.isBlank()) return UseCaseResult.RolledBack(EMPTY_TEXT)
        if (parentIndex !in 0 until model.size || !model.isFirstLevel(parentIndex)) {
            return UseCaseResult.RolledBack(NOT_FIRST_LEVEL)
        }
        return run(MigrationActions.createChild(model, parentIndex, kind, rawText, tags))
    }

    /** The only place a [WriteOutcome] is mapped; exhaustive on purpose, no else branch. */
    private suspend fun run(action: Action): UseCaseResult = when (val outcome = repository.write(action)) {
        is WriteOutcome.Written -> UseCaseResult.Done(warnings = outcome.warnings)
        WriteOutcome.NoChange -> UseCaseResult.Done()
        is WriteOutcome.Discarded -> UseCaseResult.Warn(outcome.info)
        is WriteOutcome.Rejected -> UseCaseResult.RolledBack("Rejected")
        is WriteOutcome.NotWritable -> UseCaseResult.RolledBack("NotWritable")
        is WriteOutcome.Failed -> UseCaseResult.RolledBack("Failed")
    }

    private companion object {
        const val EMPTY_TEXT = "EMPTY_TEXT"
        const val NOT_FIRST_LEVEL = "NOT_FIRST_LEVEL"
    }
}
