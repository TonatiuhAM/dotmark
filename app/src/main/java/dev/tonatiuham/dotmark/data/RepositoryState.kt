package dev.tonatiuham.dotmark.data

import dev.tonatiuham.dotmark.core.action.ActionWarning
import dev.tonatiuham.dotmark.core.action.DiscardInfo
import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.model.JournalModel

/** What the repository currently knows about the active file (spec 04 sections 3.1 to 3.3 and 6). */
sealed interface RepositoryState {
    /** Nothing has been read yet. */
    data object Loading : RepositoryState

    /** No active file is stored; the user has to choose one. */
    data object NoFile : RepositoryState

    /** All files access is not granted (or was revoked); the UI offers to grant it again. */
    data object NoPermission : RepositoryState

    /** The active file does not exist (deleted or moved). */
    data class NotFound(val path: String) : RepositoryState

    /** The active file is not valid UTF-8: shown read-only, never written (spec 03 section 3.10). */
    data class ReadOnly(val path: String) : RepositoryState

    /** The active file exists but could not be read. */
    data class ReadFailed(val path: String) : RepositoryState

    /** The active file as last read; [fingerprint] is the fingerprint of the bytes [model] was parsed from. */
    data class Loaded(val path: String, val fingerprint: String, val model: JournalModel) : RepositoryState
}

/**
 * One-shot notifications of the repository. [Written] is the hook for UI and widget refresh (spec 04 section 3.4
 * step 6); [ExternalChange] and [ActionDiscarded] carry no journal text beyond the notice data of the discard.
 */
sealed interface RepositoryEvent {
    /** The repository itself replaced the file; [fingerprint] is the new one (own write, no reload needed). */
    data class Written(val path: String, val fingerprint: String) : RepositoryEvent

    /** A read found a different fingerprint than the last known one without the repository having written it. */
    data class ExternalChange(val path: String, val fingerprint: String) : RepositoryEvent

    /** An action was discarded instead of written (spec 04 section 3.5); [info] feeds "Ver qué pasó". */
    data class ActionDiscarded(val info: DiscardInfo) : RepositoryEvent
}

/** Why nothing could be written (spec 04 section 6). */
enum class NotWritableReason { NO_FILE, NO_PERMISSION, NOT_FOUND, READ_ONLY, READ_FAILED }

/** Result of [FileRepository.write]. */
sealed interface WriteOutcome {
    /** The file was replaced. [inverse] applies to [model] and undoes the write (D-08). */
    data class Written(
        val fingerprint: String,
        val model: JournalModel,
        val inverse: Edit,
        val warnings: Set<ActionWarning>,
    ) : WriteOutcome

    /** The action would not change any byte; nothing was written. */
    data object NoChange : WriteOutcome

    /** The action was refused by its writer; nothing was written. */
    data class Rejected(val reason: RejectReason) : WriteOutcome

    /**
     * The target changed (or is gone) since the user acted; nothing was written (spec 04 section 3.5). [fresh] is the model
     * of the active file the action was resolved on, which the repository now shows; null when the action was planned on
     * another file.
     */
    data class Discarded(val info: DiscardInfo, val fresh: JournalModel? = null) : WriteOutcome

    /** The file cannot be written in its current state; nothing was written. */
    data class NotWritable(val reason: NotWritableReason) : WriteOutcome

    /** The write failed and the original is untouched; [cause] is only an exception class name. */
    data class Failed(val cause: String) : WriteOutcome
}

/** A recent file; [available] is false when it no longer exists on disk (spec 04 section 3.2). */
data class RecentFile(val path: String, val available: Boolean)
