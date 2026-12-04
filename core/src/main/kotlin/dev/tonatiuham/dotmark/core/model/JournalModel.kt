package dev.tonatiuham.dotmark.core.model

import java.time.LocalDate

/**
 * A [Document] with one [LineKind], one original date, one year context and one parent link per line (line `i` of
 * the model is line `i` of the document). Immutable; holds no text of its own, so the document stays the source of
 * truth. [parents] holds the parent entry index per line, -1 for none (see `Hierarchy.parents`).
 */
class JournalModel(
    val document: Document,
    kinds: List<LineKind>,
    dates: List<LocalDate?>,
    years: List<Int?>,
    parents: IntArray,
) {
    private val kinds: List<LineKind> = kinds.toList()
    private val dates: List<LocalDate?> = dates.toList()
    private val years: List<Int?> = years.toList()
    private val parents: IntArray = parents.copyOf()

    /** Children per line in ascending order, built once; the model stays immutable. */
    private val children: List<List<Int>>

    init {
        require(this.kinds.size == document.lines.size) { "kinds must match the document line count" }
        require(this.dates.size == this.kinds.size && this.years.size == this.kinds.size) { "per-line lists must match" }
        require(this.parents.size == this.kinds.size) { "parents must match the line count" }
        val built = List(this.kinds.size) { ArrayList<Int>(0) }
        for (i in this.parents.indices) {
            val p = this.parents[i]
            if (p >= 0) {
                require(p < i && this.kinds[p] is LineKind.Entry && this.kinds[i] is LineKind.Entry) {
                    "invalid parent link"
                }
                built[p].add(i)
            }
        }
        children = built
    }

    val size: Int get() = kinds.size

    fun kindAt(i: Int): LineKind = kinds[i]

    /** Nearest valid day heading above line [i] (its year included); null for headings, opaque lines and undated entries. */
    fun dateOf(i: Int): LocalDate? = dates[i]

    /** Year of the nearest year heading at or above line [i]; null before the first one. */
    fun yearOf(i: Int): Int? = years[i]

    /** Parent entry of line [i]; null for first-level entries and for every non-entry line (D-08, D-10). */
    fun parentOf(i: Int): Int? = parents[i].takeIf { it >= 0 }

    /** Direct children of [i] in ascending file order; never includes a MalformedEntry (D-10). */
    fun childrenOf(i: Int): List<Int> = children[i]

    /** Every entry whose ancestor chain contains [i], ascending; not contiguous across opaque lines (D-07). */
    fun descendantsOf(i: Int): List<Int> {
        val out = ArrayList<Int>()
        val pending = ArrayDeque<Int>()
        pending.addAll(children[i])
        while (pending.isNotEmpty()) {
            val c = pending.removeLast()
            out.add(c)
            pending.addAll(children[c])
        }
        out.sort()
        return out
    }

    /** Number of ancestors of line [i] (0 for first-level entries and non-entries). */
    fun depthOf(i: Int): Int {
        var depth = 0
        var p = parents[i]
        while (p >= 0) {
            depth++
            p = parents[p]
        }
        return depth
    }

    /** True for an Entry (Task or Note) with no parent. */
    fun isFirstLevel(i: Int): Boolean = kinds[i] is LineKind.Entry && parents[i] < 0

    /**
     * Own tags followed by the parent's effective tags, transitively through every ancestor, exact duplicates
     * dropped keeping the first (ADR-085, D-19). A MalformedEntry has only its inner own tags (D-10); every other
     * kind has none. Derived on each call; nothing is written anywhere.
     */
    fun effectiveTagsOf(i: Int): List<String> = when (val kind = kinds[i]) {
        is LineKind.Entry -> {
            val out = LinkedHashSet<String>()
            var cur = i
            while (cur >= 0) {
                out.addAll((kinds[cur] as LineKind.Entry).tags)
                cur = parents[cur]
            }
            out.toList()
        }
        is LineKind.MalformedEntry -> kind.inner.tags.distinct()
        else -> emptyList()
    }

    /**
     * Indentation unit the file uses most (ADR-082, D-18): [IndentUnit.FOUR_SPACES] only when more valid indented
     * Task/Note lines start with a space than with a tab, otherwise [IndentUnit.TAB] (tie or no indentation).
     */
    val dominantIndentUnit: IndentUnit
        get() {
            var tabs = 0
            var spaces = 0
            for (kind in kinds) {
                if (kind is LineKind.Entry && kind.level >= 1) {
                    if (kind.indent.startsWith("\t")) tabs++ else spaces++
                }
            }
            return if (spaces > tabs) IndentUnit.FOUR_SPACES else IndentUnit.TAB
        }
}
