package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.edit.EditError
import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.edit.LineOp
import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.RawLine
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.testsupport.LineDiff
import dev.tonatiuham.dotmark.core.testsupport.bytes
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import dev.tonatiuham.dotmark.core.writer.StateEdits
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tap on the circle, cancel and un-cancel as edits (spec 06 sections 3.1 and 3.3, ADR-081, ADR-087, EDIT-01). */
class StateEditTest {

    private fun model(name: String): JournalModel = JournalParser.parse(fixtureDoc(name))

    private fun ready(outcome: EditOutcome): Edit {
        assertTrue("expected Ready but was $outcome", outcome is EditOutcome.Ready)
        return (outcome as EditOutcome.Ready).edit
    }

    private fun assertRejected(reason: RejectReason, outcome: EditOutcome) {
        assertEquals(EditOutcome.Rejected(reason), outcome)
    }

    /** Replaces only the state character of line [index] of [before], via the independent LineDiff DSL. */
    private fun withState(before: Document, index: Int, from: String, to: String): List<RawLine> {
        val text = before.lines[index].text
        val at = text.indexOf("[$from]") + 1
        val replaced = text.substring(0, at) + to + text.substring(at + from.length)
        return LineDiff.expect(before).replace(index, replaced).lines()
    }

    // ---- Task 1 (tracer) ------------------------------------------------------------------------------------

    @Test
    fun specExampleTapCircleTask1() {
        val m = model("spec-example.md")
        val before = m.document
        val edit = ready(StateEdits.tapCircle(m, 5))
        assertEquals(2, edit.ops.size)

        val after = LineDiff.assertInverseRestores(before, edit)
        val expected = LineDiff.expect(before)
            .replace(5, "- [x] \$PSICO: Tarea 1 de psico")
            .replace(6, "\t- [x] Subtarea de psico")
            .lines()
        LineDiff.assertLines(expected, after, redact = false)
        // Line 7 was already done and stays byte-identical.
        assertEquals(before.lines[7], after.lines[7])
    }
}
