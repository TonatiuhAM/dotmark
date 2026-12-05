package dev.tonatiuham.dotmark.domain.tags

import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.domain.projection.ProjectedList
import java.util.Locale

/** How the included tags of a [TagFilter] combine: all of them (Y) or any of them (O); spec 09 section 3.3. */
enum class Combiner { AND, OR }

/**
 * The boolean tag condition of spec 09 section 3.3 (ADR-092): the [included] tags joined by [combiner] and the
 * [excluded] tags (NO), without parentheses or nesting. Held in memory per screen and never persisted.
 *
 * Names are compared uppercased with `Locale.ROOT`, the form core stores, so `casa` matches `CASA`.
 */
data class TagFilter(
    val included: Set<String> = emptySet(),
    val combiner: Combiner = Combiner.AND,
    val excluded: Set<String> = emptySet(),
) {
    /** False when nothing is included or excluded: such a filter keeps every row. */
    val isActive: Boolean get() = included.isNotEmpty() || excluded.isNotEmpty()

    /** True when a row with these (effective) [tags] satisfies the condition. */
    fun matches(tags: List<String>): Boolean {
        val own = tags.mapTo(HashSet()) { it.normalized() }
        if (excluded.any { it.normalized() in own }) return false
        if (included.isEmpty()) return true
        val wanted = included.map { it.normalized() }
        return when (combiner) {
            Combiner.AND -> wanted.all { it in own }
            Combiner.OR -> wanted.any { it in own }
        }
    }

    /**
     * This filter without the tags that no longer exist in [available] (spec 09 section 3.2 and section 6); the
     * combiner is kept. When nothing remains the result is inactive.
     */
    fun prunedTo(available: Set<String>): TagFilter {
        val live = available.mapTo(HashSet()) { it.normalized() }
        return copy(
            included = included.filterTo(LinkedHashSet()) { it.normalized() in live },
            excluded = excluded.filterTo(LinkedHashSet()) { it.normalized() in live },
        )
    }
}

internal fun String.normalized(): String = uppercase(Locale.ROOT)

/**
 * Keeps the rows of [list] that satisfy [filter], each evaluated by its effective tags (ADR-146). A kept row whose
 * ancestors do not satisfy the filter brings them back as [EntryRow.isContext] rows; a context row of [list] that
 * has no kept descendant is dropped. Row order is the projection order. An inactive filter returns [list] itself.
 */
fun applyFilter(list: ProjectedList, filter: TagFilter): ProjectedList =
    if (!filter.isActive) list else keepRows(list) { row -> filter.matches(row.tags) }

/**
 * The shared rule of the filter and of group-by-tag. A row is a seed when it is not already a context row of
 * [list] and [accepts] it; seeds keep their state, every ancestor of a seed that is not a seed itself stays as a
 * context row (it is in [list] already, because projections add the whole ancestor chain), everything else goes.
 */
internal fun keepRows(list: ProjectedList, accepts: (EntryRow) -> Boolean): ProjectedList {
    val model = list.model
    val position = HashMap<Int, Int>(list.rows.size * 2)
    list.rows.forEachIndexed { at, row -> position[row.index] = at }

    val seed = BooleanArray(list.rows.size) { at -> !list.rows[at].isContext && accepts(list.rows[at]) }
    val kept = seed.copyOf()
    for (at in list.rows.indices) {
        if (!seed[at]) continue
        var parent = model.parentOf(list.rows[at].index)
        while (parent != null) {
            position[parent]?.let { kept[it] = true }
            parent = model.parentOf(parent)
        }
    }
    val rows = ArrayList<EntryRow>()
    for (at in list.rows.indices) {
        if (!kept[at]) continue
        val row = list.rows[at]
        rows += if (seed[at] || row.isContext) row else row.copy(isContext = true)
    }
    return ProjectedList(model, rows)
}
