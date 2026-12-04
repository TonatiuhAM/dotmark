package dev.tonatiuham.dotmark.data

/**
 * Recognizes Syncthing conflict names of the active file (spec 04 section 3.8,
 * ADR-072): `<base>.sync-conflict-<8 digits>-<6 digits>[-<id>]<.ext>`.
 *
 * It only compares names: it never opens, reads, merges, renames or deletes a
 * file, and has no `Path` or file access. The active name is matched literally
 * (case-sensitive) through [Regex.escape].
 */
object SyncConflictMatcher {

    fun matches(activeFileName: String, candidate: String): Boolean =
        patternFor(activeFileName).matches(candidate)

    /** The names in [names] that are conflicts of [activeFileName], sorted ascending. */
    fun conflictsIn(activeFileName: String, names: List<String>): List<String> {
        val pattern = patternFor(activeFileName)
        return names.filter { pattern.matches(it) }.sorted()
    }

    private fun patternFor(activeFileName: String): Regex {
        // Split at the last dot unless it is the first character (".bujo" has no extension).
        val dot = activeFileName.lastIndexOf('.')
        val (base, ext) =
            if (dot > 0) activeFileName.substring(0, dot) to activeFileName.substring(dot)
            else activeFileName to ""
        return Regex(
            "^" + Regex.escape(base) +
                "\\.sync-conflict-\\d{8}-\\d{6}(-[A-Za-z0-9]+)?" +
                Regex.escape(ext) + "$",
        )
    }
}
