package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.core.action.ActionWarning
import dev.tonatiuham.dotmark.data.ByteDiff
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.LocalDate

class TaskUseCasesTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val day = dayHeading(LocalDate.of(2026, 12, 2))

    private fun journal(vararg entries: String): List<String> = listOf("# 2026", "", day) + entries

    private fun fixture(vararg entries: String, today: LocalDate = LocalDate.of(2026, 12, 2)) =
        UseCaseFixture(folder, journal(*entries), today)

    private fun changedLines(before: ByteArray, after: ByteArray): Int {
        val diff = ByteDiff.diff(before, after)
        return maxOf(diff.removed.size, diff.added.size)
    }

    // ---- toggleDone (ACT-01) --------------------------------------------------------------------------------

    @Test
    fun completingFromEveryNonDoneStateWritesDoneAndPushesCompleted() = runBlocking {
        for (state in listOf(" ", ">", "-", "?")) {
            val f = fixture("- [$state] a")
            val before = f.bytes()

            val result = f.useCases.toggleDone(f.model, f.index("- [$state] a"))

            assertEquals("state [$state]", UseCaseResult.Done(offerUndo = UndoKind.COMPLETED), result)
            assertEquals(journal("- [x] a"), f.textLines())
            assertEquals(1, changedLines(before, f.bytes()))
            assertEquals(1, f.undo.size)
            assertEquals(UndoKind.COMPLETED, f.undo.peek()!!.kind)
        }
    }

    @Test
    fun uncheckingWritesPendingAndPushesNothing() = runBlocking {
        val f = fixture("- [x] a")

        val result = f.useCases.toggleDone(f.model, f.index("- [x] a"))

        assertEquals(UseCaseResult.Done(), result)
        assertEquals(journal("- [ ] a"), f.textLines())
        assertEquals(0, f.undo.size)
    }

    @Test
    fun completingAParentChangesTheParentAndItsPendingChildOnly() = runBlocking {
        val f = fixture("- [ ] p", "\t- [ ] pending", "\t- [x] done", "- [ ] next")
        f.useCases.toggleDone(f.model, f.index("- [ ] p"))

        assertEquals(journal("- [x] p", "\t- [x] pending", "\t- [x] done", "- [ ] next"), f.textLines())
        assertEquals(1, f.undo.size)
    }

    @Test
    fun uncheckingAParentLeavesItsChildren() = runBlocking {
        val f = fixture("- [x] p", "\t- [x] c")
        f.useCases.toggleDone(f.model, f.index("- [x] p"))

        assertEquals(journal("- [ ] p", "\t- [x] c"), f.textLines())
    }

    // ---- migrate / unmigrate (ACT-02) -----------------------------------------------------------------------

    @Test
    fun migrateTargetsTomorrowAcrossTheYearBoundary() = runBlocking {
        val last = dayHeading(LocalDate.of(2026, 12, 31))
        val f = UseCaseFixture(
            folder,
            listOf("# 2026", "", last, "- [ ] a"),
            today = LocalDate.of(2026, 12, 31),
        )
        val result = f.useCases.migrate(f.model, f.index("- [ ] a"))

        assertEquals(UseCaseResult.Done(offerUndo = UndoKind.MIGRATED), result)
        val lines = f.textLines()
        val newHeading = dayHeading(LocalDate.of(2027, 1, 1))
        assertTrue("heading for 2027-01-01 present", lines.contains(newHeading))
        assertTrue("original marked migrated", lines.contains("- [>] a"))
        val headingAt = lines.indexOf(newHeading)
        assertEquals("- [ ] a", lines[headingAt + 1])
        assertEquals(1, f.undo.size)
        assertEquals(UndoKind.MIGRATED, f.undo.peek()!!.kind)
    }

    @Test
    fun unmigratePushesNothingAndKeepsAnEditedCopyWithAWarning() = runBlocking {
        val f = fixture("- [ ] a", today = LocalDate.of(2026, 12, 2))
        f.useCases.migrate(f.model, f.index("- [ ] a"))
        f.undo.clear()
        // The copy under tomorrow's heading is marked done outside the app (a modified copy, ADR-087).
        f.externalRewrite(f.textLines().map { if (it == "- [ ] a") "- [x] a" else it })

        val result = f.useCases.unmigrate(f.model, f.index("- [>] a"))

        assertEquals(UseCaseResult.Done(warnings = setOf(ActionWarning.COPY_KEPT)), result)
        assertTrue(f.textLines().contains("- [ ] a"))
        assertTrue(f.textLines().contains("- [x] a"))
        assertEquals(0, f.undo.size)
    }

    @Test
    fun unmigrateOfAnUntouchedCopyRemovesItAndPushesNothing() = runBlocking {
        val f = fixture("- [ ] a")
        f.useCases.migrate(f.model, f.index("- [ ] a"))
        f.undo.clear()

        val result = f.useCases.unmigrate(f.model, f.index("- [>] a"))

        assertEquals(UseCaseResult.Done(), result)
        assertEquals(1, f.textLines().count { it == "- [ ] a" })
        assertEquals(0, f.undo.size)
    }

    // ---- cancel / uncancel (ACT-03) -------------------------------------------------------------------------

    @Test
    fun cancelWritesDashOnTheParentAndPendingChildrenOnly() = runBlocking {
        val f = fixture("- [ ] p", "\t- [ ] pending", "\t- [x] done", "\t- [>] moved", "- [ ] next")
        f.useCases.cancel(f.model, f.index("- [ ] p"))

        assertEquals(
            journal("- [-] p", "\t- [-] pending", "\t- [x] done", "\t- [>] moved", "- [ ] next"),
            f.textLines(),
        )
        assertEquals(UndoKind.CANCELLED, f.undo.peek()!!.kind)
        assertEquals(1, f.undo.size)
    }

    @Test
    fun cancelOfAChildlessTaskChangesOneCharacterOfOneLine() = runBlocking {
        val f = fixture("- [ ] a", "- [ ] b")
        val before = f.bytes()
        f.useCases.cancel(f.model, f.index("- [ ] a"))

        val after = f.bytes()
        assertEquals(before.size, after.size)
        assertEquals(1, before.indices.count { before[it] != after[it] })
        assertEquals(1, changedLines(before, after))
    }

    @Test
    fun cancelNeverWritesSlash() = runBlocking {
        val f = fixture("- [ ] a")
        f.useCases.cancel(f.model, f.index("- [ ] a"))

        assertTrue(f.textLines().contains("- [-] a"))
        assertTrue(!f.text().contains("[/]"))
    }

    @Test
    fun uncancelAcceptsDashAndSlashWritesPendingAndPushesNothing() = runBlocking {
        for (state in listOf("-", "/")) {
            val f = fixture("- [$state] a", "\t- [-] child")
            val result = f.useCases.uncancel(f.model, f.index("- [$state] a"))

            assertEquals(UseCaseResult.Done(), result)
            assertEquals(journal("- [ ] a", "\t- [-] child"), f.textLines())
            assertEquals(0, f.undo.size)
        }
    }

    @Test
    fun cancelOfATaskWithEmptyTextStillWorks() = runBlocking {
        val f = fixture("- [ ]")
        val before = f.bytes()
        val result = f.useCases.cancel(f.model, f.index("- [ ]"))

        assertTrue("was $result", result is UseCaseResult.Done)
        assertEquals(journal("- [-]"), f.textLines())
        assertEquals(1, changedLines(before, f.bytes()))
    }

    // ---- delete ---------------------------------------------------------------------------------------------

    @Test
    fun deleteRemovesTheEntryAndItsChildrenAndPushesDeleted() = runBlocking {
        val f = fixture("- [ ] a", "\t- [ ] child", "- [ ] b")
        val result = f.useCases.delete(f.model, f.index("- [ ] a"))

        assertEquals(UseCaseResult.Done(offerUndo = UndoKind.DELETED), result)
        assertEquals(journal("- [ ] b"), f.textLines())
        assertEquals(UndoKind.DELETED, f.undo.peek()!!.kind)
    }

    // ---- stale tap (T-04-10) --------------------------------------------------------------------------------

    @Test
    fun anExternalRewriteOfTheTargetBetweenRenderAndTapWarnsAndWritesNothing() = runBlocking {
        val f = fixture("- [ ] a", "- [ ] b")
        val rendered = f.model
        val index = f.index("- [ ] a")
        f.externalRewrite(journal("- [ ] a cambiada", "- [ ] b"))
        val before = f.bytes()

        val result = f.useCases.toggleDone(rendered, index)

        assertTrue("was $result", result is UseCaseResult.Warn)
        assertArrayEquals(before, f.bytes())
        assertEquals(0, f.undo.size)
    }
}
