package dev.tonatiuham.dotmark.core.model

/**
 * The copy of the migrated task at [index]: the first-level task (any state, dated) whose `rawText` equals
 * the original's exactly, on the earliest date later than the original's; ties go to the smallest index
 * (ADR-086, D-17). Null when [index] is not a dated MIGRATED task or no candidate exists.
 *
 * The relation is deduced from the file on every call and never stored.
 */
fun JournalModel.findMigrationCopy(index: Int): Int? {
    val original = kindAt(index) as? LineKind.Task ?: return null
    if (original.state != TaskState.MIGRATED) return null
    val originalDate = dateOf(index) ?: return null
    var best: Int? = null
    for (j in 0 until size) {
        val candidate = kindAt(j) as? LineKind.Task ?: continue
        if (!isFirstLevel(j)) continue
        val date = dateOf(j) ?: continue
        if (!date.isAfter(originalDate) || candidate.rawText != original.rawText) continue
        val bestDate = best?.let { dateOf(it) }
        if (bestDate == null || date.isBefore(bestDate)) best = j
    }
    return best
}
