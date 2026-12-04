package dev.tonatiuham.dotmark.core.parse

import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.TaskState

/**
 * Context-free entry grammar (spec 03 sections 3.4 and 3.5): which line texts are tasks, notes or entries with
 * invalid indentation. Also the re-parse oracle for the writers' D-14 check. Hand-written and linear.
 */
object EntryScanner {
    /** Task, Note or MalformedEntry for an entry-looking [lineText]; null when it is not an entry. */
    fun scan(lineText: String): LineKind? {
        var i = 0
        while (i < lineText.length && (lineText[i] == ' ' || lineText[i] == '\t')) i++
        val indent = lineText.substring(0, i)
        val rest = lineText.substring(i)
        val level = levelOf(indent)
        if (level != null) return scanBody(rest, indent, level)
        val inner = scanBody(rest, "", 0) ?: return null
        return LineKind.MalformedEntry(indent, inner)
    }

    /** Tabs only: count. Spaces only in multiples of 4: count / 4. Empty: 0. Anything else (including mixes): null. */
    private fun levelOf(indent: String): Int? {
        if (indent.isEmpty()) return 0
        if (indent.all { it == '\t' }) return indent.length
        if (indent.all { it == ' ' } && indent.length % 4 == 0) return indent.length / 4
        return null
    }

    private fun scanBody(rest: String, indent: String, level: Int): LineKind.Entry? {
        if (rest.startsWith("- [") && rest.length > 3) {
            val n = Character.charCount(rest.codePointAt(3))
            val close = 3 + n
            if (close < rest.length && rest[close] == ']') {
                val stateChar = rest.substring(3, close)
                var after = close + 1
                if (after < rest.length && rest[after] == ' ') after++
                val rawText = rest.substring(after)
                val (tags, text) = TagScanner.scan(rawText)
                return LineKind.Task(
                    indent = indent,
                    level = level,
                    stateChar = stateChar,
                    stateOffset = indent.length + 3,
                    state = TaskState.fromStateChar(stateChar),
                    rawText = rawText,
                    tags = tags,
                    text = text,
                )
            }
        }
        if (rest.startsWith("- ")) {
            val rawText = rest.substring(2)
            val (tags, text) = TagScanner.scan(rawText)
            return LineKind.Note(indent, level, rawText, tags, text)
        }
        return null
    }
}
