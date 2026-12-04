package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.edit.EditError
import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.edit.LineOp
import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.RawLine
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.testsupport.LineDiff
import dev.tonatiuham.dotmark.core.testsupport.bytes
import dev.tonatiuham.dotmark.core.testsupport.doc
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import dev.tonatiuham.dotmark.core.writer.StateEdits
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StateEditTest {

    private fun ready(outcome: EditOutcome): EditOutcome.Ready {
        assertTrue("expected Ready but was $outcome", outcome is EditOutcome.Ready)
        return outcome as EditOutcome.Ready
    }

    @Test
    fun specExampleTapCircleTask1() {
        val before = fixtureDoc("spec-example.md")
        val model = JournalParser.parse(before)

        val edit = ready(StateEdits.tapCircle(model, 5)).edit
        assertEquals(2, edit.ops.size)

        val applied = EditApplier.apply(before, edit) as ApplyResult.Applied
        val expected = LineDiff.expect(before)
            .replace(5, "- [x] \$PSICO: Tarea 1 de psico")
            .replace(6, "\t- [x] Subtarea de psico")
            .lines()
        LineDiff.assertLines(expected, applied.document, redact = false)
        // line 7 was already [x] and stays untouched
        assertEquals(before.lines[7], applied.document.lines[7])

        LineDiff.assertInverseRestores(before, edit)
    }

    private fun rejected(outcome: EditOutcome, reason: RejectReason) {
        assertEquals(EditOutcome.Rejected(reason), outcome)
    }

    /** Applies the single-op edit and requires only line `index` to change, to `expectedText`; inverse restores. */
    private fun assertSingleChar(before: Document, model: JournalModel, outcome: EditOutcome, index: Int, expectedText: String) {
        val edit = ready(outcome).edit
        assertEquals(1, edit.ops.size)
        val applied = EditApplier.apply(before, edit) as ApplyResult.Applied
        LineDiff.assertLines(LineDiff.expect(before).replace(index, expectedText).lines(), applied.document, redact = false)
        LineDiff.assertInverseRestores(before, edit)
        assertEquals(model.size, applied.document.lines.size)
    }

    @Test
    fun tapCircleOverEveryStateOfStatesFixture() {
        val before = fixtureDoc("states.md")
        val model = JournalParser.parse(before)
        val expectedChar = mapOf(3 to "x", 4 to " ", 5 to "x", 6 to "x", 7 to "x", 8 to "x", 9 to "x", 10 to "x")
        val originals = mapOf(
            3 to "- [ ] pendiente", 4 to "- [x] hecha", 5 to "- [>] migrada", 6 to "- [-] cancelada",
            7 to "- [/] cancelada slash", 8 to "- [X] mayuscula", 9 to "- [?] rara", 10 to "- [\uD83C\uDF89] emoji",
        )
        for ((i, ch) in expectedChar) {
            val old = before.lines[i].text
            assertEquals(originals[i], old)
            val offset = old.indexOf('[') + 1
            val oldChar = old.substring(offset, old.indexOf(']'))
            val expected = old.substring(0, offset) + ch + old.substring(offset + oldChar.length)
            assertSingleChar(before, model, StateEdits.tapCircle(model, i), i, expected)
        }
    }

    @Test
    fun cancelAndUncancelOverStatesFixture() {
        val before = fixtureDoc("states.md")
        val model = JournalParser.parse(before)
        assertSingleChar(before, model, StateEdits.cancel(model, 3), 3, "- [-] pendiente")
        assertSingleChar(before, model, StateEdits.cancel(model, 8), 8, "- [-] mayuscula")
        assertSingleChar(before, model, StateEdits.cancel(model, 9), 9, "- [-] rara")
        for (i in listOf(4, 5, 6, 7)) rejected(StateEdits.cancel(model, i), RejectReason.TRANSITION_NOT_SUPPORTED)

        assertSingleChar(before, model, StateEdits.uncancel(model, 6), 6, "- [ ] cancelada")
        assertSingleChar(before, model, StateEdits.uncancel(model, 7), 7, "- [ ] cancelada slash")
        for (i in listOf(3, 4, 5, 8)) rejected(StateEdits.uncancel(model, i), RejectReason.TRANSITION_NOT_SUPPORTED)
    }

    @Test
    fun existingSlashCancelledIsNeverRewrittenByOtherActions() {
        val before = fixtureDoc("states.md")
        val model = JournalParser.parse(before)
        // cancel never writes `/`, and a `[/]` only changes when the user changes its state
        val edit = ready(StateEdits.cancel(model, 3)).edit
        val applied = EditApplier.apply(before, edit) as ApplyResult.Applied
        assertEquals(before.lines[7], applied.document.lines[7])
        assertEquals("- [-] pendiente", applied.document.lines[3].text)
    }

    @Test
    fun nonTaskTargetsAndOutOfRangeIndices() {
        val states = JournalParser.parse(fixtureDoc("states.md"))
        for (i in listOf(11, 12, 2, 1, 0)) {
            rejected(StateEdits.tapCircle(states, i), RejectReason.NOT_A_TASK)
            rejected(StateEdits.cancel(states, i), RejectReason.NOT_A_TASK)
            rejected(StateEdits.uncancel(states, i), RejectReason.NOT_A_TASK)
        }
        val spec = JournalParser.parse(fixtureDoc("spec-example.md"))
        rejected(StateEdits.tapCircle(spec, 13), RejectReason.NOT_A_TASK) // MalformedEntry
        rejected(StateEdits.tapCircle(states, -1), RejectReason.INDEX_OUT_OF_RANGE)
        rejected(StateEdits.tapCircle(states, states.size), RejectReason.INDEX_OUT_OF_RANGE)
        rejected(StateEdits.cancel(states, -1), RejectReason.INDEX_OUT_OF_RANGE)
        rejected(StateEdits.uncancel(states, states.size), RejectReason.INDEX_OUT_OF_RANGE)
    }

    @Test
    fun emptyTextTaskCompletes() {
        val before = fixtureDoc("empty-task.md")
        val model = JournalParser.parse(before)
        assertSingleChar(before, model, StateEdits.tapCircle(model, 3), 3, "- [x]")
    }

    @Test
    fun emojiStateIsReplacedAsOneCodePoint() {
        val before = doc("# 2026\n## 30.Nov.Lun\n- [\uD83C\uDF89] emoji\n")
        val model = JournalParser.parse(before)
        val edit = ready(StateEdits.tapCircle(model, 2)).edit
        val op = edit.ops.single() as LineOp.ReplaceStateChar
        assertEquals("\uD83C\uDF89", op.from)
        val applied = EditApplier.apply(before, edit) as ApplyResult.Applied
        assertEquals("- [x] emoji", applied.document.lines[2].text)
        val back = EditApplier.apply(applied.document, applied.inverse) as ApplyResult.Applied
        assertArrayEquals(before.bytes(), back.document.bytes())
    }

    @Test
    fun applyingTheSameEditTwiceIsRejectedWithoutDoubleToggle() {
        val before = fixtureDoc("states.md")
        val model = JournalParser.parse(before)
        val edit = ready(StateEdits.tapCircle(model, 3)).edit
        val once = EditApplier.apply(before, edit) as ApplyResult.Applied
        val snapshot = once.document.bytes()
        val twice = EditApplier.apply(once.document, edit)
        assertTrue(twice is ApplyResult.Rejected)
        assertTrue((twice as ApplyResult.Rejected).error is EditError.Mismatch)
        assertArrayEquals(snapshot, once.document.bytes())
    }

    @Test
    fun staleDocumentIsRejectedAndNeverMutated() {
        val before = fixtureDoc("states.md")
        val model = JournalParser.parse(before)
        val edit = ready(StateEdits.tapCircle(model, 3)).edit
        val changed = Document(before.bom, before.lines.toMutableList().also {
            it[3] = RawLine("- [ ] pendiente cambiada", it[3].eol)
        })
        val snapshot = changed.bytes()
        val result = EditApplier.apply(changed, edit)
        assertTrue(result is ApplyResult.Rejected)
        assertEquals(EditError.Mismatch(0, 3), (result as ApplyResult.Rejected).error)
        assertArrayEquals(snapshot, changed.bytes())
    }

    @Test
    fun crlfAndNoFinalNewlineKeepTheirEol() {
        val before = doc("# 2026\r\n## 30.Nov.Lun\r\n- [ ] a\r\n- [ ] b")
        val model = JournalParser.parse(before)
        val edit = ready(StateEdits.tapCircle(model, 3)).edit
        val applied = EditApplier.apply(before, edit) as ApplyResult.Applied
        assertEquals(RawLine("- [x] b", ""), applied.document.lines[3])
        LineDiff.assertInverseRestores(before, edit)
    }
}
