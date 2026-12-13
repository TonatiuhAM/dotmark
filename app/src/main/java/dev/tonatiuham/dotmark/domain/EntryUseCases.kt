package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.core.action.Action
import dev.tonatiuham.dotmark.core.action.Actions
import dev.tonatiuham.dotmark.core.action.Anchors
import dev.tonatiuham.dotmark.core.action.MigrationActions
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.writer.FixBatch
import dev.tonatiuham.dotmark.core.writer.FixEdits
import dev.tonatiuham.dotmark.core.writer.HeadingFixOutcome
import dev.tonatiuham.dotmark.data.FileRepository
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.data.WriteOutcome

/** What the heading fix would do, shown for confirmation before it is written (spec 03 section 3.9). */
sealed interface HeadingFixPreview {
    /** [current] is the heading line in the file now; [preview] is the corrected line core would write. */
    data class Ready(val current: String, val preview: String) : HeadingFixPreview

    /** Core cannot fix this heading (month unreadable or date inexistent); [reason] is the core reject reason. */
    data class CannotFix(val reason: String) : HeadingFixPreview
}

/**
 * Entry creation over the repository (spec 07). Every write is a core action passed to [FileRepository.write]; the
 * raw text and the field tags go to core untouched, because core's TextNormalizer owns every text rule (line breaks
 * to spaces, `$NAME: ` prefixes to uppercase tags, trimming): this class never rewrites, trims, uppercases or joins
 * text. The only check made here is [String.isBlank], the "no se permite confirmar con el texto vacío" rule of
 * spec 07 section 3, so blank input never reaches the repository.
 *
 * Nothing here pushes an undo entry: only complete, migrate, cancel, delete (D-07, ADR-138) and the two conversions
 * (ADR-240) are undoable, all in [TaskUseCases].
 */
