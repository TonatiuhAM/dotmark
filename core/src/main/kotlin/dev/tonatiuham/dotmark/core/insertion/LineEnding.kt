package dev.tonatiuham.dotmark.core.insertion

import dev.tonatiuham.dotmark.core.model.Document

/** Separator for new lines (spec 03 section 3.10, ADR-043, OQ4). */
object LineEnding {
    const val LF = "\n"
    private const val CRLF = "\r\n"

    /**
     * The most frequent non-empty separator of [document]. A tie, or a document with no separator at all, gives
     * [LF] (OQ4).
     */
    fun dominant(document: Document): String {
        var lf = 0
        var crlf = 0
        for (line in document.lines) {
            when (line.eol) {
                LF -> lf++
                CRLF -> crlf++
            }
        }
        return if (crlf > lf) CRLF else LF
    }
}
