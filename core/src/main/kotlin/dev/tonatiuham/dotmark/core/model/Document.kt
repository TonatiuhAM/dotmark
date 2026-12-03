package dev.tonatiuham.dotmark.core.model

/**
 * One physical line of the file: its text and its exact separator.
 *
 * `eol` is one of `""` (last line without final newline), `"\n"` or `"\r\n"`.
 * A lone `'\r'` is part of [text]; a `'\r'` right before the `'\n'` belongs to the CRLF separator.
 */
data class RawLine(val text: String, val eol: String) {
    init {
        require(eol == "" || eol == "\n" || eol == "\r\n") { "invalid eol" }
        require('\n' !in text) { "text must not contain LF" }
        // Such a line would re-read as a CRLF line, so it cannot exist in a read file.
        require(!(eol == "\n" && text.endsWith('\r'))) { "text ending in CR with LF eol would re-read as CRLF" }
    }
}

/** The file as an immutable list of raw lines plus the BOM flag. Never regenerated from a parsed model (03 3.1). */
class Document(val bom: Boolean, lines: List<RawLine>) {
    val lines: List<RawLine> = lines.toList()

    /** Every line except the last has a separator and no text holds an unpaired surrogate (so it can be encoded). */
    fun isWellFormed(): Boolean {
        for (i in 0 until lines.size - 1) {
            if (lines[i].eol.isEmpty()) return false
        }
        return lines.all { hasNoUnpairedSurrogate(it.text) }
    }

    fun copy(bom: Boolean = this.bom, lines: List<RawLine> = this.lines): Document = Document(bom, lines)

    override fun equals(other: Any?): Boolean =
        other is Document && other.bom == bom && other.lines == lines

    override fun hashCode(): Int = 31 * bom.hashCode() + lines.hashCode()

    override fun toString(): String = "Document(bom=$bom, lines=${lines.size})"

    private fun hasNoUnpairedSurrogate(s: String): Boolean {
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (Character.isHighSurrogate(c)) {
                if (i + 1 >= s.length || !Character.isLowSurrogate(s[i + 1])) return false
                i += 2
            } else {
                if (Character.isLowSurrogate(c)) return false
                i++
            }
        }
        return true
    }
}

sealed interface ParseResult {
    /** Valid UTF-8: an editable document. */
    data class Ok(val document: Document) : ParseResult

    /** Not valid UTF-8 (03 3.10): never edited, never written. There is deliberately no [Document]. */
    class ReadOnly(bytes: ByteArray) : ParseResult {
        private val stored: ByteArray = bytes.copyOf()

        /** A copy of the original bytes. */
        val bytes: ByteArray get() = stored.copyOf()
    }
}
