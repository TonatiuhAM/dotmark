package dev.tonatiuham.dotmark.core.model

import dev.tonatiuham.dotmark.core.parse.DayShape
import java.time.LocalDate

/** The one kind every line of the file gets (03 3.2). Classification is read-only: it never rewrites a line. */
sealed interface LineKind {
    /** `# ` plus a four-digit year. */
    data class YearHeading(val year: Int) : LineKind

    /** A valid `## DD.Mmm.Ddd` heading. */
    data class DayHeading(val date: LocalDate) : LineKind

    /** A date-shaped `##` heading that is not valid; [shape] keeps its parts for the later fix. */
    data class MalformedDayHeading(val shape: DayShape) : LineKind

    /** Blank lines, `==SECCION==`, prose, other headings, other bullets and everything before the first year. */
    data object OpaqueLine : LineKind

    /** A task or a note with a valid indentation. */
    sealed interface Entry : LineKind {
        val indent: String
        val level: Int

        /** Everything after the checkbox (and its one optional space) or after `- `, unmodified. */
        val rawText: String

        /** Own tags, uppercased, in file order. Inherited tags are not included. */
        val tags: List<String>

        /** [rawText] after the leading tag prefixes, unmodified (no trim). */
        val text: String
    }

    /**
     * [stateChar] is exactly one code point; [stateOffset] is its UTF-16 index inside the line text
     * (`indent.length + 3`; relative to the inner text when the task is inside a [MalformedEntry]).
     */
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
     * An entry-looking line whose indentation is not valid (03 3.5). Deliberately not an [Entry] (D-10).
     * [inner] is the task or note parsed from the text after the invalid indentation, with indent "" and level 0.
     */
    data class MalformedEntry(val indent: String, val inner: Entry) : LineKind
}
