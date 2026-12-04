package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.action.ActionKind
import dev.tonatiuham.dotmark.core.action.AttemptedAction
import dev.tonatiuham.dotmark.core.action.ConflictResolver
import dev.tonatiuham.dotmark.core.action.DiscardInfo
import dev.tonatiuham.dotmark.core.action.DiscardReason
import dev.tonatiuham.dotmark.core.action.EditAction
import dev.tonatiuham.dotmark.core.action.Resolution
import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.edit.LineOp
import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.insertion.Insertions
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.RawLine
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.testsupport.LineDiff
import dev.tonatiuham.dotmark.core.testsupport.bytes
import dev.tonatiuham.dotmark.core.testsupport.heading
import dev.tonatiuham.dotmark.core.testsupport.lf
import dev.tonatiuham.dotmark.core.testsupport.modelOf
import dev.tonatiuham.dotmark.core.writer.EntryEdits
import dev.tonatiuham.dotmark.core.writer.StateEdits
import java.time.LocalDate
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Undo is an action over the recorded inverse and follows the same rules (D-05..D-08, spec 06 section 3.5). */
class UndoActionTest {
    private val day = heading(2026, 3, 10)
    private val date = LocalDate.of(2026, 3, 10)

    /** The write of [outcome] on [before]: the model after it and the undo action over its recorded inverse. */
    private class Written(val after: JournalModel, val undo: EditAction)

    private fun write(before: JournalModel, outcome: EditOutcome, target: String?): Written {
        assertTrue("expected Ready but was $outcome", outcome is EditOutcome.Ready)
        val result = EditApplier.apply(before.document, (outcome as EditOutcome.Ready).edit)
        assertTrue("edit was not applied: $result", result is ApplyResult.Applied)
        result as ApplyResult.Applied
        val after = JournalParser.parse(result.document)
        return Written(after, EditAction(AttemptedAction(ActionKind.UNDO, target), after, result.inverse))
    }

    private fun readyEdit(resolution: Resolution): Edit {
        assertTrue("expected Ready but was $resolution", resolution is Resolution.Ready)
        return (resolution as Resolution.Ready).edit
    }

    private fun discarded(resolution: Resolution): DiscardInfo {
        assertTrue("expected Discarded but was $resolution", resolution is Resolution.Discarded)
        return (resolution as Resolution.Discarded).info
    }

    private fun applied(document: Document, edit: Edit): Document {
        val result = EditApplier.apply(document, edit)
        assertTrue("edit was not applied: $result", result is ApplyResult.Applied)
        return (result as ApplyResult.Applied).document
    }

    /** [document] with [line] inserted at [index] (LF separator). */
    private fun withLine(document: Document, index: Int, line: String): JournalModel {
        val lines = document.lines.toMutableList()
        lines.add(index, RawLine(line, "\n"))
        return JournalParser.parse(Document(document.bom, lines))
    }

    @Test
    fun undoOnUnchangedFile() {
        val before = modelOf(lf("# 2026", "", day, "- [ ] a", "- [ ] b"))
        val w = write(before, StateEdits.tapCircle(before, 4), "- [x] b")
        val resolution = ConflictResolver.resolve(w.undo, w.after)
        assertEquals(Resolution.Ready(w.undo.edit), resolution)
        val restored = applied(w.after.document, readyEdit(resolution))
        assertArrayEquals(before.document.bytes(), restored.bytes())
    }

    @Test
    fun undoAfterShift() {
        val before = modelOf(lf("# 2026", "", day, "- [ ] a", "- [ ] b"))
        val w = write(before, StateEdits.tapCircle(before, 4), "- [x] b")
        val fresh = withLine(w.after.document, 3, "- [ ] externa")
        val restored = applied(fresh.document, readyEdit(ConflictResolver.resolve(w.undo, fresh)))
        LineDiff.assertLines(LineDiff.expect(fresh.document).replace(5, "- [ ] b").lines(), restored, redact = false)
    }

    @Test
    fun undoTargetChangedDiscarded() {
        val before = modelOf(lf("# 2026", "", day, "- [ ] a", "- [ ] b"))
        val w = write(before, StateEdits.tapCircle(before, 4), "- [x] b")
        val fresh = modelOf(lf("# 2026", "", day, "- [ ] a", "- [x] b editada"))
        val info = discarded(ConflictResolver.resolve(w.undo, fresh))
        assertEquals(DiscardReason.TARGET_CHANGED, info.reason)
        assertEquals(listOf("- [x] b"), info.lineBefore)
        assertEquals(listOf("- [x] b editada"), info.lineNow)
        assertEquals(ActionKind.UNDO, info.attempted.kind)
    }

    @Test
    fun undoCreateEntryAfterUnrelatedEdit() {
        for (text in listOf(lf("# 2026", "", day, "- [ ] a"), "# 2026\n\n$day\n- [ ] a")) {
            val before = modelOf(text)
            val w = write(before, Insertions.createEntry(before, date, NewEntryKind.TASK, "x", emptyList()), "- [ ] x")
            val fresh = withLine(w.after.document, 0, "texto externo")
            val restored = applied(fresh.document, readyEdit(ConflictResolver.resolve(w.undo, fresh)))
            val expected = listOf(RawLine("texto externo", "\n")) + before.document.lines
            LineDiff.assertLines(expected, restored, redact = false)
        }
    }

