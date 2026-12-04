package dev.tonatiuham.dotmark.core.model

/** State of a task, derived from the single state character (03 3.4, ADR-030, ADR-081). */
enum class TaskState {
    PENDING,
    DONE,
    MIGRATED,
    CANCELLED,
    UNKNOWN;

    companion object {
        /** `" "` PENDING, `"x"` DONE, `">"` MIGRATED, `"-"` and `"/"` CANCELLED, anything else UNKNOWN (`X` included). */
        fun fromStateChar(c: String): TaskState = when (c) {
            " " -> PENDING
            "x" -> DONE
            ">" -> MIGRATED
            "-", "/" -> CANCELLED
            else -> UNKNOWN
        }
    }
}
