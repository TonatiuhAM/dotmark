package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.core.action.Action
import dev.tonatiuham.dotmark.core.action.ActionKind
import dev.tonatiuham.dotmark.core.action.Actions
import dev.tonatiuham.dotmark.core.action.AttemptedAction
import dev.tonatiuham.dotmark.core.action.EditAction
import dev.tonatiuham.dotmark.core.action.MigrationActions
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.data.FileRepository
import dev.tonatiuham.dotmark.data.WriteOutcome

/**
 * Task actions and undo over the repository. Every write is a core action passed to [FileRepository.write]; nothing
 * here edits text. Each action takes the model the row was projected from (the rendered model) and its index: the
 * action's anchors carry what the user saw, and the repository retargets or discards them against the current file,
 * so a change between render and tap never writes another line (Pitfall 3).
 *
 * An undo entry is pushed only after a written complete, migrate, cancel, delete (D-07, ADR-138) or conversion (ADR-240).
 */
class TaskUseCases(
    private val repository: FileRepository,
    private val undo: UndoStack,
    private val clock: Clock,
) {
    /** Tap on the circle: anything not done becomes done (undoable); done becomes pending (not undoable). */
    suspend fun toggleDone(model: JournalModel, index: Int): UseCaseResult {
        val wasDone = (model.kindAt(index) as? LineKind.Task)?.state == TaskState.DONE
        return run(model, Actions.tapCircle(model, index), if (wasDone) null else UndoKind.COMPLETED, targetLine(model, index))
    }

    /** Moves the task to tomorrow's day (the clock's date plus one day, ADR-087). */
    suspend fun migrate(model: JournalModel, index: Int): UseCaseResult =
        run(
            model,
            MigrationActions.migrate(model, index, clock.today().plusDays(1)),
            UndoKind.MIGRATED,
            targetLine(model, index),
        )

    /** Reverts a migrated original; the result carries COPY_KEPT when the copy was edited. Not undoable. */
    suspend fun unmigrate(model: JournalModel, index: Int): UseCaseResult =
        run(model, MigrationActions.unmigrate(model, index), null, targetLine(model, index))

    suspend fun cancel(model: JournalModel, index: Int): UseCaseResult =
        run(model, Actions.cancel(model, index), UndoKind.CANCELLED, targetLine(model, index))

    /** Not undoable (an inverse gesture exists). */
    suspend fun uncancel(model: JournalModel, index: Int): UseCaseResult =
        run(model, Actions.uncancel(model, index), null, targetLine(model, index))

    suspend fun delete(model: JournalModel, index: Int): UseCaseResult =
        run(model, Actions.deleteEntry(model, index), UndoKind.DELETED, targetLine(model, index))

    /**
     * A pending task becomes a note, with [text] and [tags], in one write (spec 06 section 3.4.2, ADR-240); core changes only
     * the checkbox when they are the ones it has. Blank text is refused as in an edit.
     */
    suspend fun convertTaskToNote(model: JournalModel, index: Int, text: String, tags: List<String>): UseCaseResult {
        if (text.isBlank()) return UseCaseResult.RolledBack(EntryUseCases.EMPTY_TEXT)
        val action = Actions.convertTaskToNote(model, index, text, tags)
        return run(model, action, UndoKind.CONVERTED_TO_NOTE, targetLine(model, index))
    }

    /** A note becomes a pending task of its own day, as [convertTaskToNote] (NOTE-02). */
    suspend fun convertNoteToTask(model: JournalModel, index: Int, text: String, tags: List<String>): UseCaseResult {
        if (text.isBlank()) return UseCaseResult.RolledBack(EntryUseCases.EMPTY_TEXT)
        val action = Actions.convertNoteToTask(model, index, text, tags)
        return run(model, action, UndoKind.CONVERTED_TO_TASK, targetLine(model, index))
    }

    /**
     * Applies the newest undo entry. The entry is popped before its write, so it can never be applied twice. It is
     * written only through [FileRepository.write] as the recorded inverse (D-08): a Written entry offers the next
     * one; a Discarded or Rejected entry is dropped and reported; a write that could not happen puts it back. The entry
     * is planned on the model its write produced, so it is refused if another file became active since (review CR-01).
     */
    suspend fun undo(): UseCaseResult {
        val popped = undo.popWithGeneration() ?: return UseCaseResult.Done()
        val action = popped.entry.action
        return when (val outcome = repository.write(action, action.base)) {
            is WriteOutcome.Written -> UseCaseResult.Done(offerUndo = undo.peek()?.kind)
            WriteOutcome.NoChange -> UseCaseResult.Done(offerUndo = undo.peek()?.kind)
            is WriteOutcome.Discarded -> UseCaseResult.UndoDiscarded(outcome.info, undo.peek()?.kind)
            is WriteOutcome.Rejected -> UseCaseResult.UndoDiscarded(null, undo.peek()?.kind)
            is WriteOutcome.NotWritable -> restore(popped, "NotWritable")
            is WriteOutcome.Failed -> restore(popped, "Failed")
        }
    }

    /**
     * Puts a popped entry back only when the stack was not cleared since (a file switch while the undo write was in
     * flight): an entry anchored on the previous file must not reach the new file's stack (D-10).
     */
    private fun restore(popped: PoppedEntry, reason: String): UseCaseResult {
        undo.pushIfGeneration(popped.entry, popped.generation)
        return UseCaseResult.RolledBack(reason)
    }

    private fun targetLine(model: JournalModel, index: Int): String? = model.document.lines.getOrNull(index)?.text

    /** [model] is the model [action] was planned on: the repository refuses it once another file is active (review CR-01). */
    private suspend fun run(model: JournalModel, action: Action, pushKind: UndoKind?, targetLine: String?): UseCaseResult {
        val generationBeforeWrite = undo.generation
        return when (val outcome = repository.write(action, model)) {
            is WriteOutcome.Written -> {
                if (pushKind != null) {
                    val inverse = EditAction(AttemptedAction(ActionKind.UNDO, targetLine), outcome.model, outcome.inverse)
                    undo.pushIfGeneration(UndoEntry(pushKind, inverse), generationBeforeWrite)
                }
                UseCaseResult.Done(pushKind, outcome.warnings)
            }
            WriteOutcome.NoChange -> UseCaseResult.Done()
            is WriteOutcome.Discarded -> UseCaseResult.Warn(outcome.info, outcome.fresh)
            is WriteOutcome.Rejected -> UseCaseResult.RolledBack("Rejected")
            is WriteOutcome.NotWritable -> UseCaseResult.RolledBack("NotWritable")
            is WriteOutcome.Failed -> UseCaseResult.RolledBack("Failed")
        }
    }
}
