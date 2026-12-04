package dev.tonatiuham.dotmark.core.model

/** State of a task, read from the single character inside `[ ]` (spec 03 section 3.4, ADR-030, ADR-081). */
enum class TaskState {
    PENDING,
    DONE,
    MIGRATED,
    CANCELLED,
    UNKNOWN;

    companion object {
        /** [c] is exactly one code point as text. `-` and `/` are both CANCELLED; anything else is UNKNOWN. */
        fun fromStateChar(c: String): TaskState = when (c) {
            " " -> PENDING
            "x" -> DONE
            ">" -> MIGRATED
            "-", "/" -> CANCELLED
            else -> UNKNOWN
        }
    }
}
