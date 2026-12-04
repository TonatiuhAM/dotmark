package dev.tonatiuham.dotmark.core.edit

import dev.tonatiuham.dotmark.core.model.RawLine

/**
 * One line-level operation (spec 02 section 4). Every op carries the exact content it expects to find
 * (full [RawLine], text and eol) and the content it writes, so its [inverse] is derivable without the document
 * and an applier can verify the target before touching it.
 *
 * `index` always refers to the document as it is at that point of an [Edit] (ops apply in list order).
 */
sealed interface LineOp {
    val index: Int

    fun inverse(): LineOp

    /**
     * Replaces the single state code point of line [index]. [offset] is the UTF-16 index of that code point in
     * `expected.text`; [from] and [to] are each exactly one Unicode code point (so [from] may be two UTF-16
     * units, e.g. a supplementary-plane emoji). The eol is kept.
     */
    data class ReplaceStateChar(
        override val index: Int,
        val expected: RawLine,
        val offset: Int,
        val from: String,
        val to: String,
    ) : LineOp {
        init {
            require(offset >= 0) { "offset must not be negative" }
            require(from.codePointCount(0, from.length) == 1) { "from must be exactly one code point" }
            require(to.codePointCount(0, to.length) == 1) { "to must be exactly one code point" }
        }

        /**
         * The line this op writes: `expected.text` with `[offset, offset + from.length)` replaced by [to].
         * Throws [IllegalArgumentException] if that would violate a [RawLine] invariant, and
         * [IndexOutOfBoundsException] if the range does not fit; [EditApplier] checks the range first.
         */
        fun written(): RawLine = RawLine(
            expected.text.substring(0, offset) + to + expected.text.substring(offset + from.length),
            expected.eol,
        )

        override fun inverse(): LineOp = ReplaceStateChar(index, written(), offset, to, from)
    }

    /** Replaces line [index] ([expected]) with [replacement], possibly changing its eol. */
    data class ReplaceLine(
        override val index: Int,
        val expected: RawLine,
        val replacement: RawLine,
    ) : LineOp {
        override fun inverse(): LineOp = ReplaceLine(index, replacement, expected)
    }

    /** Inserts [lines] so the first one lands at [index] (0..size of the document at that point). */
    data class InsertLines(
        override val index: Int,
        val lines: List<RawLine>,
    ) : LineOp {
        init {
            require(lines.isNotEmpty()) { "lines must not be empty" }
        }

        override fun inverse(): LineOp = DeleteLines(index, lines)
    }

    /** Deletes one contiguous run of lines starting at [index]; [expected] is the exact content of the run. */
    data class DeleteLines(
        override val index: Int,
        val expected: List<RawLine>,
    ) : LineOp {
        init {
            require(expected.isNotEmpty()) { "expected must not be empty" }
        }

        override fun inverse(): LineOp = InsertLines(index, expected)
    }
}
