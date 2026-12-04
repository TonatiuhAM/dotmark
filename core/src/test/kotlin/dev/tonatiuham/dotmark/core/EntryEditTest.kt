package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.RawLine
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.testsupport.LineDiff
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import dev.tonatiuham.dotmark.core.writer.EntryEdits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Edit, convert note to task and delete with descendants (spec 03 section 3.11, EDIT-03, D-12 to D-16). */
class EntryEditTest {

    private fun model(name: String): JournalModel = JournalParser.parse(fixtureDoc(name))

    private fun ready(outcome: EditOutcome): Edit {
        assertTrue("expected Ready but was $outcome", outcome is EditOutcome.Ready)
        return (outcome as EditOutcome.Ready).edit
    }

    private fun assertRejected(reason: RejectReason, outcome: EditOutcome) {
        assertEquals(EditOutcome.Rejected(reason), outcome)
    }

    /** Applies a Ready edit from [outcome] and checks only line [index] changed to [text] and the inverse restores. */
    private fun assertOnlyLineBecomes(m: JournalModel, index: Int, text: String, outcome: EditOutcome) {
        val edit = ready(outcome)
        assertEquals(1, edit.ops.size)
        val after = LineDiff.assertInverseRestores(m.document, edit)
        val expected = LineDiff.expect(m.document).replace(index, text).lines()
        LineDiff.assertLines(expected, after, redact = false)
    }

    // ---- Task 1 (tracer) ------------------------------------------------------------------------------------

    @Test
    fun editTaskKeepsStateAndSeparator() {
        val m = model("spec-example.md")
        val outcome = EntryEdits.editEntry(m, 8, "Comprar pan integral", emptyList())
        assertOnlyLineBecomes(m, 8, "- [x] Comprar pan integral", outcome)
        // LF separator kept.
        val after = LineDiff.assertInverseRestores(m.document, ready(outcome))
        assertEquals("\n", after.lines[8].eol)
    }

    @Test
    fun crlfEolKept() {
        val m = model("crlf.md")
        val outcome = EntryEdits.editEntry(m, 3, "uno editado", emptyList())
        val after = LineDiff.assertInverseRestores(m.document, ready(outcome))
        assertEquals(RawLine("- [ ] uno editado", "\r\n"), after.lines[3])
        val expected = LineDiff.expect(m.document).replace(3, "- [ ] uno editado").lines()
        LineDiff.assertLines(expected, after, redact = false)
    }
}
