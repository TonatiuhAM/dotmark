package dev.tonatiuham.dotmark.domain

import java.util.Locale

/** What the system picker handed back, once turned into a decision (spec 15 section 6, D-13, D-14). */
sealed interface PickResult {
    /** A real local path with a `.md` name; the caller may make it the active file. */
    data class Accepted(val path: String) : PickResult

    /** The name does not end in `.md` (case-insensitive); the current file stays. */
    data object NotMarkdown : PickResult

    /** The document is not a real shared-folder path (another provider, a traversal); the current file stays. */
    data object NotLocal : PickResult
}

/**
 * Turns the authority and document id of a picked document into a real filesystem path, and gates the name
 * to `.md` (D-13, D-14). The file must be a real path because the atomic write renames inside its folder
 * (spec 04), so providers that do not expose one are refused instead of copied.
 *
 * Pure Kotlin: it takes strings, not a `Uri`, and never touches the filesystem. The document-id mapping follows
 * the ExternalStorageProvider convention (assumption A5) and is confirmed on the device in plan 04-19.
 */
object FilePathResolver {
    private const val EXTERNAL_STORAGE_AUTHORITY = "com.android.externalstorage.documents"
    private const val DOWNLOADS_AUTHORITY = "com.android.providers.downloads.documents"
    private const val PRIMARY_ROOT = "/storage/emulated/0"
    private const val STORAGE_ROOT = "/storage"
    private const val RAW_PREFIX = "raw"
    private const val MARKDOWN_SUFFIX = ".md"

    /**
     * The real path of the document, or null when it cannot be one (T-04-13): an authority outside the
     * allow-list, an id without a colon, a `..` path segment, or a `raw:` path that is not absolute.
     *
     * - external storage `primary:rel` maps to `/storage/emulated/0/rel`
     * - external storage `VOLUME:rel` maps to `/storage/VOLUME/rel`
     * - `raw:/abs/path` (external storage and downloads authorities only) passes through unchanged
     */
    fun resolve(authority: String, documentId: String): String? {
        if (authority != EXTERNAL_STORAGE_AUTHORITY && authority != DOWNLOADS_AUTHORITY) return null
        val colon = documentId.indexOf(':')
        if (colon < 0) return null
        val head = documentId.substring(0, colon)
        val rest = documentId.substring(colon + 1)
        if (hasParentSegment(rest)) return null
        return when {
            head == RAW_PREFIX -> if (rest.startsWith("/")) rest else null
            authority != EXTERNAL_STORAGE_AUTHORITY -> null
            head.isEmpty() || head.contains('/') || head == ".." -> null
            head == "primary" -> "$PRIMARY_ROOT/$rest"
            else -> "$STORAGE_ROOT/$head/$rest"
        }
    }

    /** True when the last path segment ends in `.md`, ignoring case. `a.md.txt`, `a.markdown` and `amd` are not. */
    fun isMarkdownName(path: String): Boolean =
        path.substringAfterLast('/').lowercase(Locale.ROOT).endsWith(MARKDOWN_SUFFIX)

    /** Resolves first (NotLocal when it cannot be a real path), then applies the `.md` gate. */
    fun check(authority: String, documentId: String): PickResult {
        val path = resolve(authority, documentId) ?: return PickResult.NotLocal
        return if (isMarkdownName(path)) PickResult.Accepted(path) else PickResult.NotMarkdown
    }

    private fun hasParentSegment(path: String): Boolean = path.split('/').any { it == ".." }
}
