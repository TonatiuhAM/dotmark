package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.edit.LineOp
import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.testsupport.LineDiff
import dev.tonatiuham.dotmark.core.testsupport.doc
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import dev.tonatiuham.dotmark.core.writer.StateEdits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ParentDragTest {

    private fun ready(outcome: EditOutcome): Edit {
        assertTrue("expected Ready but was $outcome", outcome is EditOutcome.Ready)
        return (outcome as EditOutcome.Ready).edit
    }

    private fun apply(before: Document, edit: Edit): Document =
        (EditApplier.apply(before, edit) as ApplyResult.Applied).document

    private fun indices(edit: Edit): List<Int> = edit.ops.map { (it as LineOp.ReplaceStateChar).index }

    @Test
    fun tapCircleOnParentWritesXOnPendingAndUnknownDescendantsOnly() {
        val before = fixtureDoc("children.md")
        val model = JournalParser.parse(before)
        val edit = ready(StateEdits.tapCircle(model, 3))
        assertEquals(listOf(3, 4, 6, 9, 11), indices(edit))

        val expected = LineDiff.expect(before)
            .replace(3, "- [x] padre")
            .replace(4, "\t- [x] hija pendiente")
            .replace(6, "\t\t- [x] nieta pendiente")
            .replace(9, "\t- [x] hija desconocida tras opaca")
            .replace(11, "\t- [x] hija tras mal indentada")
            .lines()
        LineDiff.assertLines(expected, apply(before, edit), redact = false)
        LineDiff.assertInverseRestores(before, edit)
    }

    @Test
    fun cancelOnParentWritesDashOnTheSameLines() {
        val before = fixtureDoc("children.md")
        val model = JournalParser.parse(before)
        val edit = ready(StateEdits.cancel(model, 3))
        assertEquals(listOf(3, 4, 6, 9, 11), indices(edit))

        val expected = LineDiff.expect(before)
            .replace(3, "- [-] padre")
            .replace(4, "\t- [-] hija pendiente")
            .replace(6, "\t\t- [-] nieta pendiente")
            .replace(9, "\t- [-] hija desconocida tras opaca")
            .replace(11, "\t- [-] hija tras mal indentada")
            .lines()
        LineDiff.assertLines(expected, apply(before, edit), redact = false)
        LineDiff.assertInverseRestores(before, edit)
    }

    @Test
    fun revertingTheCompletedParentChangesOnlyTheParent() {
        val before = fixtureDoc("children.md")
        val completed = apply(before, ready(StateEdits.tapCircle(JournalParser.parse(before), 3)))

        val model = JournalParser.parse(completed)
        val revert = ready(StateEdits.tapCircle(model, 3))
        assertEquals(listOf(3), indices(revert))
        val expected = LineDiff.expect(completed).replace(3, "- [ ] padre").lines()
        LineDiff.assertLines(expected, apply(completed, revert), redact = false)
        LineDiff.assertInverseRestores(completed, revert)
    }

    @Test
    fun uncancelOfCancelledParentWithCancelledChildrenChangesOnlyTheParent() {
        val before = doc("# 2026\n## 01.Dic.Mar\n- [-] padre\n\t- [-] hija\n\t\t- [/] nieta\n")
        val model = JournalParser.parse(before)
        val edit = ready(StateEdits.uncancel(model, 2))
        assertEquals(listOf(2), indices(edit))
        LineDiff.assertLines(LineDiff.expect(before).replace(2, "- [ ] padre").lines(), apply(before, edit), redact = false)
        LineDiff.assertInverseRestores(before, edit)
    }

    @Test
    fun dragStopsAtTheParentsHierarchy() {
        val before = doc(
            "# 2026\n## 01.Dic.Mar\n- [ ] p\n\t- [>] migrada\n\t- [-] cancelada\n- [ ] hermana\n\t- [ ] hija de hermana\n" +
                "## 30.Nov.Lun\n\t- [ ] tras heading\n",
        )
        val model = JournalParser.parse(before)
        val edit = ready(StateEdits.tapCircle(model, 2))
        assertEquals(listOf(2), indices(edit)) // exactly one op: no PENDING/UNKNOWN descendants
        LineDiff.assertLines(LineDiff.expect(before).replace(2, "- [x] p").lines(), apply(before, edit), redact = false)
        LineDiff.assertInverseRestores(before, edit)
    }

    @Test
    fun dragReachesPendingGrandchildUnderADoneChild() {
        val before = doc("# 2026\n## 01.Dic.Mar\n- [ ] abuelo\n\t- [x] hijo hecho\n\t\t- [ ] nieto\n\t\t- [x] nieto hecho\n")
        val model = JournalParser.parse(before)
        val edit = ready(StateEdits.tapCircle(model, 2))
        assertEquals(listOf(2, 4), indices(edit))
        val expected = LineDiff.expect(before).replace(2, "- [x] abuelo").replace(4, "\t\t- [x] nieto").lines()
        LineDiff.assertLines(expected, apply(before, edit), redact = false)
        LineDiff.assertInverseRestores(before, edit)
    }

    @Test
    fun notesAndMigratedDescendantsAreNeverTouched() {
        val before = doc("# 2026\n## 01.Dic.Mar\n- [ ] p\n\t- nota\n\t- [>] migrada\n\t- [ ] pendiente\n")
        val model = JournalParser.parse(before)
        val edit = ready(StateEdits.tapCircle(model, 2))
        assertEquals(listOf(2, 5), indices(edit))
        // a migrated parent also completes (drag included, A7/D-09)
        val migrated = doc("# 2026\n## 01.Dic.Mar\n- [>] m\n\t- [ ] sub\n")
        val e2 = ready(StateEdits.tapCircle(JournalParser.parse(migrated), 2))
        assertEquals(listOf(2, 3), indices(e2))
    }
}
