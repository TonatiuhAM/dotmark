package dev.tonatiuham.dotmark.core.parse

import dev.tonatiuham.dotmark.core.model.LineKind

/**
 * Parent links between entries (spec 03 section 3.5, ADR-036, ADR-037). An entry's parent is the nearest previous
 * [LineKind.Entry] with a lower level. A valid year or day heading ends every open parent (D-08); malformed day
 * headings, opaque lines and malformed entries never touch the hierarchy (D-08, D-10). Derived on every parse,
 * never stored in the file (ADR-085).
 */
object Hierarchy {
    /** One value per line: the index of the parent entry, or -1 for no parent (also for every non-entry line). */
    fun parents(kinds: List<LineKind>): IntArray {
        val parents = IntArray(kinds.size) { -1 }
        // Stack of entry indices with strictly increasing levels from bottom to top.
        val stack = IntArray(kinds.size)
        var top = 0
        for (i in kinds.indices) {
            when (val kind = kinds[i]) {
                is LineKind.YearHeading, is LineKind.DayHeading -> top = 0
                is LineKind.Entry -> {
                    while (top > 0 && (kinds[stack[top - 1]] as LineKind.Entry).level >= kind.level) top--
                    parents[i] = if (top > 0) stack[top - 1] else -1
                    stack[top++] = i
                }
                else -> Unit
            }
        }
        return parents
    }
}
