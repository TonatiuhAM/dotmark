package dev.tonatiuham.dotmark.core.testsupport

import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.RawLine
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.fail

/**
 * Expected-lines DSL and a redacting line diff. The expectation is built from `before` independently of any
 * production edit code; all indices refer to `before`.
 */
object LineDiff {
    class Expected internal constructor(before: Document) {
        private val slots: MutableList<RawLine?> = before.lines.toMutableList()

        /** Replaces the text of line [index] of `before`, keeping its eol. */
        fun replace(index: Int, text: String): Expected = apply {
            val old = checkNotNull(slots[index]) { "line $index was deleted" }
            slots[index] = RawLine(text, old.eol)
        }

        fun replaceLine(index: Int, line: RawLine): Expected = apply {
            check(slots[index] != null) { "line $index was deleted" }
            slots[index] = line
        }

        /** Deletes the lines at [range] (indices of `before`). */
        fun delete(range: IntRange): Expected = apply {
            for (i in range) slots[i] = null
        }

        fun lines(): List<RawLine> = slots.filterNotNull()
    }

    fun expect(before: Document): Expected = Expected(before)

    /**
     * Fails when [actual] lines differ from [expected], reporting the differing indices. The text of the
     * differing lines is included only when [redact] is false (synthetic fixtures); never for the real journal.
     */
    fun assertLines(expected: List<RawLine>, actual: Document, redact: Boolean) {
        val got = actual.lines
        val differing = (0 until maxOf(expected.size, got.size)).filter { expected.getOrNull(it) != got.getOrNull(it) }
        if (differing.isEmpty()) return
        val sb = StringBuilder("lines differ at indices $differing (expected ${expected.size} lines, got ${got.size})")
        if (!redact) {
            for (i in differing) {
                sb.append("\n  [$i] expected=${expected.getOrNull(i)} actual=${got.getOrNull(i)}")
            }
        }
        fail(sb.toString())
    }

    /**
     * Applies [edit] to [before], applies the recorded inverse to the result, and requires the restored bytes
     * to equal the original bytes. Messages carry no line text. Returns the document after the forward edit.
     */
    fun assertInverseRestores(before: Document, edit: Edit): Document {
        val forward = EditApplier.apply(before, edit)
        if (forward !is ApplyResult.Applied) fail("forward apply was not Applied: ${(forward as ApplyResult.Rejected).error}")
        forward as ApplyResult.Applied
        val back = EditApplier.apply(forward.document, forward.inverse)
        if (back !is ApplyResult.Applied) fail("inverse apply was not Applied: ${(back as ApplyResult.Rejected).error}")
        back as ApplyResult.Applied
        assertArrayEquals("restored bytes differ from the original bytes", before.bytes(), back.document.bytes())
        return forward.document
    }
}
