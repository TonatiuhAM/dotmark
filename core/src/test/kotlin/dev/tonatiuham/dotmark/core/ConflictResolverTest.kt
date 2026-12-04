package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.action.Action
import dev.tonatiuham.dotmark.core.action.ActionKind
import dev.tonatiuham.dotmark.core.action.AnchoredAction
import dev.tonatiuham.dotmark.core.action.Anchors
import dev.tonatiuham.dotmark.core.action.AttemptedAction
import dev.tonatiuham.dotmark.core.action.ConflictResolver
import dev.tonatiuham.dotmark.core.action.Resolution
import dev.tonatiuham.dotmark.core.action.toPlanResult
import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.testsupport.LineDiff
import dev.tonatiuham.dotmark.core.testsupport.heading
import dev.tonatiuham.dotmark.core.testsupport.lf
import dev.tonatiuham.dotmark.core.testsupport.modelOf
import dev.tonatiuham.dotmark.core.writer.StateEdits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Conflict policy on fresh content (spec 04 section 3.5, ADR-070, SYNC-04, decisions D-05..D-07). */
class ConflictResolverTest {
    private val day = heading(2026, 3, 10)

    private fun readyEdit(resolution: Resolution): Edit {
        assertTrue("expected Ready but was $resolution", resolution is Resolution.Ready)
        return (resolution as Resolution.Ready).edit
    }

    private fun applied(document: Document, edit: Edit): Document {
        val result = EditApplier.apply(document, edit)
        assertTrue("edit was not applied: $result", result is ApplyResult.Applied)
        return (result as ApplyResult.Applied).document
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
}
