package dev.tonatiuham.dotmark.domain.tags

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind

/**
 * The tags written on line [index] itself, distinct and in file order (ADR-085): not the ones it inherits from its
 * parent, which `EntryRow.tags` carries. An edit sheet prefilled with the effective tags would write the parent's tags
 * into the child's line on save; core compares and rewrites a line by its own tags only. A line that is not an entry has
 * none.
 */
fun ownTagsOf(model: JournalModel, index: Int): List<String> {
    if (index !in 0 until model.size) return emptyList()
    return when (val kind = model.kindAt(index)) {
        is LineKind.Entry -> kind.tags.distinct()
        is LineKind.MalformedEntry -> kind.inner.tags.distinct()
        else -> emptyList()
    }
}
