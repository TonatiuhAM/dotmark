package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.action.Action
import dev.tonatiuham.dotmark.core.action.ActionKind
import dev.tonatiuham.dotmark.core.action.Actions
import dev.tonatiuham.dotmark.core.action.BatchAction
import dev.tonatiuham.dotmark.core.action.ConflictResolver
import dev.tonatiuham.dotmark.core.action.DiscardInfo
import dev.tonatiuham.dotmark.core.action.DiscardReason
import dev.tonatiuham.dotmark.core.action.Resolution
import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.testsupport.LineDiff
import dev.tonatiuham.dotmark.core.testsupport.lf
import dev.tonatiuham.dotmark.core.testsupport.modelOf
import dev.tonatiuham.dotmark.core.writer.FixBatch
import dev.tonatiuham.dotmark.core.writer.FixEdits
import dev.tonatiuham.dotmark.core.writer.FixKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * "Corregir todo" as one action through the conflict policy (C-03, ADR-126, ADR-210, spec 04 section 3.5): every
 * item line is re-found with its anchor and the whole batch is written or nothing is.
 */
class FixAllActionTest {
    // 3: valid entry, 4: malformed entry (child of 3), 5: malformed heading, 6: malformed entry (hoisted).
    private val base: JournalModel = modelOf(
        lf("# 2026", "", "## 30.Nov.Lun", "- [ ] a", " - [ ] uno", "## 1.Dic.Mar", " - [ ] dos"),
    )

    private fun batchOf(model: JournalModel): FixBatch = FixEdits.fixAll(model).also {
        assertTrue("the base must have items", it.items.isNotEmpty())
    }

    private fun action(model: JournalModel = base): Action = Actions.fixAll(model, batchOf(model))

    private fun applied(document: Document, edit: Edit): Document {
        val result = EditApplier.apply(document, edit)
        assertTrue("edit was not applied: $result", result is ApplyResult.Applied)
        return (result as ApplyResult.Applied).document
    }

    private fun discarded(resolution: Resolution): DiscardInfo {
        assertTrue("expected Discarded but was $resolution", resolution is Resolution.Discarded)
        return (resolution as Resolution.Discarded).info
    }

    @Test
    fun theBatchIsOneActionNamedCorregirTodo() {
        val a = action()
        assertTrue(a is BatchAction)
        assertEquals(ActionKind.FIX_ALL, a.attempted.kind)
        assertNull(a.attempted.targetLine)
        assertEquals(3, (a as BatchAction).anchors.size)
    }

    @Test
    fun unchangedFileResolvesToExactlyTheBatchEdit() {
        val batch = batchOf(base)
        assertEquals(listOf(FixKind.CHILD, FixKind.HEADING, FixKind.HOIST), batch.items.map { it.kind })
        val resolution = ConflictResolver.resolve(Actions.fixAll(base, batch), base)
        assertTrue("expected Ready but was $resolution", resolution is Resolution.Ready)
        assertEquals(batch.edit, (resolution as Resolution.Ready).edit)
    }

    @Test
    fun linesInsertedAboveRetargetEveryItemAndChangeNothingElse() {
        val fresh = modelOf(
            lf("# 2026", "", "## 30.Nov.Lun", "- [ ] nueva", "- [ ] a", " - [ ] uno", "## 1.Dic.Mar", " - [ ] dos"),
        )
        val resolution = ConflictResolver.resolve(action(), fresh)
        assertTrue("expected Ready but was $resolution", resolution is Resolution.Ready)
        val after = applied(fresh.document, (resolution as Resolution.Ready).edit)
        LineDiff.assertLines(
            LineDiff.expect(fresh.document)
                .replace(5, "\t- [ ] uno")
                .replace(6, "## 01.Dic.Mar")
                .replace(7, "- [ ] dos")
                .lines(),
            after,
            redact = false,
        )
    }

    @Test
    fun anItemLineEditedOutsideDiscardsTheWholeBatch() {
        val fresh = modelOf(
            lf("# 2026", "", "## 30.Nov.Lun", "- [ ] a", " - [ ] uno cambiado", "## 1.Dic.Mar", " - [ ] dos"),
        )
        val info = discarded(ConflictResolver.resolve(action(), fresh))
        assertEquals(DiscardReason.TARGET_CHANGED, info.reason)
        assertEquals(ActionKind.FIX_ALL, info.attempted.kind)
        assertEquals(listOf(" - [ ] uno"), info.lineBefore)
        assertEquals(listOf(" - [ ] uno cambiado"), info.lineNow)
    }

    @Test
    fun anItemLineDeletedDiscardsTheWholeBatch() {
        val fresh = modelOf(lf("# 2026", "", "## 30.Nov.Lun", "- [ ] a", " - [ ] uno", "## 1.Dic.Mar"))
        val info = discarded(ConflictResolver.resolve(action(), fresh))
        assertEquals(DiscardReason.TARGET_GONE, info.reason)
        assertEquals(ActionKind.FIX_ALL, info.attempted.kind)
        assertEquals(listOf(" - [ ] dos"), info.lineBefore)
        assertNull(info.lineNow)
    }

    @Test
    fun aChangedNumberOfIdenticalLinesDiscardsTheWholeBatch() {
        val fresh = modelOf(
            lf("# 2026", "", "## 30.Nov.Lun", "- [ ] a", " - [ ] uno", " - [ ] uno", "## 1.Dic.Mar", " - [ ] dos"),
        )
        val info = discarded(ConflictResolver.resolve(action(), fresh))
        assertEquals(DiscardReason.DUPLICATES_CHANGED, info.reason)
        assertEquals(ActionKind.FIX_ALL, info.attempted.kind)
    }

    @Test
    fun aValidEntryAboveAHoistedItemChangesWhatTheBatchWouldWriteAndDiscardsIt() {
        val before = modelOf(lf("# 2026", "", "## 30.Nov.Lun", " - [ ] uno", "## 1.Dic.Mar"))
        val batch = batchOf(before)
        assertEquals(listOf(FixKind.HOIST, FixKind.HEADING), batch.items.map { it.kind })

        val fresh = modelOf(lf("# 2026", "", "## 30.Nov.Lun", "- [ ] nueva", " - [ ] uno", "## 1.Dic.Mar"))
        val info = discarded(ConflictResolver.resolve(Actions.fixAll(before, batch), fresh))
        assertEquals(DiscardReason.CONTEXT_CHANGED, info.reason)
        assertEquals(ActionKind.FIX_ALL, info.attempted.kind)
        assertEquals(listOf(" - [ ] uno", "## 1.Dic.Mar"), info.lineBefore)
        assertEquals(listOf(" - [ ] uno", "## 1.Dic.Mar"), info.lineNow)
    }

    @Test
    fun itemsFoundInADifferentOrderDiscardTheWholeBatch() {
        val fresh = modelOf(
            lf("# 2026", "", "## 30.Nov.Lun", "- [ ] a", "## 1.Dic.Mar", " - [ ] dos", " - [ ] uno"),
        )
        val info = discarded(ConflictResolver.resolve(action(), fresh))
        assertEquals(DiscardReason.CONTEXT_CHANGED, info.reason)
        assertEquals(ActionKind.FIX_ALL, info.attempted.kind)
    }

    @Test
    fun aBatchWithoutItemsIsNeverAnAction() {
        val clean = modelOf(lf("# 2026", "", "## 30.Nov.Lun", "- [ ] a"))
        val empty = FixEdits.fixAll(clean)
        assertTrue(empty.items.isEmpty())
        assertThrows(IllegalArgumentException::class.java) { Actions.fixAll(clean, empty) }
    }
}
