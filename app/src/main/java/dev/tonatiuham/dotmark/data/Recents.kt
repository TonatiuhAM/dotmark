package dev.tonatiuham.dotmark.data

/** Maximum number of recent files kept (D-13, spec 04 section 3.2). */
const val MAX_RECENTS = 5

/**
 * Recents after using [used]: it goes first, the rest keep their order without
 * it, and the list is cut to [MAX_RECENTS]. Paths are compared as exact
 * strings (no canonicalization).
 */
fun recentsAfterUse(current: List<String>, used: String): List<String> =
    (listOf(used) + current.filterNot { it == used }).take(MAX_RECENTS)

/** Recents after an explicit removal of [removed] (exact string match). */
fun recentsAfterRemove(current: List<String>, removed: String): List<String> =
    current.filterNot { it == removed }
