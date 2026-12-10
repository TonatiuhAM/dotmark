package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.action.Action
import dev.tonatiuham.dotmark.core.action.ActionKind
import dev.tonatiuham.dotmark.core.action.Actions
import dev.tonatiuham.dotmark.core.action.AnchoredAction
import dev.tonatiuham.dotmark.core.action.Anchors
import dev.tonatiuham.dotmark.core.action.AttemptedAction
import dev.tonatiuham.dotmark.core.action.ConflictResolver
import dev.tonatiuham.dotmark.core.action.DiscardInfo
import dev.tonatiuham.dotmark.core.action.DiscardReason
import dev.tonatiuham.dotmark.core.action.InsertAction
import dev.tonatiuham.dotmark.core.action.PlanResult
import dev.tonatiuham.dotmark.core.action.Resolution
import dev.tonatiuham.dotmark.core.action.toPlanResult
import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.insertion.Insertions
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.testsupport.LineDiff
import dev.tonatiuham.dotmark.core.testsupport.heading
import dev.tonatiuham.dotmark.core.testsupport.lf
import dev.tonatiuham.dotmark.core.testsupport.modelOf
import dev.tonatiuham.dotmark.core.writer.EntryEdits
import dev.tonatiuham.dotmark.core.writer.FixEdits
import dev.tonatiuham.dotmark.core.writer.HeadingFixOutcome
import dev.tonatiuham.dotmark.core.writer.StateEdits
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Conflict policy on fresh content (spec 04 section 3.5, ADR-070, SYNC-04, decisions D-05..D-07). */
class ConflictResolverTest {
    private val day = heading(2026, 3, 10)
    private val otherDay = heading(2026, 3, 9)
    private val date = LocalDate.of(2026, 3, 10)

    private fun readyEdit(resolution: Resolution): Edit {
        assertTrue("expected Ready but was $resolution", resolution is Resolution.Ready)
        return (resolution as Resolution.Ready).edit
    }

    private fun applied(document: Document, edit: Edit): Document {
        val result = EditApplier.apply(document, edit)
        assertTrue("edit was not applied: $result", result is ApplyResult.Applied)
        return (result as ApplyResult.Applied).document
    }

    private fun discarded(resolution: Resolution): DiscardInfo {
        assertTrue("expected Discarded but was $resolution", resolution is Resolution.Discarded)
        return (resolution as Resolution.Discarded).info
    }

    private fun tapAction(base: JournalModel, index: Int, target: String): Action =
        AnchoredAction(
            AttemptedAction(ActionKind.TOGGLE_DONE, target),
            Anchors.anchor(base, index, true),
        ) { m, i -> StateEdits.tapCircle(m, i).toPlanResult() }

    @Test
    fun shiftedLineRetried() {
        val base = modelOf(lf("# 2026", "", day, "- [ ] a", "- [ ] b"))
        val action = tapAction(base, 4, "- [ ] b")
        val fresh = modelOf(lf("# 2026", "", day, "- [ ] nueva", "- [ ] a", "- [ ] b"))

        val edit = readyEdit(ConflictResolver.resolve(action, fresh))
        val after = applied(fresh.document, edit)
        LineDiff.assertLines(LineDiff.expect(fresh.document).replace(5, "- [x] b").lines(), after, redact = false)

        val unchanged = readyEdit(ConflictResolver.resolve(action, base))
        assertEquals(StateEdits.tapCircle(base, 4), EditOutcome.Ready(unchanged))
    }

    @Test
    fun changedLineDiscarded() {
        val base = modelOf(lf("# 2026", "", day, "- [ ] a", "- [ ] b"))
        val fresh = modelOf(lf("# 2026", "", day, "- [ ] a", "- [ ] b editada"))
        val info = discarded(ConflictResolver.resolve(Actions.tapCircle(base, 4), fresh))
        assertEquals(DiscardReason.TARGET_CHANGED, info.reason)
        assertEquals(listOf("- [ ] b"), info.lineBefore)
        assertEquals(listOf("- [ ] b editada"), info.lineNow)
        assertEquals(ActionKind.TOGGLE_DONE, info.attempted.kind)
        assertEquals("- [ ] b", info.attempted.targetLine)
    }

    @Test
    fun goneLineDiscarded() {
        val base = modelOf(lf("# 2026", "", day, "- [ ] a", "- [ ] b"))
        val fresh = modelOf(lf("# 2026", "", day, "- [ ] a"))
        val info = discarded(ConflictResolver.resolve(Actions.tapCircle(base, 4), fresh))
        assertEquals(DiscardReason.TARGET_GONE, info.reason)
        assertEquals(listOf("- [ ] b"), info.lineBefore)
        assertEquals(null, info.lineNow)
    }

