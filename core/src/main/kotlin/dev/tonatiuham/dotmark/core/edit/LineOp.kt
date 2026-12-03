package dev.tonatiuham.dotmark.core.edit

import dev.tonatiuham.dotmark.core.model.RawLine

/**
 * One line operation (02 4). Each op carries the exact content it expects to find and the content it
 * writes, so its inverse is derivable without the document and a stale edit is detected before any change.
 *
 * `index` refers to the document as it is at the moment the op is applied (earlier ops of the same
 * [Edit] have already been applied).
 */
sealed interface LineOp {
    val index: Int

    fun inverse(): LineOp

    /**
     * Replaces the state code point of one line. `offset` is the UTF-16 index of the state code point
     * in `expected.text`; `from` and `to` are each exactly one Unicode code point (`from` may take two
     * UTF-16 units, e.g. a party popper). The line keeps its eol.
     */
    data class ReplaceStateChar(
        override val index: Int,
        val expected: RawLine,
        val offset: Int,
        val from: String,
        val to: String,
    ) : LineOp {
        init {
            require(from.isNotEmpty() && from.codePointCount(0, from.length) == 1) { "from must be one code point" }
            require(to.isNotEmpty() && to.codePointCount(0, to.length) == 1) { "to must be one code point" }
            require(offset >= 0 && expected.text.startsWith(from, offset)) { "from is not at offset in expected" }
        }

        /** The line this op writes. */
        fun written(): RawLine = RawLine(
            expected.text.substring(0, offset) + to + expected.text.substring(offset + from.length),
            expected.eol,
        )

        override fun inverse(): LineOp = ReplaceStateChar(index, written(), offset, to, from)
    }

    /** Replaces one whole line (text and eol). */
    data class ReplaceLine(
        override val index: Int,
        val expected: RawLine,
        val replacement: RawLine,
    ) : LineOp {
        override fun inverse(): LineOp = ReplaceLine(index, replacement, expected)
    }

    /** Inserts a non-empty run of lines so that the first one ends up at `index`. */
    data class InsertLines(override val index: Int, val lines: List<RawLine>) : LineOp {
        init {
            require(lines.isNotEmpty()) { "InsertLines needs at least one line" }
        }

        override fun inverse(): LineOp = DeleteLines(index, lines)
    }

    /** Deletes one contiguous non-empty run starting at `index`; `expected` is the exact content of that run. */
    data class DeleteLines(override val index: Int, val expected: List<RawLine>) : LineOp {
        init {
            require(expected.isNotEmpty()) { "DeleteLines needs at least one line" }
        }

        override fun inverse(): LineOp = InsertLines(index, expected)
    }
}
