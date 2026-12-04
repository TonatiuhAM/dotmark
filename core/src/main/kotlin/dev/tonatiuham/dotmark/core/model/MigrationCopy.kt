package dev.tonatiuham.dotmark.core.model

/**
 * Line index of the copy of the migrated task at [index], or null (spec 03 section 3.9.1, ADR-086, D-17).
 *
 * [index] must be a [LineKind.Task] in state [TaskState.MIGRATED] with an original date. Its copy is a first-level
 * Task (any state) with a `rawText` exactly equal to the original's (case, trailing whitespace and the space after
 * `]` all count) and either a date strictly later than the original's, or (OQ1, user decision 2026-12-04, amends
 * 03 section 3.9.1 and Phase 2 D-17) the SAME date and a file index greater than the original's. Among candidates
 * the earliest date wins, ties broken by file order, so a same-day copy beats a later-day one. The relation is
 * recomputed from this model on every call and never stored.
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
        // A later day, or the same day located after the original (OQ1).
        if (date.isBefore(originalDate) || (date == originalDate && j < index)) continue
        if (candidate.rawText != original.rawText) continue
        // Strictly earlier replaces; equal keeps the smaller index (file order).
        if (best == null || date.isBefore(bestDate)) {
            best = j
            bestDate = date
        }
    }
    return best
}
