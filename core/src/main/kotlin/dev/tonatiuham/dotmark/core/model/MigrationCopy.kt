package dev.tonatiuham.dotmark.core.model

/**
 * Line index of the copy of the migrated task at [index], or null (spec 03 section 3.9.1, ADR-086, D-17).
 *
 * [index] must be a [LineKind.Task] in state [TaskState.MIGRATED] with an original date. Its copy is a first-level
 * Task (any state) with a date strictly later than the original's and a `rawText` exactly equal to the original's
 * (case, trailing whitespace and the space after `]` all count). Among candidates the earliest date wins, ties
 * broken by file order. The relation is recomputed from this model on every call and never stored.
 */
fun JournalModel.findMigrationCopy(index: Int): Int? {
    val original = kindAt(index) as? LineKind.Task ?: return null
    if (original.state != TaskState.MIGRATED) return null
    val originalDate = dateOf(index) ?: return null

    var best: Int? = null
    var bestDate = originalDate
    for (j in 0 until size) {
        if (j == index) continue
        val candidate = kindAt(j) as? LineKind.Task ?: continue
        if (!isFirstLevel(j)) continue
        val date = dateOf(j) ?: continue
        if (!date.isAfter(originalDate)) continue
        if (candidate.rawText != original.rawText) continue
        // Strictly earlier replaces; equal keeps the smaller index (file order).
        if (best == null || date.isBefore(bestDate)) {
            best = j
            bestDate = date
        }
    }
    return best
}
