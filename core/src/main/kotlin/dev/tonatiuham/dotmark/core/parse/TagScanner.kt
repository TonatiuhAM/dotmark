package dev.tonatiuham.dotmark.core.parse

import java.util.Locale

/** Own tags of an entry: leading `$NAME: ` prefixes (spec 03 section 3.7). Linear, hand-written. */
object TagScanner {
    /**
     * Reads `$` + 1 or more ASCII letters, digits or `_` + `:` + exactly one space, repeatedly, from the start of
     * [rawText]. Returns the names uppercased (`Locale.ROOT`) and the remainder, unmodified.
     */
    fun scan(rawText: String): Pair<List<String>, String> {
        val tags = ArrayList<String>()
        var pos = 0
        while (pos < rawText.length && rawText[pos] == '$') {
            var j = pos + 1
            while (j < rawText.length && isNameChar(rawText[j])) j++
            if (j == pos + 1) break
            if (j + 1 >= rawText.length || rawText[j] != ':' || rawText[j + 1] != ' ') break
            tags.add(rawText.substring(pos + 1, j).uppercase(Locale.ROOT))
            pos = j + 2
        }
        return tags to rawText.substring(pos)
    }

    private fun isNameChar(c: Char): Boolean =
        c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9' || c == '_'
}
