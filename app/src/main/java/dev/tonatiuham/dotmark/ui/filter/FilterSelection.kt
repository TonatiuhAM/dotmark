package dev.tonatiuham.dotmark.ui.filter

import dev.tonatiuham.dotmark.domain.tags.Combiner
import dev.tonatiuham.dotmark.domain.tags.TagFilter

/** Signature-only stub for the RED step of 05.1-03 Task 1; the GREEN commit fills it in. */
internal data class FilterSelection(
    val included: List<String> = emptyList(),
    val excluded: List<String> = emptyList(),
    val combiner: Combiner = Combiner.AND,
    val grouped: Boolean = false,
) {
    fun toggleInclude(tag: String): FilterSelection = this

    fun toggleExclude(tag: String): FilterSelection = this

    fun withCombiner(combiner: Combiner): FilterSelection = this

    fun withGrouped(grouped: Boolean): FilterSelection = this

    fun toFilter(available: List<String>): TagFilter = TagFilter()

    companion object {
        fun from(filter: TagFilter, grouped: Boolean): FilterSelection = FilterSelection()
    }
}
