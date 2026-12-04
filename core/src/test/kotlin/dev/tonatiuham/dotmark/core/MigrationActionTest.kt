package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.action.ActionKind
import dev.tonatiuham.dotmark.core.action.ActionWarning
import dev.tonatiuham.dotmark.core.action.AttemptedAction
import dev.tonatiuham.dotmark.core.action.ConflictResolver
import dev.tonatiuham.dotmark.core.action.DiscardInfo
import dev.tonatiuham.dotmark.core.action.DiscardReason
import dev.tonatiuham.dotmark.core.action.EditAction
import dev.tonatiuham.dotmark.core.action.MigrationActions
import dev.tonatiuham.dotmark.core.action.Resolution
import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.insertion.Insertions
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.core.migrate.MigrationEdits
import dev.tonatiuham.dotmark.core.migrate.MigrationOutcome
import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.findMigrationCopy
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.testsupport.heading
import dev.tonatiuham.dotmark.core.testsupport.lf
import dev.tonatiuham.dotmark.core.testsupport.modelOf
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Migrate, un-migrate and create-child through the conflict resolver (spec 04 section 3.5, D-07, D-08, SYNC-04). */
class MigrationActionTest {
    private val tomorrow = LocalDate.of(2026, 12, 2)
    private val d0 = heading(2026, 11, 30)
    private val d1 = heading(2026, 12, 1)
    private val d2 = heading(2026, 12, 2)

    private fun model(lines: List<String>): JournalModel = modelOf(lf(*lines.toTypedArray()))

    private fun linesOf(document: Document): List<String> = document.lines.map { it.text }

