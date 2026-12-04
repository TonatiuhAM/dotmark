package dev.tonatiuham.dotmark.core.writer

import dev.tonatiuham.dotmark.core.edit.RejectReason
import java.util.Locale

/** Result of [TextNormalizer.normalize]: the tags and text to write, or the reason the input is refused. */
sealed interface NormalizedText {
    /** [tags] are uppercase, field tags first, no duplicates; [text] has no line break and no surrounding space. */
    data class Ok(val tags: List<String>, val text: String) : NormalizedText

    data class Rejected(val reason: RejectReason) : NormalizedText
}

/**
 * The one normalization shared by editing and (Phase 3) creating an entry (ADR-055, ADR-057, ADR-085;
 * context decisions D-12 and D-16). It guarantees the text can never contain a line break and that every tag
 * is uppercase; it does not by itself guarantee the written line re-parses as the intended entry (D-14, which the
 * writers check on the final line).
 */
object TextNormalizer {
    /**
     * 1. Each field tag must be `[A-Za-z0-9_]+`, else INVALID_TAG; they are uppercased.
     * 2. Every CRLF, then every lone CR, then every LF becomes one space.
     * 3. Leading whitespace is dropped; then leading `$NAME: ` prefixes become tags (uppercased) and are removed
     *    with the spaces after them; then the rest is trimmed. The prefix is read before trimming the end so a
     *    text that is only `$A: ` counts as a tag with no text (EMPTY_TEXT), as it would in the file.
     * 4. Empty text is EMPTY_TEXT.
     * 5. Tags are the field tags then the text tags, exact duplicates dropped keeping the first.
     */
    fun normalize(rawText: String, fieldTags: List<String>): NormalizedText {
        val ordered = LinkedHashSet<String>()
        for (tag in fieldTags) {
            if (tag.isEmpty() || !tag.all(::isNameChar)) return NormalizedText.Rejected(RejectReason.INVALID_TAG)
            ordered.add(tag.uppercase(Locale.ROOT))
        }

        val flat = rawText.replace("\r\n", " ").replace('\r', ' ').replace('\n', ' ')
        var rest = flat.trimStart()
        while (true) {
            val end = prefixEnd(rest) ?: break
            ordered.add(rest.substring(1, end).uppercase(Locale.ROOT))
            rest = rest.substring(end + 2).trimStart()
        }
        val text = rest.trim()
        if (text.isEmpty()) return NormalizedText.Rejected(RejectReason.EMPTY_TEXT)
        return NormalizedText.Ok(ordered.toList(), text)
    }

    /** Index of the `:` of a leading `$NAME: ` prefix of [s], or null when [s] does not start with one. */
    private fun prefixEnd(s: String): Int? {
        if (s.isEmpty() || s[0] != '$') return null
        var j = 1
        while (j < s.length && isNameChar(s[j])) j++
        if (j == 1) return null
        if (j + 1 >= s.length || s[j] != ':' || s[j + 1] != ' ') return null
        return j
    }

    private fun isNameChar(c: Char): Boolean =
        c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9' || c == '_'
}
