package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.edit.LineOp
import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.testsupport.LineDiff
import dev.tonatiuham.dotmark.core.testsupport.doc
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import dev.tonatiuham.dotmark.core.writer.StateEdits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Completing or cancelling a parent reaches its PENDING/UNKNOWN descendants only (ADR-089, D-08 to D-10, EDIT-02). */
class ParentDragTest {

    private fun model(name: String): JournalModel = JournalParser.parse(fixtureDoc(name))

    private fun inline(text: String): JournalModel = JournalParser.parse(doc(text))

    private fun ready(outcome: EditOutcome): Edit {
        assertTrue("expected Ready but was $outcome", outcome is EditOutcome.Ready)
        return (outcome as EditOutcome.Ready).edit
    }

    private fun indices(edit: Edit): List<Int> = edit.ops.map { it.index }

    private fun apply(before: Document, edit: Edit): Document =
        (EditApplier.apply(before, edit) as ApplyResult.Applied).document

    @Test
    fun tapCircleOnParentDragsEveryPendingOrUnknownDescendant() {
        val m = model("children.md")
        val edit = ready(StateEdits.tapCircle(m, 3))
        assertEquals(listOf(3, 4, 6, 9, 11), indices(edit))
        assertTrue(edit.ops.all { (it as LineOp.ReplaceStateChar).to == "x" })

        val after = LineDiff.assertInverseRestores(m.document, edit)
        val expected = LineDiff.expect(m.document)
            .replace(3, "- [x] padre")
            .replace(4, "\t- [x] hija pendiente")
            .replace(6, "\t\t- [x] nieta pendiente")
            .replace(9, "\t- [x] hija desconocida tras opaca")
            .replace(11, "\t- [x] hija tras mal indentada")
            .lines()
        LineDiff.assertLines(expected, after, redact = false)
        // Untouched on purpose: done child 5, notes 7, 13 and 14, opaque 8, malformed 10, indented-after-heading 16.
        for (i in listOf(5, 7, 8, 10, 12, 13, 14, 15, 16)) assertEquals(m.document.lines[i], after.lines[i])
    }

    @Test
    fun cancelOnParentWritesDashOnTheSameLines() {
        val m = model("children.md")
        val edit = ready(StateEdits.cancel(m, 3))
        assertEquals(listOf(3, 4, 6, 9, 11), indices(edit))
        assertTrue(edit.ops.all { (it as LineOp.ReplaceStateChar).to == "-" })

        val after = LineDiff.assertInverseRestores(m.document, edit)
        val expected = LineDiff.expect(m.document)
            .replace(3, "- [-] padre")
            .replace(4, "\t- [-] hija pendiente")
            .replace(6, "\t\t- [-] nieta pendiente")
            .replace(9, "\t- [-] hija desconocida tras opaca")
            .replace(11, "\t- [-] hija tras mal indentada")
            .lines()
        LineDiff.assertLines(expected, after, redact = false)
    }

    @Test
    fun revertingACompletedParentChangesOnlyTheParent() {
        val m = model("children.md")
        val completed = apply(m.document, ready(StateEdits.tapCircle(m, 3)))
        val m2 = JournalParser.parse(completed)
        val edit = ready(StateEdits.tapCircle(m2, 3))
        assertEquals(listOf(3), indices(edit))
        val after = LineDiff.assertInverseRestores(completed, edit)
        LineDiff.assertLines(LineDiff.expect(completed).replace(3, "- [ ] padre").lines(), after, redact = false)
    }

    @Test
    fun uncancellingACancelledParentChangesOnlyTheParent() {
        val m = inline("# 2026\n## 01.Dic.Mar\n- [-] padre\n\t- [-] hija\n\t- [/] hija slash\n")
        val edit = ready(StateEdits.uncancel(m, 2))
        assertEquals(listOf(2), indices(edit))
        val after = LineDiff.assertInverseRestores(m.document, edit)
        LineDiff.assertLines(LineDiff.expect(m.document).replace(2, "- [ ] padre").lines(), after, redact = false)
    }

    private val boundaries =
        "# 2026\n## 01.Dic.Mar\n- [ ] p\n\t- [>] migrada\n\t- [-] cancelada\n- [ ] hermana\n\t- [ ] hija de hermana\n" +
            "## 30.Nov.Lun\n\t- [ ] tras heading\n"

    @Test
    fun taskWithNoPendingDescendantsYieldsExactlyOneOp() {
        val m = inline(boundaries)
        val edit = ready(StateEdits.tapCircle(m, 2))
        assertEquals(listOf(2), indices(edit))
    }

    @Test
    fun dragStopsAtTheParentsHierarchy() {
        val m = inline(boundaries)
        val edit = ready(StateEdits.tapCircle(m, 2))
        val after = LineDiff.assertInverseRestores(m.document, edit)
        LineDiff.assertLines(LineDiff.expect(m.document).replace(2, "- [x] p").lines(), after, redact = false)
        // Sibling 5, its child 6 and the entry after the heading 8 are byte-identical.
        for (i in listOf(3, 4, 5, 6, 7, 8)) assertEquals(m.document.lines[i], after.lines[i])
    }

    @Test
    fun siblingDragStaysInsideItsOwnSubtree() {
        val m = inline(boundaries)
        val edit = ready(StateEdits.tapCircle(m, 5))
        assertEquals(listOf(5, 6), indices(edit))
        val after = LineDiff.assertInverseRestores(m.document, edit)
        val expected = LineDiff.expect(m.document)
            .replace(5, "- [x] hermana")
            .replace(6, "\t- [x] hija de hermana")
            .lines()
        LineDiff.assertLines(expected, after, redact = false)
    }

    @Test
    fun dragReachesAPendingGrandchildUnderADoneChild() {
        val m = inline("# 2026\n## 01.Dic.Mar\n- [ ] abuelo\n\t- [x] hijo hecho\n\t\t- [ ] nieto\n\t\t\t- [?] bisnieto\n")
        val edit = ready(StateEdits.tapCircle(m, 2))
        assertEquals(listOf(2, 4, 5), indices(edit))
        val after = LineDiff.assertInverseRestores(m.document, edit)
        val expected = LineDiff.expect(m.document)
            .replace(2, "- [x] abuelo")
            .replace(4, "\t\t- [x] nieto")
            .replace(5, "\t\t\t- [x] bisnieto")
            .lines()
        LineDiff.assertLines(expected, after, redact = false)
    }

    @Test
    fun nonPendingDescendantsAndNotesAreSkippedButAPendingTaskUnderANoteIsReached() {
        val m = inline(
            "# 2026\n## 01.Dic.Mar\n- [ ] p\n\t- [>] m\n\t- [-] c\n\t- [/] s\n\t- [x] d\n\t- nota\n\t\t- [ ] hija de nota\n",
        )
        val edit = ready(StateEdits.tapCircle(m, 2))
        // The task under the note is a descendant of the note, which is an entry, so the chain reaches it (D-07).
        assertEquals(listOf(2, 8), indices(edit))
        LineDiff.assertInverseRestores(m.document, edit)
    }

    @Test
    fun opsAreParentFirstThenAscendingAndTheInverseRestoresRegardlessOfOrder() {
        val m = model("children.md")
        val edit = ready(StateEdits.tapCircle(m, 3))
        assertEquals(indices(edit).sorted(), indices(edit))
        assertEquals(3, indices(edit).first())
        val forward = apply(m.document, edit)
        val shuffled = Edit(edit.inverse().ops.reversed())
        val restored = (EditApplier.apply(forward, shuffled) as ApplyResult.Applied).document
        assertEquals(m.document, restored)
    }
}