    @Test
    fun movedToAnotherDayDiscarded() {
        // D-05: the identical text exists, but only under another day heading.
        val base = modelOf(lf("# 2026", "", day, "- [ ] a", "- [ ] b"))
        val fresh = modelOf(lf("# 2026", "", day, "- [ ] a", otherDay, "- [ ] b"))
        val info = discarded(ConflictResolver.resolve(Actions.tapCircle(base, 4), fresh))
        assertEquals(DiscardReason.TARGET_GONE, info.reason)
        assertEquals(null, info.lineNow)
    }

    @Test
    fun duplicatesSameCountUsesOrdinal() {
        // D-06: the second of two identical lines stays the second after an external line above them.
        val base = modelOf(lf("# 2026", "", day, "- [ ] llamar", "- [ ] llamar"))
        val fresh = modelOf(lf("# 2026", "", day, "- [ ] externa", "- [ ] llamar", "- [ ] llamar"))
        val edit = readyEdit(ConflictResolver.resolve(Actions.tapCircle(base, 4), fresh))
        val after = applied(fresh.document, edit)
        LineDiff.assertLines(LineDiff.expect(fresh.document).replace(5, "- [x] llamar").lines(), after, redact = false)
    }

    @Test
    fun duplicatesCountChangedDiscarded() {
        val base = modelOf(lf("# 2026", "", day, "- [ ] llamar", "- [ ] llamar"))
        val fresh = modelOf(lf("# 2026", "", day, "- [ ] llamar", "- [ ] llamar", "- [ ] llamar"))
        val info = discarded(ConflictResolver.resolve(Actions.tapCircle(base, 4), fresh))
        assertEquals(DiscardReason.DUPLICATES_CHANGED, info.reason)
    }

    private val parentBase = lf("# 2026", "", day, "- [ ] padre", "\t- [ ] hijo")

    @Test
    fun parentDragNewChildDiscarded() {
        val base = modelOf(parentBase)
        val fresh = modelOf(lf("# 2026", "", day, "- [ ] padre", "\t- [ ] hijo", "\t- [ ] nuevo"))
        val info = discarded(ConflictResolver.resolve(Actions.tapCircle(base, 3), fresh))
        assertEquals(DiscardReason.BLOCK_CHANGED, info.reason)
        assertEquals(listOf("- [ ] padre", "\t- [ ] hijo"), info.lineBefore)
        assertEquals(listOf("- [ ] padre", "\t- [ ] hijo", "\t- [ ] nuevo"), info.lineNow)
    }

    @Test
    fun parentDragChildEditedDiscarded() {
        val base = modelOf(parentBase)
        val fresh = modelOf(lf("# 2026", "", day, "- [ ] padre", "\t- [ ] hijo editado"))
        val cancel = discarded(ConflictResolver.resolve(Actions.cancel(base, 3), fresh))
        assertEquals(DiscardReason.BLOCK_CHANGED, cancel.reason)
        val tap = discarded(ConflictResolver.resolve(Actions.tapCircle(base, 3), fresh))
        assertEquals(DiscardReason.BLOCK_CHANGED, tap.reason)
    }

    @Test
    fun deleteBlockChangedDiscarded() {
        val base = modelOf(parentBase)
        val fresh = modelOf(lf("# 2026", "", day, "- [ ] padre", "\t- [ ] hijo", "\t\t- nota nueva"))
        val info = discarded(ConflictResolver.resolve(Actions.deleteEntry(base, 3), fresh))
        assertEquals(DiscardReason.BLOCK_CHANGED, info.reason)
        assertEquals(ActionKind.DELETE_ENTRY, info.attempted.kind)
    }

    @Test
    fun parentWithoutChildrenGainsChildDiscarded() {
        val base = modelOf(lf("# 2026", "", day, "- [ ] solo"))
        val fresh = modelOf(lf("# 2026", "", day, "- [ ] solo", "\t- [ ] aparecio"))
        val info = discarded(ConflictResolver.resolve(Actions.tapCircle(base, 3), fresh))
        assertEquals(DiscardReason.BLOCK_CHANGED, info.reason)
        assertEquals(listOf("- [ ] solo", "\t- [ ] aparecio"), info.lineNow)
    }