    private fun readyOf(resolution: Resolution): Resolution.Ready {
        assertTrue("expected Ready but was $resolution", resolution is Resolution.Ready)
        return resolution as Resolution.Ready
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

    /** The write of [outcome] on [before]: the model after it and the undo action over its recorded inverse. */
    private class Written(val after: JournalModel, val undo: EditAction)

    private fun write(before: JournalModel, edit: Edit, target: String?): Written {
        val result = EditApplier.apply(before.document, edit)
        assertTrue("edit was not applied: $result", result is ApplyResult.Applied)
        result as ApplyResult.Applied
        val after = JournalParser.parse(result.document)
        return Written(after, EditAction(AttemptedAction(ActionKind.UNDO, target), after, result.inverse))
    }

    private fun migrateEdit(m: JournalModel, index: Int): Edit =
        (MigrationEdits.migrate(m, index, tomorrow) as MigrationOutcome.Ready).edit

    private val base = listOf("# 2026", d1, "- [ ] x", d0, "- [ ] a", "\t- [ ] b")

    // ---- migrate --------------------------------------------------------------------------------------------

    @Test
    fun migrateRetriedAfterUnrelatedChange() {
        val m = model(base)
        val action = MigrationActions.migrate(m, 4, tomorrow)
        assertEquals(ActionKind.MIGRATE, action.attempted.kind)
        assertEquals("- [ ] a", action.attempted.targetLine)

        // An external line appears in another day: indices shift, the copy is recomputed on the fresh content.
        val freshLines = base.toMutableList().also { it.add(3, "- [ ] externa") }
        val fresh = model(freshLines)
        val ready = readyOf(ConflictResolver.resolve(action, fresh))
        assertEquals(emptySet<ActionWarning>(), ready.warnings)
        assertEquals(migrateEdit(fresh, 5), ready.edit)

        val after = JournalParser.parse(applied(fresh.document, ready.edit))
        val original = linesOf(after.document).indexOf("- [>] a")
        val copy = after.findMigrationCopy(original)
        assertNotNull(copy)
        assertEquals(tomorrow, after.dateOf(copy!!))
        assertTrue(linesOf(after.document).contains("- [ ] externa"))
    }

    @Test
    fun migrateUsesHeadingCreatedExternally() {
        val m = model(base)
        val action = MigrationActions.migrate(m, 4, tomorrow)

        // Tomorrow's heading (with an entry) was added externally: the copy goes under it, no second heading.
        val freshLines = listOf("# 2026", d2, "- [ ] z", d1, "- [ ] x", d0, "- [ ] a", "\t- [ ] b")
        val fresh = model(freshLines)
        val ready = readyOf(ConflictResolver.resolve(action, fresh))
        val after = JournalParser.parse(applied(fresh.document, ready.edit))
        val lines = linesOf(after.document)
        assertEquals(1, lines.count { it == d2 })
        val original = lines.indexOf("- [>] a")
        val copy = after.findMigrationCopy(original)
        assertNotNull(copy)
        assertEquals(tomorrow, after.dateOf(copy!!))
        assertEquals("- [ ] z", lines[2])
    }

    @Test
    fun migrateChildChangedDiscarded() {
        val action = MigrationActions.migrate(model(base), 4, tomorrow)
        val fresh = model(base.toMutableList().also { it[5] = "\t- [ ] b editado" })
        val info = discarded(ConflictResolver.resolve(action, fresh))
        assertEquals(DiscardReason.BLOCK_CHANGED, info.reason)
        assertEquals(ActionKind.MIGRATE, info.attempted.kind)
        assertEquals(listOf("- [ ] a", "\t- [ ] b"), info.lineBefore)
    }

    @Test
    fun migrateChildAddedDiscarded() {
        val action = MigrationActions.migrate(model(base), 4, tomorrow)
        val fresh = model(base + "\t- [ ] agregado")
        val info = discarded(ConflictResolver.resolve(action, fresh))
        assertEquals(DiscardReason.BLOCK_CHANGED, info.reason)
        assertEquals(listOf("- [ ] a", "\t- [ ] b", "\t- [ ] agregado"), info.lineNow)
    }

    // ---- un-migrate -----------------------------------------------------------------------------------------

    private val migrated = listOf("# 2026", d2, "- [ ] a", "\t- [ ] b", d0, "- [>] a", "\t- [>] b")

    @Test
    fun unmigrateWithIdenticalCopyDeletesIt() {
        val action = MigrationActions.unmigrate(model(migrated), 5)
        assertEquals(ActionKind.UNMIGRATE, action.attempted.kind)
        val fresh = model(migrated.toMutableList().also { it.add(1, "- [ ] sin fecha") })
        val ready = readyOf(ConflictResolver.resolve(action, fresh))
        assertEquals(emptySet<ActionWarning>(), ready.warnings)
        val after = linesOf(applied(fresh.document, ready.edit))
        assertEquals(listOf("# 2026", "- [ ] sin fecha", d2, d0, "- [ ] a", "\t- [ ] b"), after)
    }

    @Test
    fun unmigrateCopyChangedOnFreshKeepsCopy() {
        val action = MigrationActions.unmigrate(model(migrated), 5)
        // The copy was edited externally after the action was built: recomputed on the fresh content, it is kept.
        val freshLines = migrated.toMutableList().also { it[3] = "\t- [ ] b editado" }
        val fresh = model(freshLines)
        val ready = readyOf(ConflictResolver.resolve(action, fresh))
        assertEquals(setOf(ActionWarning.COPY_KEPT), ready.warnings)
        val after = linesOf(applied(fresh.document, ready.edit))
        assertEquals(freshLines.toMutableList().also { it[5] = "- [ ] a"; it[6] = "\t- [ ] b" }, after)
    }

    // ---- create child ---------------------------------------------------------------------------------------

    private val withParent = listOf("# 2026", d1, "- [ ] p", "\t- [ ] q", d0, "- [ ] z")

    @Test
    fun createChildParentShifted() {
        val action = MigrationActions.createChild(model(withParent), 2, NewEntryKind.TASK, "nuevo", emptyList())
        assertEquals(ActionKind.CREATE_CHILD, action.attempted.kind)
        assertEquals("- [ ] p", action.attempted.targetLine)

        val fresh = model(withParent.toMutableList().also { it.add(2, "- [ ] externa") })
        val ready = readyOf(ConflictResolver.resolve(action, fresh))
        val direct = Insertions.createChild(fresh, 3, NewEntryKind.TASK, "nuevo", emptyList())
        assertEquals((direct as dev.tonatiuham.dotmark.core.edit.EditOutcome.Ready).edit, ready.edit)
        val after = linesOf(applied(fresh.document, ready.edit))
        assertEquals(listOf("# 2026", d1, "- [ ] externa", "- [ ] p", "\t- [ ] q", "\t- [ ] nuevo", d0, "- [ ] z"), after)
    }

    @Test
    fun createChildParentChangedDiscarded() {
        // [FLAGGED ASSUMPTION] RESEARCH A13: a parent that is not re-found unchanged discards the child insertion.
        val action = MigrationActions.createChild(model(withParent), 2, NewEntryKind.TASK, "nuevo", emptyList())
        val fresh = model(withParent.toMutableList().also { it[2] = "- [ ] p editado" })
        val info = discarded(ConflictResolver.resolve(action, fresh))
        assertEquals(ActionKind.CREATE_CHILD, info.attempted.kind)
        assertEquals(DiscardReason.TARGET_CHANGED, info.reason)
    }

    // ---- undo -----------------------------------------------------------------------------------------------

    @Test
    fun undoMigrateAfterShift() {
        val before = model(base)
        val written = write(before, migrateEdit(before, 4), "- [ ] a")
        // An external line is added in another day after the migration: the undo is re-targeted on it (D-08).
        val afterLines = linesOf(written.after.document)
        val fresh = model(afterLines.toMutableList().also { it.add(afterLines.indexOf("- [ ] x") + 1, "- [ ] externa") })
        val ready = readyOf(ConflictResolver.resolve(written.undo, fresh))
        val restored = linesOf(applied(fresh.document, ready.edit))
        assertEquals(base.toMutableList().also { it.add(3, "- [ ] externa") }, restored)
    }

    @Test
    fun undoUnmigrate() {
        val m = model(migrated)
        val unmigrate = MigrationEdits.unmigrate(m, 5) as MigrationOutcome.Ready
        val written = write(m, unmigrate.edit, "- [>] a")
        val afterLines = linesOf(written.after.document)
        assertEquals(listOf("# 2026", d2, d0, "- [ ] a", "\t- [ ] b"), afterLines)
        // Unchanged file: the recorded inverse as is; changed file: re-targeted. Both restore the migrated shape.
        assertEquals(migrated, linesOf(applied(written.after.document, readyOf(ConflictResolver.resolve(written.undo, written.after)).edit)))
        val fresh = model(afterLines.toMutableList().also { it.add(1, "- [ ] sin fecha") })
        val ready = readyOf(ConflictResolver.resolve(written.undo, fresh))
        assertEquals(migrated.toMutableList().also { it.add(1, "- [ ] sin fecha") }, linesOf(applied(fresh.document, ready.edit)))
    }
}
