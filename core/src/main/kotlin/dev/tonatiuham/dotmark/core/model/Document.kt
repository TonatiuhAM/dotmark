package dev.tonatiuham.dotmark.core.model

/**
 * One physical line of the file: its text without the separator, and the exact separator that followed it.
 *
 * `eol` is `""` (last line without final newline), `"\n"` or `"\r\n"`. A lone `'\r'` is part of [text]
 * (spec 03 section 3.10 only knows LF, CRLF or mixed).
 */
data class RawLine(val text: String, val eol: String) {
    init {
        require(eol == "" || eol == "\n" || eol == "\r\n") { "invalid eol" }
        require('\n' !in text) { "text must not contain LF" }
        // Such a line would re-read as CRLF, breaking the read/write identity.
        require(!(eol == "\n" && text.endsWith('\r'))) { "LF line text must not end in CR" }
    }
}

/**
 * The whole file as an immutable list of [RawLine] plus the BOM flag. Writing it back is the concatenation
 * of BOM and every `text + eol`, so the file is never regenerated from a parsed model (spec 03 section 3.1).
 */
class Document(val bom: Boolean, lines: List<RawLine>) {
    val lines: List<RawLine> = lines.toList()

    /** Every line except the last has a separator and every text is well-formed UTF-16. */
    fun isWellFormed(): Boolean {
        for (i in 0 until lines.size - 1) {
            if (lines[i].eol.isEmpty()) return false
        }
        return lines.all { isWellFormedUtf16(it.text) }
    }

    fun copy(bom: Boolean = this.bom, lines: List<RawLine> = this.lines): Document = Document(bom, lines)

    override fun equals(other: Any?): Boolean =
        other is Document && other.bom == bom && other.lines == lines

    override fun hashCode(): Int = 31 * bom.hashCode() + lines.hashCode()

    override fun toString(): String = "Document(bom=$bom, lines=${lines.size})"

    private fun isWellFormedUtf16(s: String): Boolean {
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (Character.isHighSurrogate(c)) {
                if (i + 1 >= s.length || !Character.isLowSurrogate(s[i + 1])) return false
                i += 2
            } else if (Character.isLowSurrogate(c)) {
                return false
            } else {
                i++
            }
        }
        return true
    }
}

sealed interface ParseResult {
    data class Ok(val document: Document) : ParseResult

    /** Input that is not valid UTF-8: never edited, never written (spec 03 section 3.10). Holds no [Document]. */
    class ReadOnly(bytes: ByteArray) : ParseResult {
        private val stored: ByteArray = bytes.copyOf()

        /** A fresh copy on every access, so callers cannot mutate the stored bytes. */
        val bytes: ByteArray get() = stored.copyOf()
    }
}
