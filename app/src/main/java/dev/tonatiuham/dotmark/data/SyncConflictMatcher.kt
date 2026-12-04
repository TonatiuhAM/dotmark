package dev.tonatiuham.dotmark.data

/** Names-only matcher for Syncthing conflict files (spec 04 section 3.8). Skeleton for the RED step. */
object SyncConflictMatcher {
    fun matches(activeFileName: String, candidate: String): Boolean = false

    fun conflictsIn(activeFileName: String, names: List<String>): List<String> = emptyList()
}
