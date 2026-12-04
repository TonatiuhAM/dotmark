package dev.tonatiuham.dotmark.core.parse

import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.TaskState

/**
 * Context-free entry grammar of 03 3.2, 3.4 and 3.5: Task, Note, MalformedEntry or null (not an entry).
 * Also the re-parse oracle of the writers (D-14). Hand-written and linear (T-02-11).
 */
object EntryScanner {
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

    /** Valid indentation: empty, only tabs (level = count) or only spaces in multiples of 4 (level = count / 4). */
    private fun levelOf(indent: String): Int? {
        if (indent.isEmpty()) return 0
        if (indent.all { it == '\t' }) return indent.length
        if (indent.all { it == ' ' } && indent.length % 4 == 0) return indent.length / 4
        return null
    }

    private fun scanBody(rest: String, indent: String, level: Int): LineKind.Entry? {
        if (rest.startsWith("- [")) {
            val task = scanTask(rest, indent, level)
            if (task != null) return task
        }
        if (rest.startsWith("- ")) {
            val raw = rest.substring(2)
            val (tags, text) = TagScanner.scan(raw)
            return LineKind.Note(indent, level, raw, tags, text)
        }
        return null
    }

    private fun scanTask(rest: String, indent: String, level: Int): LineKind.Task? {
        val start = 3
        if (start >= rest.length) return null
        val width = Character.charCount(rest.codePointAt(start))
        val close = start + width
        if (close >= rest.length || rest[close] != ']') return null
        val stateChar = rest.substring(start, close)
        var after = close + 1
        if (after < rest.length && rest[after] == ' ') after++
        val raw = rest.substring(after)
        val (tags, text) = TagScanner.scan(raw)
        return LineKind.Task(
            indent = indent,
            level = level,
            stateChar = stateChar,
            stateOffset = indent.length + 3,
            state = TaskState.fromStateChar(stateChar),
            rawText = raw,
            tags = tags,
            text = text,
        )
    }
}
