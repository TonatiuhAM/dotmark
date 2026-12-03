package dev.tonatiuham.dotmark.core.testsupport

import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.RawLine
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail

/**
 * Expected-lines DSL and diff assert, written independently of the production edit code.
 * With `redact = true` (private fixtures) failures report line indices only, never text (ADR-079).
 */
object LineDiff {
    fun expect(before: Document): Expected = Expected(before)

    class Expected(before: Document) {
        private val lines: MutableList<RawLine?> = before.lines.toMutableList()

        /** Replaces the text of line `index` (index of `before`), keeping its eol. */
        fun replace(index: Int, text: String): Expected {
            val old = checkNotNull(lines[index]) { "line $index already deleted" }
            lines[index] = RawLine(text, old.eol)
            return this
        }

        fun replaceLine(index: Int, line: RawLine): Expected {
            lines[index] = line
            return this
        }

        /** Deletes the lines at these indices of `before`. */
        fun delete(range: IntRange): Expected {
            for (i in range) lines[i] = null
            return this
        }

        fun lines(): List<RawLine> = lines.filterNotNull()
    }

    fun assertLines(expected: List<RawLine>, actual: Document, redact: Boolean) {
        val got = actual.lines
        val differing = ArrayList<Int>()
        for (i in 0 until maxOf(expected.size, got.size)) {
            if (expected.getOrNull(i) != got.getOrNull(i)) differing.add(i)
        }
        if (differing.isEmpty()) return
        val sb = StringBuilder("lines differ at indices $differing (expected ${expected.size} lines, got ${got.size})")
        if (!redact) {
            for (i in differing) {
                sb.append("\n  [$i] expected=${expected.getOrNull(i)} actual=${got.getOrNull(i)}")
            }
        }
        fail(sb.toString())
    }

    /** Applies `edit`, then its recorded inverse, and requires the original bytes back. Messages carry no text. */
    fun assertInverseRestores(before: Document, edit: Edit) {
        val first = EditApplier.apply(before, edit)
        assertTrue(
            if (first is ApplyResult.Rejected) "edit rejected: ${first.error}" else "edit applied",
            first is ApplyResult.Applied,
        )
        first as ApplyResult.Applied
        val second = EditApplier.apply(first.document, first.inverse)
        assertTrue(
            if (second is ApplyResult.Rejected) "inverse rejected: ${second.error}" else "inverse applied",
            second is ApplyResult.Applied,
        )
        second as ApplyResult.Applied
        assertArrayEquals("inverse did not restore the original bytes", before.bytes(), second.document.bytes())
    }
}
