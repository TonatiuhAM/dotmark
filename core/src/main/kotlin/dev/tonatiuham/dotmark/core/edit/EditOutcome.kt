package dev.tonatiuham.dotmark.core.edit

/**
 * Outcome shared by every writer action: the edit to apply, nothing to do, or a reason it cannot be done.
 * Defined once here so the writer plans never edit the same file.
 */
sealed interface EditOutcome {
    /** The action computed an [Edit] ready for [EditApplier.apply] (or for the repository to re-apply on fresh content). */
    data class Ready(val edit: Edit) : EditOutcome

    /** The action is already satisfied (D-13); there is nothing to write. */
    data object NoChange : EditOutcome

    /** The action cannot be done on this line or input. */
    data class Rejected(val reason: RejectReason) : EditOutcome
}

enum class RejectReason {
    /** The target line index is outside the document. */
    INDEX_OUT_OF_RANGE,

    /** The target line is not a task. */
    NOT_A_TASK,

    /** The target line is not a note. */
    NOT_A_NOTE,

    /** The target line is not an entry (task or note). */
    NOT_AN_ENTRY,

    /** The target line is not a malformed entry. */
    NOT_MALFORMED,

    /** The spec lists no such transition for this line (D-20, CLAUDE.md rule 6). */
    TRANSITION_NOT_SUPPORTED,

    /** The entry text would be empty (ADR-057, 06 section 3.4). */
    EMPTY_TEXT,

    /** A tag in the input is not a valid tag (ADR-085). */
    INVALID_TAG,

    /** The line produced by the writer does not re-parse to the intended entry (D-14). */
    REPARSE_MISMATCH,

    /** The malformed entry has no previous entry in its day to become a subtask of (D-18). */
    NO_PREVIOUS_ENTRY,

    /** A date token of the malformed heading cannot be read, so it is not fixed (D-15). */
    HEADING_NOT_FIXABLE,
}
