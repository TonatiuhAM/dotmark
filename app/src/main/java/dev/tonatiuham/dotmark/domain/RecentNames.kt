package dev.tonatiuham.dotmark.domain

/**
 * The label each listed recent file shows in the settings and in the left panel (C-02, ADR-209, ADR-212 reading c and R6).
 *
 * The label is the file name as stored, extension included (the text after the last "/"; the whole path when there is no
 * "/"). When two or more of the [paths] share a name, each of them shows its parent folder before the name
 * ("notas/bullet-journal.md"), with more folders when one is not enough: one depth per group of equal names, the smallest at
 * which all the labels of the group differ, so the labels of a group line up. A path with fewer folders than that depth
 * shows its full path as stored. Empty segments (from "//") do not count as folders; when no depth tells the group apart,
 * every member of the group shows its full path as stored.
 *
 * Pure: the output has the size and the order of the input, and only the shown text is derived. The tap, "Quitar" and
 * TalkBack keep using the stored path, so a label never stands for a path.
 */
fun recentLabels(paths: List<String>): List<String> {
    val names = paths.map { it.substringAfterLast('/') }
    val labels = MutableList(paths.size) { index -> names[index] }
    paths.indices.groupBy { names[it] }.values.filter { it.size > 1 }.forEach { group ->
        val folders = group.associateWith { index -> paths[index].substringBeforeLast('/', "").split('/').filter { it.isNotEmpty() } }
        val deepest = folders.values.maxOf { it.size }
        for (depth in 1..deepest + 1) {
            val candidate = group.associateWith { index -> labelAt(paths[index], names[index], folders.getValue(index), depth) }
            if (candidate.values.toSet().size == group.size || depth == deepest + 1) {
                group.forEach { index -> labels[index] = candidate.getValue(index) }
                break
            }
        }
    }
    return labels
}

private fun labelAt(path: String, name: String, folders: List<String>, depth: Int): String =
    if (folders.size < depth) path else folders.takeLast(depth).joinToString("/") + "/" + name
