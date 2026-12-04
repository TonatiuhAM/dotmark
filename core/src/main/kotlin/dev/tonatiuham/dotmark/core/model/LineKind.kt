package dev.tonatiuham.dotmark.core.model

import dev.tonatiuham.dotmark.core.parse.DayShape
import java.time.LocalDate

/**
 * Exactly one kind per physical line, chosen in the order YearHeading, DayHeading, MalformedDayHeading, Task,
 * Note, MalformedEntry, OpaqueLine (spec 03 section 3.2). Classification is read-only: it never alters the
 * [Document].
 */
sealed interface LineKind {
    /** `# AAAA`. */
    data class YearHeading(val year: Int) : LineKind

    /** A valid `## DD.Mmm.Ddd` under the current year. */
    data class DayHeading(val date: LocalDate) : LineKind

    /** A date-shaped `##` line that is not valid. */
    data class MalformedDayHeading(val shape: DayShape) : LineKind

    /** Everything else: prose, blank lines, section markers, other headings and bullets, anything before the first year. */
    data object OpaqueLine : LineKind

    /**
     * A task or a note with valid indentation. [rawText] is everything after `]` plus its one optional space
     * (tasks) or after `- ` (notes), unmodified. [tags] are the own `$NAME: ` prefixes uppercased; [text] is
     * [rawText] after those prefixes, unmodified (no trim).
     */
    sealed interface Entry : LineKind {
        val indent: String
        val level: Int
        val rawText: String
        val tags: List<String>
        val text: String
    }

    /** [stateChar] is exactly one code point; [stateOffset] is its UTF-16 index in the line (`indent.length + 3`). */
    data class Task(
        override val indent: String,
        override val level: Int,
        val stateChar: String,
        val stateOffset: Int,
        val state: TaskState,
        override val rawText: String,
        override val tags: List<String>,
        override val text: String,
    ) : Entry

    data class Note(
        override val indent: String,
        override val level: Int,
        override val rawText: String,
        override val tags: List<String>,
        override val text: String,
    ) : Entry

    /**
     * An entry-looking line with invalid indentation (D-10: deliberately not an [Entry]). [indent] is the invalid
     * prefix; [inner] is the Task or Note parsed from the text after it, with indent "" and level 0 (so its
     * `stateOffset` is relative to the text after [indent]).
     */
    data class MalformedEntry(val indent: String, val inner: Entry) : LineKind
}
