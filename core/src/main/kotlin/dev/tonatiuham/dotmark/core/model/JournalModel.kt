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
    parents: IntArray,
) {
    private val kinds: List<LineKind> = kinds.toList()
    private val dates: List<LocalDate?> = dates.toList()
    private val years: List<Int?> = years.toList()
    private val parents: IntArray = parents.copyOf()
    private val children: List<List<Int>>

    init {
        require(this.kinds.size == document.lines.size) { "one kind per document line" }
        require(this.dates.size == this.kinds.size && this.years.size == this.kinds.size) { "parallel lists" }
        require(this.parents.size == this.kinds.size) { "one parent link per line" }
        val built = List(this.kinds.size) { ArrayList<Int>() }
        for (i in this.parents.indices) if (this.parents[i] >= 0) built[this.parents[i]].add(i)
        children = built
    }

    val size: Int get() = kinds.size

    fun kindAt(i: Int): LineKind = kinds[i]

    fun dateOf(i: Int): LocalDate? = dates[i]

    fun yearOf(i: Int): Int? = years[i]

    /** The nearest previous entry with a lower level, unbroken by a valid heading (D-08); null for non-entries (D-10). */
    fun parentOf(i: Int): Int? = parents[i].takeIf { it >= 0 }

    /** Direct children in ascending file order; never contains a MalformedEntry (D-10). */
    fun childrenOf(i: Int): List<Int> = children[i]

    /** Every entry whose ancestor chain contains [i], ascending. Not contiguous across opaque lines (D-07). */
    fun descendantsOf(i: Int): List<Int> {
        val out = ArrayList<Int>()
        val pending = ArrayDeque(children[i])
        while (pending.isNotEmpty()) {
            val next = pending.removeFirst()
            out.add(next)
            pending.addAll(children[next])
        }
        out.sort()
        return out
    }

    /** Number of ancestors of [i]. */
    fun depthOf(i: Int): Int {
        var depth = 0
        var p = parents[i]
        while (p >= 0) {
            depth++
            p = parents[p]
        }
        return depth
    }

    /** An Entry (Task or Note) with no parent. */
    fun isFirstLevel(i: Int): Boolean = kinds[i] is LineKind.Entry && parents[i] < 0

    /** Own tags then the parent's effective tags, transitively, exact duplicates dropped keeping the first (D-19). */
    fun effectiveTagsOf(i: Int): List<String> {
        return when (val kind = kinds[i]) {
            is LineKind.MalformedEntry -> kind.inner.tags // own tags only, outside the hierarchy (D-10)
            is LineKind.Entry -> {
                val out = LinkedHashSet<String>()
                var current = i
                while (current >= 0) {
                    out.addAll((kinds[current] as LineKind.Entry).tags)
                    current = parents[current]
                }
                out.toList()
            }
            else -> emptyList()
        }
    }

    /** The indentation unit most valid indented entry lines use; FOUR_SPACES only when spaces outnumber tabs (D-18). */
    val dominantIndentUnit: IndentUnit by lazy {
        var tabs = 0
        var spaces = 0
        for (kind in kinds) {
            if (kind is LineKind.Entry && kind.level >= 1) {
                if (kind.indent.startsWith('\t')) tabs++ else spaces++
            }
        }
        if (spaces > tabs) IndentUnit.FOUR_SPACES else IndentUnit.TAB
    }
}
