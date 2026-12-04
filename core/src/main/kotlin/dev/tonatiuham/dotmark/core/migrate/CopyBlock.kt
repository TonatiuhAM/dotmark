package dev.tonatiuham.dotmark.core.migrate

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind

/**
 * The block migrate copies under the target date (spec 03 section 3.8.1, ADR-041, ADR-042, D-01, D-02, D-04).
 * Both functions are pure and depend only on the original block, never on the file's current dominant unit, so the
 * result is the same for equal input (determinism from the original block, A11).
 */
object CopyBlock {
    /**
     * Line indices copied for the migration rooted at [root], in document order, [root] first.
     * A task descendant at any depth is in the set when [copiesTask] says so, even under a done or cancelled
     * intermediate (D-01); a note is in the set when its parent entry is (D-02, recursively). Opaque and malformed
     * lines are not part of the hierarchy and are never copied.
     */
    fun copySet(model: JournalModel, root: Int, copiesTask: (Int) -> Boolean): List<Int> {
        val set = ArrayList<Int>()
        val members = HashSet<Int>()
        set.add(root)
        members.add(root)
        // descendantsOf is ascending and a parent always precedes its children, so a parent is decided first.
        for (j in model.descendantsOf(root)) {
            val copied = when (model.kindAt(j)) {
                is LineKind.Task -> copiesTask(j)
                is LineKind.Note -> model.parentOf(j)?.let { it in members } == true
                else -> false
            }
            if (copied) {
                set.add(j)
                members.add(j)
            }
        }
        return set
    }

    /**
     * For each position k of [set], the position in [set] of the nearest copied ancestor of `set[k]`, or -1 for the
     * root (position 0). A copied node hangs from that ancestor, so no level is left orphan.
     */
    fun copyParents(model: JournalModel, set: List<Int>): List<Int> {
        val position = HashMap<Int, Int>()
        set.forEachIndexed { k, index -> position[index] = k }
        return set.mapIndexed { k, index ->
            if (k == 0) {
                -1
            } else {
                var p = model.parentOf(index)
                while (p != null && p !in position) p = model.parentOf(p)
                checkNotNull(p?.let { position[it] }) { "copied node without a copied ancestor" }
            }
        }
    }

    /**
     * The lines of the copy: the root is a first-level `- [ ] ` + rawText; every other node is indented with its own
     * original unit kind (tab when its original indent starts with a tab, else four spaces) once per copy depth, copy
     * depth being its nearest copied ancestor's depth + 1. Tasks become `- [ ] ` + rawText and notes `- ` + rawText,
     * with rawText copied code unit for code unit (A11).
     */
    fun copyLines(model: JournalModel, set: List<Int>): List<String> {
        val parents = copyParents(model, set)
        val depths = IntArray(set.size)
        return set.mapIndexed { k, index ->
            depths[k] = if (k == 0) 0 else depths[parents[k]] + 1
            val entry = model.kindAt(index) as LineKind.Entry
            val unit = if (entry.indent.startsWith("\t")) "\t" else "    "
            val head = if (entry is LineKind.Task) "- [ ] " else "- "
            unit.repeat(depths[k]) + head + entry.rawText
        }
    }
}
