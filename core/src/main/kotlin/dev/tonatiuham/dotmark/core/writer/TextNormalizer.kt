package dev.tonatiuham.dotmark.core.writer

import dev.tonatiuham.dotmark.core.edit.RejectReason
import java.util.Locale

/** Result of [TextNormalizer.normalize]: the tags and text to write, or the reason the input is rejected. */
sealed interface NormalizedText {
    /** [tags] uppercase, field tags first, no duplicates; [text] one line, trimmed, never empty. */
    data class Ok(val tags: List<String>, val text: String) : NormalizedText

    data class Rejected(val reason: RejectReason) : NormalizedText
}

/**
 * The single normalization of entry text shared by edit and, in Phase 3, create (D-16, ADR-055, ADR-057, ADR-085).
 * Hand-written and linear: no regular expressions over user text (T-02-11).
 */
object TextNormalizer {
    fun normalize(rawText: String, fieldTags: List<String>): NormalizedText {
        val fields = ArrayList<String>(fieldTags.size)
        for (tag in fieldTags) {
            if (!isValidTagName(tag)) return NormalizedText.Rejected(RejectReason.INVALID_TAG)
            fields.add(tag.uppercase(Locale.ROOT))
        }

        var text = rawText.replace("\r\n", " ").replace('\r', ' ').replace('\n', ' ').trim()

        val textTags = ArrayList<String>()
        while (true) {
            val end = tagPrefixEnd(text) ?: break
            textTags.add(text.substring(1, end).uppercase(Locale.ROOT))
            text = text.substring(minOf(end + 2, text.length)).trimStart()
        }

        if (text.isEmpty()) return NormalizedText.Rejected(RejectReason.EMPTY_TEXT)

        val tags = LinkedHashSet<String>()
        tags.addAll(fields)
        tags.addAll(textTags)
        return NormalizedText.Ok(tags.toList(), text)
    }

    private fun isValidTagName(name: String): Boolean = name.isNotEmpty() && name.all(::isNameChar)

    private fun isNameChar(c: Char): Boolean = c in 'A'..'Z' || c in 'a'..'z' || c in '0'..'9' || c == '_'

    /**
     * Index of the `:` of a leading `$NAME: ` prefix (one space mandatory), or null. A `$NAME:` that ends the
     * trimmed text also counts: its trailing space was trimmed, and text that is only tag prefixes is empty.
     */
    private fun tagPrefixEnd(s: String): Int? {
        if (s.isEmpty() || s[0] != '$') return null
        var i = 1
        while (i < s.length && isNameChar(s[i])) i++
        if (i == 1) return null
        if (i >= s.length || s[i] != ':') return null
        if (i + 1 == s.length || s[i + 1] == ' ') return i
        return null
    }
}
