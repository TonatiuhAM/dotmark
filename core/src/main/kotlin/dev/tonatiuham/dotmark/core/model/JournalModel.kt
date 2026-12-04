package dev.tonatiuham.dotmark.core.model

import java.time.LocalDate

/**
 * A [Document] with one [LineKind], one original date and one year context per line (line `i` of the model is
 * line `i` of the document). Immutable; holds no text of its own, so the document stays the source of truth.
 */
class JournalModel(
    val document: Document,
    kinds: List<LineKind>,
    dates: List<LocalDate?>,
    years: List<Int?>,
) {
    private val kinds: List<LineKind> = kinds.toList()
    private val dates: List<LocalDate?> = dates.toList()
    private val years: List<Int?> = years.toList()

    init {
        require(this.kinds.size == document.lines.size) { "kinds must match the document line count" }
        require(this.dates.size == this.kinds.size && this.years.size == this.kinds.size) { "per-line lists must match" }
    }

    val size: Int get() = kinds.size

    fun kindAt(i: Int): LineKind = kinds[i]

    /** Nearest valid day heading above line [i] (its year included); null for headings, opaque lines and undated entries. */
    fun dateOf(i: Int): LocalDate? = dates[i]

    /** Year of the nearest year heading at or above line [i]; null before the first one. */
    fun yearOf(i: Int): Int? = years[i]
}