class EntryUseCases(
    private val repository: FileRepository,
    private val undo: UndoStack,
    private val clock: Clock,
) {
    /**
     * Adds a task or note under today's heading of the file at [path], the active file when the composer was opened: it is
     * refused if another file became active since (review CR-01). "Today" is read here, when the call is made, so a confirm
     * after midnight goes under the new day (spec 07 section 6).
     */
    suspend fun createEntry(path: String, kind: NewEntryKind, rawText: String, tags: List<String>): UseCaseResult {
        if (rawText.isBlank()) return UseCaseResult.RolledBack(EMPTY_TEXT)
        return map(repository.write(Actions.createEntry(clock.today(), kind, rawText, tags), path))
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
        return run(model, MigrationActions.createChild(model, parentIndex, kind, rawText, tags))
    }

    /**
     * Rewrites only the entry line [index] of [model] (the model the sheet was opened from) with [newText] and
     * [tags]; core normalizes both. Saving the same text and tags changes nothing and is Done (ACT-04, ADR-057).
     */
    suspend fun editEntry(model: JournalModel, index: Int, newText: String, tags: List<String>): UseCaseResult {
        if (newText.isBlank()) return UseCaseResult.RolledBack(EMPTY_TEXT)
        return run(model, Actions.editEntry(model, index, newText, tags))
    }

    /**
     * [editEntry], with the model the entry is in afterwards: the one written, [model] itself when nothing changed, or null
     * when nothing was written. The entry keeps its [index] there: only its own line is rewritten. For a child added from
     * the edit panel, planned on the parent as it was saved (ADR-251 (c)).
     */
    suspend fun editEntryKeepingModel(
        model: JournalModel,
        index: Int,
        newText: String,
        tags: List<String>,
    ): Pair<UseCaseResult, JournalModel?> {
        if (newText.isBlank()) return UseCaseResult.RolledBack(EMPTY_TEXT) to null
        val outcome = repository.write(Actions.editEntry(model, index, newText, tags), model)
        val after = when (outcome) {
            is WriteOutcome.Written -> outcome.model
            WriteOutcome.NoChange -> model
            else -> null
        }
        return map(outcome) to after
    }

    /**
     * Where the entry at [index] of [planned] is in [fresh] after a discarded write of its panel, or null when there is no
     * telling (ADR-257 (c), spec 04 section 3.5). Pure: nothing is read or written.
     */
    fun stillThere(planned: JournalModel, index: Int, fresh: JournalModel): Int? = Anchors.stillThere(planned, index, fresh)

    /**
     * The heading as it is now and the exact line the fix would write, so the user confirms before anything is
     * written (spec 03 section 3.9). Pure: nothing is written and nothing is pushed.
     */
    fun fixHeadingPreview(model: JournalModel, index: Int): HeadingFixPreview =
        when (val fix = FixEdits.fixDayHeading(model, index)) {
            is HeadingFixOutcome.Ready ->
                HeadingFixPreview.Ready(current = model.document.lines[index].text, preview = fix.preview)
            is HeadingFixOutcome.Rejected -> HeadingFixPreview.CannotFix(fix.reason.name)
        }

    /** Writes the corrected heading; the UI calls it only after the user confirmed [fixHeadingPreview]. */
    suspend fun fixHeading(model: JournalModel, index: Int): UseCaseResult =
        run(model, Actions.fixDayHeading(model, index))

    /**
     * Every fixable format correction of [model] as one batch, for the "Corregir todo" confirmation (C-03, ADR-210).
     * Pure: nothing is written and nothing is pushed.
     */
    fun fixAllPreview(model: JournalModel): FixBatch = FixEdits.fixAll(model)

    /**
     * "Corregir todo" (C-03, ADR-210): writes the confirmed [batch] once, verified and all or nothing (ADR-126); the
     * UI calls it only after the user confirmed [fixAllPreview]. Like the single fixes it pushes no undo entry
     * (ADR-138). A batch with no items has nothing to write: it is done without touching the repository. The guard stays
     * although the app never sends an empty batch (it offers no "Corregir todo" then), because this use case is public and
     * `Actions.fixAll` throws on an empty batch; it is "nothing to fix", never a failed write (review IN-05).
     */
    suspend fun fixAll(model: JournalModel, batch: FixBatch): UseCaseResult {
        if (batch.items.isEmpty()) return UseCaseResult.Done()
        return run(model, Actions.fixAll(model, batch))
    }

    /** "Pasar a nivel superior": removes the invalid indentation of a malformed entry. */
    suspend fun hoistMalformed(model: JournalModel, index: Int): UseCaseResult =
        run(model, Actions.hoistMalformedEntry(model, index))

    /** "Hacer subtarea de la anterior": one dominant indentation unit for a malformed entry. */
    suspend fun childOfPrevious(model: JournalModel, index: Int): UseCaseResult =
        run(model, Actions.makeChildOfPrevious(model, index))

    /**
     * Whether "Hacer subtarea de la anterior" can be offered for [index]; false hides the option (ADR-117). Pure:
     * it asks core to plan the fix and writes nothing.
     */
    fun canMakeChildOfPrevious(model: JournalModel, index: Int): Boolean =
        FixEdits.makeChildOfPrevious(model, index) !is EditOutcome.Rejected

    /**
     * Makes [path] the active file (SET-02). The undo stack is cleared before the repository moves, so no entry of
     * the previous file can run against the new one (D-10); a write that finishes after the clear cannot push
     * either (generation guard of [UndoStack]). Choosing the file that is already loaded does nothing: neither the
     * stack nor the repository is touched. A path that does not exist is never made active: it would replace the working
     * file in the preferences and the recents with one that cannot be opened. The result is then
     * `RolledBack(FILE_NOT_FOUND)` and nothing changes but the recents, which are read again so a recent that no longer
     * exists shows as unavailable (spec 04 section 3.2, review WR-05). [beforeSwitch] runs once the switch is accepted (the
     * file exists) and before anything of it happens; it runs on the caller's context and must not suspend.
     */
    suspend fun switchFile(path: String, beforeSwitch: () -> Unit = {}): UseCaseResult {
        if ((repository.state.value as? RepositoryState.Loaded)?.path == path) return UseCaseResult.Done()
        if (!repository.fileExists(path)) {
            repository.refreshRecents()
            return UseCaseResult.RolledBack(FILE_NOT_FOUND)
        }
        beforeSwitch()
        undo.clear()
        repository.setActiveFile(path)
        return UseCaseResult.Done()
    }

    /**
     * Writes [action], planned on [model] (the model the sheet or list was showing): the repository refuses it once another
     * file is active (review CR-01).
     */
    private suspend fun run(model: JournalModel, action: Action): UseCaseResult = map(repository.write(action, model))

    /** The only place a [WriteOutcome] is mapped; exhaustive on purpose, no else branch. */
    private fun map(outcome: WriteOutcome): UseCaseResult = when (outcome) {
        is WriteOutcome.Written -> UseCaseResult.Done(warnings = outcome.warnings)
        WriteOutcome.NoChange -> UseCaseResult.Done()
        is WriteOutcome.Discarded -> UseCaseResult.Warn(outcome.info, outcome.fresh)
        is WriteOutcome.Rejected -> UseCaseResult.RolledBack("Rejected")
        is WriteOutcome.NotWritable -> UseCaseResult.RolledBack("NotWritable")
        is WriteOutcome.Failed -> UseCaseResult.RolledBack("Failed")
    }

    companion object {
        /** The reason of the `RolledBack` result of [switchFile] for a path that does not exist. */
        const val FILE_NOT_FOUND = "FILE_NOT_FOUND"

        /** The reason of the `RolledBack` result of every write refused because its text is blank. */
        internal const val EMPTY_TEXT = "EMPTY_TEXT"
        private const val NOT_FIRST_LEVEL = "NOT_FIRST_LEVEL"
    }
}