    @Test
    fun singleLineEditIgnoresChildChanges() {
        val base = modelOf(parentBase)
        val fresh = modelOf(lf("# 2026", "", day, "- [ ] padre", "\t- [ ] hijo", "\t- [ ] nuevo"))
        val edit = readyEdit(ConflictResolver.resolve(Actions.editEntry(base, 3, "padre nuevo", emptyList()), fresh))
        val after = applied(fresh.document, edit)
        LineDiff.assertLines(LineDiff.expect(fresh.document).replace(3, "- [ ] padre nuevo").lines(), after, redact = false)
        // Un-cancel is single-line as well: a child change does not discard it.
        val cancelledBase = modelOf(lf("# 2026", "", day, "- [-] padre", "\t- [-] hijo"))
        val cancelledFresh = modelOf(lf("# 2026", "", day, "- [-] padre", "\t- [-] hijo", "\t- [ ] nuevo"))
        readyEdit(ConflictResolver.resolve(Actions.uncancel(cancelledBase, 3), cancelledFresh))
    }

    @Test
    fun insertionRetriedOnNewContent() {
        // INS-03 concurrency: the day heading appeared externally; the insertion goes under it.
        val base = modelOf(lf("# 2026", ""))
        val action = Actions.createEntry(date, NewEntryKind.TASK, "x", emptyList())
        val fresh = modelOf(lf("# 2026", "", day, "- [ ] a"))
        val after = applied(fresh.document, readyEdit(ConflictResolver.resolve(action, fresh)))
        assertEquals(1, after.lines.count { it.text == day })
        assertEquals(1, after.lines.count { it.text == "# 2026" })
        assertEquals("- [ ] x", after.lines[4].text)
        // The planning model is not needed to retry: the same action also works where the year appeared too.
        val freshEmpty = modelOf(lf("# 2025", "", heading(2025, 12, 31), "- [ ] z"))
        val afterYear = applied(freshEmpty.document, readyEdit(ConflictResolver.resolve(action, freshEmpty)))
        assertEquals(1, afterYear.lines.count { it.text == "# 2026" })
        assertTrue(base.size == 2)
    }

    @Test
    fun insertionNeverDiscarded() {
        val action = Actions.createEntry(date, NewEntryKind.TASK, "x", emptyList())
        val contents = listOf(
            "",
            lf("# 2026"),
            lf("# 2026", "", day, "- [ ] a"),
            lf("# 2026", "", "## 1.Mar.Mar", "- [ ] a"),
            lf("texto suelto", "# 2027", "", heading(2027, 1, 1)),
        )
        for (text in contents) {
            val resolution = ConflictResolver.resolve(action, modelOf(text))
            assertTrue("insertion was $resolution", resolution is Resolution.Ready || resolution is Resolution.Rejected)
        }
    }

    @Test
    fun passThrough() {
        val base = modelOf(lf("# 2026", "", day, "- [ ] a"))
        assertEquals(
            Resolution.NoChange,
            ConflictResolver.resolve(Actions.editEntry(base, 3, "a", emptyList()), base),
        )
        val rejecting = AnchoredAction(
            AttemptedAction(ActionKind.CONVERT_NOTE, "- [ ] a"),
            Anchors.anchor(base, 3, false),
        ) { _, _ -> PlanResult.Rejected(RejectReason.NOT_A_NOTE) }
        assertEquals(Resolution.Rejected(RejectReason.NOT_A_NOTE), ConflictResolver.resolve(rejecting, base))
        val insertRejecting = InsertAction(AttemptedAction(ActionKind.CREATE_ENTRY, null)) {
            PlanResult.Rejected(RejectReason.EMPTY_TEXT)
        }
        assertEquals(Resolution.Rejected(RejectReason.EMPTY_TEXT), ConflictResolver.resolve(insertRejecting, base))
    }

