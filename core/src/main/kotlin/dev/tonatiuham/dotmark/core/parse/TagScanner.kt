package dev.tonatiuham.dotmark.core.parse

import java.util.Locale

/** Own tags of an entry (03 3.7, ADR-032, ADR-085). Hand-written and linear (T-02-11). */
object TagScanner {
    /**
     * Reads leading `$NAME: ` prefixes (ASCII letters, digits, `_`; one mandatory space). Returns the names
     * uppercased and the remaining text, unmodified: exactly one space is consumed per tag.
     */
    fun scan(rawText: String): Pair<List<String>, String> {
        val tags = ArrayList<String>()
        var pos = 0
        while (true) {
            val end = tagEnd(rawText, pos) ?: break
            tags.add(rawText.substring(pos + 1, end).uppercase(Locale.ROOT))
            pos = end + 2 // past ':' and the single space
        }
        return Pair(tags, rawText.substring(pos))
    }

    /** Index of the `:` closing a tag that starts at [from], or null when no valid tag prefix starts there. */
    private fun tagEnd(s: String, from: Int): Int? {
        if (from >= s.length || s[from] != '$') return null
        var i = from + 1
        while (i < s.length && isNameChar(s[i])) i++
        if (i == from + 1) return null
        if (i + 1 >= s.length || s[i] != ':' || s[i + 1] != ' ') return null
        return i
    }

    private fun isNameChar(c: Char): Boolean = c in 'A'..'Z' || c in 'a'..'z' || c in '0'..'9' || c == '_'
}
