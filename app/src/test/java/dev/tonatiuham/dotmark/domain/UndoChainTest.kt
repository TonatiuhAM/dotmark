package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.data.ByteDiff
import dev.tonatiuham.dotmark.data.FaultyFileOps
import dev.tonatiuham.dotmark.data.FileOps
import dev.tonatiuham.dotmark.data.NioFileOps
import dev.tonatiuham.dotmark.data.RepositoryState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.LocalDate

/** Multi-level undo over a real temp file (ARCH-02, ACT-05, D-07 to D-10). Synthetic journals only. */
class UndoChainTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val day = dayHeading(LocalDate.of(2026, 12, 2))
    private val base = listOf("# 2026", "", day, "- [ ] a", "- [ ] b", "- [ ] c")

    private fun fixture(ops: FileOps = NioFileOps()) =
        UseCaseFixture(folder, base, today = LocalDate.of(2026, 12, 2), ops = ops)

    /** Completes a, migrates b and cancels c; returns the offer of the last result. */
    private suspend fun UseCaseFixture.threeActions(): UseCaseResult {
        useCases.toggleDone(model, index("- [ ] a"))
        useCases.migrate(model, index("- [ ] b"))
        return useCases.cancel(model, index("- [ ] c"))
    }

    @Test
    fun threeUndosInReverseOrderRestoreTheOriginalBytes() = runBlocking {
        val f = fixture()
        val original = f.bytes()

        val last = f.threeActions()
        assertEquals(UseCaseResult.Done(offerUndo = UndoKind.CANCELLED), last)
        assertEquals(3, f.undo.size)

        assertEquals(UseCaseResult.Done(offerUndo = UndoKind.MIGRATED), f.useCases.undo())
        assertEquals(UseCaseResult.Done(offerUndo = UndoKind.COMPLETED), f.useCases.undo())
        assertEquals(UseCaseResult.Done(offerUndo = null), f.useCases.undo())

        assertArrayEquals(original, f.bytes())
        val diff = ByteDiff.diff(original, f.bytes())
        assertTrue(diff.removed.isEmpty() && diff.added.isEmpty())
        assertEquals(0, f.undo.size)
    }

    @Test
    fun anExternalChangeToTheCopyDiscardsOnlyThatEntry() = runBlocking {
        val f = fixture()
        f.threeActions()

        // Undo the cancel first, then an editor changes the migrated copy of b.
        assertEquals(UseCaseResult.Done(offerUndo = UndoKind.MIGRATED), f.useCases.undo())
        f.externalRewrite(f.textLines().map { if (it == "- [ ] b") "- [ ] b cambiada" else it })
        val afterExternal = f.bytes()

        val second = f.useCases.undo()

        assertTrue("was $second", second is UseCaseResult.UndoDiscarded)
        second as UseCaseResult.UndoDiscarded
        assertTrue(second.info != null)
        assertEquals(UndoKind.COMPLETED, second.next)
        assertEquals(1, f.undo.size)
        assertArrayEquals("a discarded undo writes nothing", afterExternal, f.bytes())

        val third = f.useCases.undo()

        assertEquals(UseCaseResult.Done(offerUndo = null), third)
        assertTrue(f.textLines().contains("- [ ] a"))
        assertEquals(0, f.undo.size)
    }

    @Test
    fun undoOnAnEmptyStackWritesNothing() = runBlocking {
        val f = fixture()
        val before = f.bytes()
        val fingerprintBefore = (f.repository.state.value as RepositoryState.Loaded).fingerprint

        val result = f.useCases.undo()

        assertEquals(UseCaseResult.Done(), result)
        assertArrayEquals(before, f.bytes())
        assertEquals(fingerprintBefore, (f.repository.state.value as RepositoryState.Loaded).fingerprint)
    }

    @Test
    fun aFailedUndoPutsTheEntryBackAndALaterUndoStillWorks() = runBlocking {
        val faulty = FaultyFileOps()
        val f = fixture(ops = faulty)
        val original = f.bytes()
        f.useCases.toggleDone(f.model, f.index("- [ ] a"))
        val completed = f.bytes()
        faulty.failAt = FaultyFileOps.FailPoint.REPLACE

        val failed = f.useCases.undo()

        assertEquals(UseCaseResult.RolledBack("Failed"), failed)
        assertEquals(1, f.undo.size)
        assertEquals(UndoKind.COMPLETED, f.undo.peek()!!.kind)
        assertArrayEquals(completed, f.bytes())

        faulty.failAt = null
        assertEquals(UseCaseResult.Done(offerUndo = null), f.useCases.undo())
        assertArrayEquals(original, f.bytes())
    }

    @Test
    fun anUndoThatCannotWriteBecauseTheFileIsGoneKeepsTheEntry() = runBlocking {
        val f = fixture()
        f.useCases.toggleDone(f.model, f.index("- [ ] a"))
        assertTrue(f.file.delete())

        val result = f.useCases.undo()

        assertEquals(UseCaseResult.RolledBack("NotWritable"), result)
        assertEquals(1, f.undo.size)
    }

    @Test
    fun aFailedUndoDoesNotPushItsEntryBackAfterTheStackWasCleared() = runBlocking {
        val faulty = FaultyFileOps()
        val f = fixture(ops = faulty)
        f.useCases.toggleDone(f.model, f.index("- [ ] a"))
        // The file switch clears the stack while the undo write is in flight, and that write then fails.
        faulty.failAt = FaultyFileOps.FailPoint.REPLACE
        faulty.beforeReplace = { _, _ -> f.undo.clear() }

        val result = f.useCases.undo()

        assertEquals(UseCaseResult.RolledBack("Failed"), result)
        assertEquals(0, f.undo.size)
    }

    @Test
    fun anEntryIsNeverAppliedTwice() = runBlocking {
        val f = fixture()
        val original = f.bytes()
        f.useCases.toggleDone(f.model, f.index("- [ ] a"))

        assertEquals(UseCaseResult.Done(), f.useCases.undo())
        assertEquals(UseCaseResult.Done(), f.useCases.undo())

        assertArrayEquals(original, f.bytes())
        assertEquals(0, f.undo.size)
    }

    @Test
    fun twoCancelsPushTwoEntriesAndUndoRestoresTheExactBytes() = runBlocking {
        val f = fixture()
        val original = f.bytes()
        f.useCases.cancel(f.model, f.index("- [ ] a"))
        f.useCases.cancel(f.model, f.index("- [ ] c"))
        assertEquals(2, f.undo.size)
        assertEquals(listOf("# 2026", "", day, "- [-] a", "- [ ] b", "- [-] c"), f.textLines())

        assertEquals(UseCaseResult.Done(offerUndo = UndoKind.CANCELLED), f.useCases.undo())
        assertEquals(UseCaseResult.Done(offerUndo = null), f.useCases.undo())

        assertArrayEquals(original, f.bytes())
    }

    @Test
    fun deleteIsUndoneToTheExactBytes() = runBlocking {
        val f = fixture()
        val original = f.bytes()
        f.useCases.delete(f.model, f.index("- [ ] b"))

        assertEquals(UseCaseResult.Done(offerUndo = null), f.useCases.undo())

        assertArrayEquals(original, f.bytes())
    }

    @Test
    fun entriesSurviveActionsThatPushNothing() = runBlocking {
        val f = fixture()
        f.useCases.toggleDone(f.model, f.index("- [ ] a"))
        f.useCases.toggleDone(f.model, f.index("- [x] a"))
        f.useCases.toggleDone(f.model, f.index("- [ ] b"))
        f.useCases.uncancel(f.model, f.index("- [ ] c"))
        // Only undo() pops: nothing but the three actions above moved the stack (D-09).
        assertEquals(2, f.undo.size)
    }
}