    @Test
    fun factoriesMatchDirectWriters() {
        val baseText = lf(
            "# 2026",
            "",
            day,
            "- [ ] padre",
            "\t- [ ] hijo",
            "- [-] cancelada",
            "- nota",
            " - [ ] sangria mala",
            "## 1.Dic.Mar",
        )
        val base = modelOf(baseText)
        // An external line at the top region shifts every index by one and changes no region.
        val fresh = modelOf("texto externo\n$baseText")
        val shifted = 1

        fun same(action: Action, direct: EditOutcome) {
            assertTrue("direct writer was $direct", direct is EditOutcome.Ready)
            assertEquals(
                Resolution.Ready((direct as EditOutcome.Ready).edit),
                ConflictResolver.resolve(action, fresh),
            )
        }
        same(Actions.tapCircle(base, 3), StateEdits.tapCircle(fresh, 3 + shifted))
        same(Actions.cancel(base, 3), StateEdits.cancel(fresh, 3 + shifted))
        same(Actions.uncancel(base, 5), StateEdits.uncancel(fresh, 5 + shifted))
        same(Actions.editEntry(base, 3, "padre nuevo", listOf("CASA")), EntryEdits.editEntry(fresh, 3 + shifted, "padre nuevo", listOf("CASA")))
        same(Actions.convertNoteToTask(base, 6), EntryEdits.convertNoteToTask(fresh, 6 + shifted))
        same(Actions.convertNoteToTask(base, 6, "otra", listOf("CASA")), EntryEdits.convertNoteToTask(fresh, 6 + shifted, "otra", listOf("CASA")))
        same(Actions.convertTaskToNote(base, 3), EntryEdits.convertTaskToNote(fresh, 3 + shifted))
        same(Actions.convertTaskToNote(base, 4, "otra", listOf("CASA")), EntryEdits.convertTaskToNote(fresh, 4 + shifted, "otra", listOf("CASA")))
        same(Actions.deleteEntry(base, 3), EntryEdits.deleteEntry(fresh, 3 + shifted))
        same(Actions.hoistMalformedEntry(base, 7), FixEdits.hoistMalformedEntry(fresh, 7 + shifted))
        same(Actions.makeChildOfPrevious(base, 7), FixEdits.makeChildOfPrevious(fresh, 7 + shifted))
        same(
            Actions.createEntry(date, NewEntryKind.NOTE, "nota nueva", listOf("CASA")),
            Insertions.createEntry(fresh, date, NewEntryKind.NOTE, "nota nueva", listOf("CASA")),
        )
        val fix = FixEdits.fixDayHeading(fresh, 8 + shifted)
        assertTrue("direct writer was $fix", fix is HeadingFixOutcome.Ready)
        assertEquals(
            Resolution.Ready((fix as HeadingFixOutcome.Ready).edit),
            ConflictResolver.resolve(Actions.fixDayHeading(base, 8), fresh),
        )
        assertEquals("- [ ] padre", Actions.tapCircle(base, 3).attempted.targetLine)
        assertEquals(ActionKind.CREATE_ENTRY, Actions.createEntry(date, NewEntryKind.TASK, "x", emptyList()).attempted.kind)
    }

    /** Neither what is in its place now nor what it has become is converted. */
    @Test
    fun aConversionOfAnEntryThatIsAnotherNowIsDiscarded() {
        val base = modelOf(lf("# 2026", "", day, "- [ ] a", "- nota", "- [ ] b"))
        for (now in listOf("- [x] a", "- [ ] a cambiada", "- a", "\t- [ ] a", "- [ ] a ")) {
            val fresh = modelOf(lf("# 2026", "", day, now, "- nota", "- [ ] b"))
            for (action in listOf(Actions.convertTaskToNote(base, 3), Actions.convertTaskToNote(base, 3, "otra", listOf("CASA")))) {
                val info = discarded(ConflictResolver.resolve(action, fresh))
                assertEquals(DiscardReason.TARGET_CHANGED, info.reason)
                assertEquals(AttemptedAction(ActionKind.CONVERT_TASK, "- [ ] a"), info.attempted)
            }
        }
        val gone = modelOf(lf("# 2026", "", day, "- [ ] b"))
        assertEquals(ActionKind.CONVERT_TASK, discarded(ConflictResolver.resolve(Actions.convertTaskToNote(base, 3), gone)).attempted.kind)
        assertEquals(ActionKind.CONVERT_NOTE, discarded(ConflictResolver.resolve(Actions.convertNoteToTask(base, 4, "otra", emptyList()), gone)).attempted.kind)
    }

    @Test
    fun resubmitAnchoredAfterWriteIsDiscarded() {
        val base = modelOf(lf("# 2026", "", day, "- [ ] a", "- [ ] b"))
        val action = Actions.tapCircle(base, 4)
        val written = modelOf(lf("# 2026", "", day, "- [ ] a", "- [x] b"))
        val resolution = ConflictResolver.resolve(action, written)
        assertEquals(DiscardReason.TARGET_CHANGED, discarded(resolution).reason)
    }

    @Test
    fun resubmitInsertInsertsAgain() {
        val action = Actions.createEntry(date, NewEntryKind.TASK, "x", emptyList())
        val once = modelOf(lf("# 2026", "", day, "- [ ] x"))
        val after = applied(once.document, readyEdit(ConflictResolver.resolve(action, once)))
        assertEquals(2, after.lines.count { it.text == "- [ ] x" })
    }
}
