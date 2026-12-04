package dev.tonatiuham.dotmark.core.model

import java.time.LocalDate

/**
 * The classification of a [Document]: line i of the model describes line i of the document.
 * [dateOf] is the original date of an entry (03 3.3); [yearOf] the year heading in force at that line.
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
        require(this.kinds.size == document.lines.size) { "one kind per document line" }
        require(this.dates.size == this.kinds.size && this.years.size == this.kinds.size) { "parallel lists" }
    }

    val size: Int get() = kinds.size

    fun kindAt(i: Int): LineKind = kinds[i]

    fun dateOf(i: Int): LocalDate? = dates[i]

    fun yearOf(i: Int): Int? = years[i]
}