    @Test
    fun undoCreateEntryLineEditedDiscarded() {
        val before = modelOf(lf("# 2026", "", day, "- [ ] a"))
        val w = write(before, Insertions.createEntry(before, date, NewEntryKind.TASK, "x", emptyList()), "- [ ] x")
        val fresh = modelOf(lf("# 2026", "", day, "- [ ] a", "- [ ] x editada"))
        val info = discarded(ConflictResolver.resolve(w.undo, fresh))
        assertEquals(DiscardReason.TARGET_CHANGED, info.reason)
        assertEquals(listOf("- [ ] x"), info.lineBefore)
        assertEquals(listOf("- [ ] x editada"), info.lineNow)
    }

    @Test
    fun undoDeleteAfterShift() {
        val before = modelOf(lf("# 2026", "", day, "- [ ] a", "- [ ] padre", "\t- [ ] hijo"))
        val w = write(before, EntryEdits.deleteEntry(before, 4), "- [ ] padre")
        val fresh = withLine(w.after.document, 3, "- [ ] externa")
        val restored = applied(fresh.document, readyEdit(ConflictResolver.resolve(w.undo, fresh)))
        val expected = listOf("# 2026", "", day, "- [ ] externa", "- [ ] a", "- [ ] padre", "\t- [ ] hijo")
        assertEquals(expected, restored.lines.map { it.text })
    }

    @Test
    fun undoDragNewChildDiscarded() {
        val before = modelOf(lf("# 2026", "", day, "- [ ] padre", "\t- [ ] hijo"))
        val w = write(before, StateEdits.tapCircle(before, 3), "- [x] padre")
        val fresh = modelOf(lf("# 2026", "", day, "- [x] padre", "\t- [x] hijo", "\t- [ ] nuevo"))
        val info = discarded(ConflictResolver.resolve(w.undo, fresh))
        assertEquals(DiscardReason.BLOCK_CHANGED, info.reason)
        assertEquals(listOf("- [x] padre", "\t- [x] hijo", "\t- [ ] nuevo"), info.lineNow)
    }

    @Test
    fun undoDuplicateCountChangedDiscarded() {
        val before = modelOf(lf("# 2026", "", day, "- [ ] llamar", "- [ ] llamar"))
        val w = write(before, StateEdits.tapCircle(before, 4), "- [x] llamar")
        val fresh = modelOf(lf("# 2026", "", day, "- [ ] llamar", "- [x] llamar", "- [x] llamar"))
        val info = discarded(ConflictResolver.resolve(w.undo, fresh))
        assertEquals(DiscardReason.DUPLICATES_CHANGED, info.reason)
    }

    @Test
    fun twoInsertsAtTheSameAnchorKeepTheirOrder() {
        val before = modelOf(lf("# 2026", "", day, "- [ ] a"))
        val a = RawLine("- [ ] A", "\n")
        val b = RawLine("- [ ] B", "\n")
        val edit = Edit(listOf(LineOp.InsertLines(4, listOf(a)), LineOp.InsertLines(5, listOf(b))))
        val after = JournalParser.parse(applied(before.document, edit))
        val fresh = withLine(after.document, 0, "texto externo")
        val action = EditAction(AttemptedAction(ActionKind.UNDO, null), after, edit)
        val result = applied(fresh.document, readyEdit(ConflictResolver.resolve(action, fresh)))
        assertEquals(
            listOf("texto externo", "# 2026", "", day, "- [ ] a", "- [ ] A", "- [ ] B"),
            result.lines.map { it.text },
        )
    }

    @Test
    fun deleteThenInsertAtTheSamePositionKeepsTheReplacement() {
        val base = modelOf(lf("# 2026", "", day, "- [ ] a", "- [ ] b", "- [ ] c"))
        val replacement = RawLine("- [ ] B", "\n")
        val edit = Edit(
            listOf(
                LineOp.DeleteLines(4, listOf(RawLine("- [ ] b", "\n"))),
                LineOp.InsertLines(4, listOf(replacement)),
            ),
        )
        val fresh = withLine(base.document, 0, "texto externo")
        val action = EditAction(AttemptedAction(ActionKind.UNDO, null), base, edit)
        val result = applied(fresh.document, readyEdit(ConflictResolver.resolve(action, fresh)))
        assertEquals(
            listOf("texto externo", "# 2026", "", day, "- [ ] a", "- [ ] B", "- [ ] c"),
            result.lines.map { it.text },
        )
    }

    @Test
    fun editTouchingItsOwnInsertedLineIsRejected() {
        val base = modelOf(lf("# 2026", "", day, "- [ ] a"))
        val inserted = RawLine("- [ ] n", "\n")
        val edit = Edit(
            listOf(
                LineOp.InsertLines(4, listOf(inserted)),
                LineOp.ReplaceLine(4, inserted, RawLine("- [x] n", "\n")),
            ),
        )
        val fresh = withLine(base.document, 0, "texto externo")
        val action = EditAction(AttemptedAction(ActionKind.UNDO, null), base, edit)
        assertEquals(Resolution.Rejected(RejectReason.REPARSE_MISMATCH), ConflictResolver.resolve(action, fresh))
    }
}
