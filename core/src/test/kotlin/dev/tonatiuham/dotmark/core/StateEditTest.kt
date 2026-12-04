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

    // ---- Task 2: full state table ---------------------------------------------------------------------------

    private fun tapExpectations() = mapOf(3 to "x", 4 to " ", 5 to "x", 6 to "x", 7 to "x", 8 to "x", 9 to "x", 10 to "x")

    @Test
    fun tapCircleOnEveryStateInStatesFixture() {
        val m = model("states.md")
        val before = m.document
        val from = mapOf(3 to " ", 4 to "x", 5 to ">", 6 to "-", 7 to "/", 8 to "X", 9 to "?", 10 to "🎉")
        for ((index, to) in tapExpectations()) {
            val edit = ready(StateEdits.tapCircle(m, index))
            assertEquals("one op at $index", 1, edit.ops.size)
            val after = LineDiff.assertInverseRestores(before, edit)
            LineDiff.assertLines(withState(before, index, from.getValue(index), to), after, redact = false)
        }
    }

    @Test
    fun cancelWritesDashOnPendingAndUnknownOnly() {
        val m = model("states.md")
        val before = m.document
        val from = mapOf(3 to " ", 8 to "X", 9 to "?")
        for ((index, f) in from) {
            val edit = ready(StateEdits.cancel(m, index))
            assertEquals(1, edit.ops.size)
            val after = LineDiff.assertInverseRestores(before, edit)
            LineDiff.assertLines(withState(before, index, f, "-"), after, redact = false)
        }
        for (index in listOf(4, 5, 6, 7)) {
            assertRejected(RejectReason.TRANSITION_NOT_SUPPORTED, StateEdits.cancel(m, index))
        }
    }

    @Test
    fun uncancelWritesSpaceOnCancelledOnly() {
        val m = model("states.md")
        val before = m.document
        for ((index, f) in mapOf(6 to "-", 7 to "/")) {
            val edit = ready(StateEdits.uncancel(m, index))
            assertEquals(1, edit.ops.size)
            val after = LineDiff.assertInverseRestores(before, edit)
            LineDiff.assertLines(withState(before, index, f, " "), after, redact = false)
        }
        for (index in listOf(3, 4, 5, 8)) {
            assertRejected(RejectReason.TRANSITION_NOT_SUPPORTED, StateEdits.uncancel(m, index))
        }
    }

    @Test
    fun existingSlashIsNeverRewrittenByOtherEditsOnItsNeighbours() {
        val m = model("states.md")
        val after = LineDiff.assertInverseRestores(m.document, ready(StateEdits.tapCircle(m, 3)))
        assertEquals(m.document.lines[7], after.lines[7])
    }

    @Test
    fun nonTaskTargetsAreNotATask() {
        val states = model("states.md")
        assertRejected(RejectReason.NOT_A_TASK, StateEdits.tapCircle(states, 11)) // note `- [] vacia`
        assertRejected(RejectReason.NOT_A_TASK, StateEdits.tapCircle(states, 12))
        assertRejected(RejectReason.NOT_A_TASK, StateEdits.tapCircle(states, 2)) // DayHeading
        assertRejected(RejectReason.NOT_A_TASK, StateEdits.tapCircle(states, 1)) // blank
        assertRejected(RejectReason.NOT_A_TASK, StateEdits.cancel(states, 2))
        assertRejected(RejectReason.NOT_A_TASK, StateEdits.uncancel(states, 2))
        val spec = model("spec-example.md")
        assertRejected(RejectReason.NOT_A_TASK, StateEdits.tapCircle(spec, 13)) // MalformedEntry
        assertRejected(RejectReason.NOT_A_TASK, StateEdits.tapCircle(spec, 10)) // OpaqueLine
    }

    @Test
    fun indexOutsideTheDocumentIsRejected() {
        val m = model("states.md")
        assertRejected(RejectReason.INDEX_OUT_OF_RANGE, StateEdits.tapCircle(m, -1))
        assertRejected(RejectReason.INDEX_OUT_OF_RANGE, StateEdits.tapCircle(m, m.size))
        assertRejected(RejectReason.INDEX_OUT_OF_RANGE, StateEdits.cancel(m, m.size))
        assertRejected(RejectReason.INDEX_OUT_OF_RANGE, StateEdits.uncancel(m, -1))
    }

    @Test
    fun emptyTextTaskCompletes() {
        val m = model("empty-task.md")
        val edit = ready(StateEdits.tapCircle(m, 3))
        assertEquals(1, edit.ops.size)
        val after = LineDiff.assertInverseRestores(m.document, edit)
        LineDiff.assertLines(LineDiff.expect(m.document).replace(3, "- [x]").lines(), after, redact = false)
    }

    @Test
    fun codePointStateIsReplacedAndTheInverseWritesItBack() {
        val m = model("states.md")
        val op = ready(StateEdits.tapCircle(m, 10)).ops.single() as LineOp.ReplaceStateChar
        assertEquals("🎉", op.from)
        assertEquals("x", op.to)
        val after = EditApplier.apply(m.document, Edit(listOf(op))) as ApplyResult.Applied
        assertEquals("- [x] emoji", after.document.lines[10].text)
        val back = EditApplier.apply(after.document, after.inverse) as ApplyResult.Applied
        assertArrayEquals(m.document.bytes(), back.document.bytes())
    }

    @Test
    fun applyingTheSameEditTwiceIsAMismatchAndLeavesTheDocumentUnchanged() {
        val m = model("states.md")
        val edit = ready(StateEdits.tapCircle(m, 3))
        val first = EditApplier.apply(m.document, edit) as ApplyResult.Applied
        val snapshot = first.document.bytes()
        val second = EditApplier.apply(first.document, edit)
        assertTrue(second is ApplyResult.Rejected && second.error is EditError.Mismatch)
        assertArrayEquals(snapshot, first.document.bytes())
    }

    @Test
    fun staleDocumentIsRejectedAndTheInputIsNeverMutated() {
        val m = model("states.md")
        val edit = ready(StateEdits.tapCircle(m, 3))
        val changed = m.document.copy(
            lines = m.document.lines.toMutableList().also { it[3] = RawLine("- [ ] pendiente editada", it[3].eol) },
        )
        val bytes = changed.bytes()
        val result = EditApplier.apply(changed, edit)
        assertTrue(result is ApplyResult.Rejected && result.error is EditError.Mismatch)
        assertArrayEquals(bytes, changed.bytes())
    }

    @Test
    fun everyOpCarriesTheExactExpectedLine() {
        val m = model("states.md")
        for (index in 3..10) {
            val op = ready(StateEdits.tapCircle(m, index)).ops.single() as LineOp.ReplaceStateChar
            assertEquals(m.document.lines[index], op.expected)
            assertEquals(index, op.index)
        }
    }
}
