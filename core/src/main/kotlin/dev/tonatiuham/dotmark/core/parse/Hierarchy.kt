package dev.tonatiuham.dotmark.core.parse

import dev.tonatiuham.dotmark.core.model.LineKind

/**
 * Parent links of the entries (03 3.5), derived from the classified lines in one O(n) pass.
 *
 * A valid year or day heading ends every open parent (D-08). Malformed day headings, opaque lines and
 * malformed entries are skipped without touching the stack (D-08, D-10): a [LineKind.MalformedEntry]
 * is neither parent nor child. Levels are compared as integers across tab and 4-space lines (ADR-036, ADR-037).
 */
object Hierarchy {
    /** Index of each line's parent, or -1 when it has none (also for every non-entry line). */
    fun parents(kinds: List<LineKind>): IntArray {
        val parents = IntArray(kinds.size) { -1 }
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
