package dev.tonatiuham.dotmark.core.edit

/**
 * Result of a writer deciding what to do for one user action, before anything is applied. Shared by every
 * writer (task, note and heading writers) so they report in one vocabulary.
 */
sealed interface EditOutcome {
    /** The action maps to [edit]; apply it with [EditApplier.apply]. */
    data class Ready(val edit: Edit) : EditOutcome

    /** The action would not change any byte (context decision D-13); nothing to apply, nothing to record. */
    data object NoChange : EditOutcome

    /** The action is refused for [reason]; the document is untouched. */
    data class Rejected(val reason: RejectReason) : EditOutcome
}

/** Why a writer refused an action. */
enum class RejectReason {
    /** The target line index is outside the document. */
    INDEX_OUT_OF_RANGE,

    /** The target line is not a task. */
    NOT_A_TASK,

    /** The target line is not a note. */
    NOT_A_NOTE,

    /** The target line is neither a task nor a note. */
    NOT_AN_ENTRY,

    /** The target line is not malformed, so there is nothing to fix. */
    NOT_MALFORMED,

    /** The requested state transition is not supported for this state (context decision D-20). */
    TRANSITION_NOT_SUPPORTED,

    /** The text is empty after normalization (ADR-057 and spec 06 section 3.4). */
    EMPTY_TEXT,

    /** A tag does not follow the tag grammar (ADR-085). */
    INVALID_TAG,

    /** Re-parsing the edited lines did not give the expected entry (context decision D-14). */
    REPARSE_MISMATCH,

    /** There is no previous entry to become a child of (context decision D-18). */
    NO_PREVIOUS_ENTRY,

    /** The heading cannot be fixed automatically (context decision D-15). */
    HEADING_NOT_FIXABLE,
}
