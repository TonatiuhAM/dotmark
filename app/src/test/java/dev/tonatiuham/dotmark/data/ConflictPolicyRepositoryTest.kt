package dev.tonatiuham.dotmark.data

import dev.tonatiuham.dotmark.core.action.ActionKind
import dev.tonatiuham.dotmark.core.action.Actions
import dev.tonatiuham.dotmark.core.action.AttemptedAction
import dev.tonatiuham.dotmark.core.action.DiscardReason
import dev.tonatiuham.dotmark.core.action.EditAction
import dev.tonatiuham.dotmark.core.dates.SpanishDates
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.nio.file.Files
import java.time.LocalDate

class ConflictPolicyRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun createEntryWrittenThroughPipeline() = runBlocking {
        val dir = folder.root.toPath()
        val file = dir.resolve("bujo.md")
        val heading = SpanishDates.formatDayHeading(LocalDate.of(2026, 12, 1))
        Files.write(file, "# 2026\n\n$heading\n- [ ] a\n".toByteArray(Charsets.UTF_8))
        val repo = testRepository()

        repo.setActiveFile(file.toString())
        assertTrue(repo.state.value is RepositoryState.Loaded)

        val written = async(start = CoroutineStart.UNDISPATCHED) {
            repo.events.first { it is RepositoryEvent.Written }
        }
        val outcome = repo.write(Actions.createEntry(LocalDate.of(2026, 12, 1), NewEntryKind.TASK, "b", emptyList()), file.toString())

        assertTrue(outcome is WriteOutcome.Written)
        val bytes = Files.readAllBytes(file)
        assertEquals("# 2026\n\n$heading\n- [ ] a\n- [ ] b\n", String(bytes, Charsets.UTF_8))
        assertEquals(listOf("bujo.md"), NioFileOps().list(dir))
        val state = repo.state.value as RepositoryState.Loaded
        assertEquals(Fingerprint.of(bytes), state.fingerprint)
        assertEquals(Fingerprint.of(bytes), (outcome as WriteOutcome.Written).fingerprint)
        val event = withTimeout(2_000) { written.await() } as RepositoryEvent.Written
        assertEquals(Fingerprint.of(bytes), event.fingerprint)
    }

    private fun heading(): String = SpanishDates.formatDayHeading(LocalDate.of(2026, 12, 1))

    private fun loadedModel(repo: FileRepository) = (repo.state.value as RepositoryState.Loaded).model

    private fun indexOfLine(repo: FileRepository, text: String): Int =
        loadedModel(repo).document.lines.indexOfFirst { it.text == text }.also { assertTrue("line $text", it >= 0) }

    private fun utf8(text: String) = text.toByteArray(Charsets.UTF_8)

    @Test
    fun lineActionRetriedAfterExternalShift() = runBlocking {
        val dir = folder.root.toPath()
        val file = dir.resolve("bujo.md")
        Files.write(file, utf8("# 2026\n\n${heading()}\n- [ ] a\n- [ ] b\n"))
        val repo = testRepository()
        repo.setActiveFile(file.toString())
        val planned = loadedModel(repo)
        val action = Actions.tapCircle(planned, indexOfLine(repo, "- [ ] b"))

        // An external editor inserts a line above the target; the repository is not told (no refresh).
        Files.write(file, utf8("# 2026\n\n${heading()}\n- nota externa\n- [ ] a\n- [ ] b\n"))

        val outcome = repo.write(action, planned)

        assertTrue(outcome is WriteOutcome.Written)
        val bytes = Files.readAllBytes(file)
        assertEquals(
            "# 2026\n\n${heading()}\n- nota externa\n- [ ] a\n- [x] b\n",
            String(bytes, Charsets.UTF_8),
        )
        val state = repo.state.value as RepositoryState.Loaded
        assertEquals(Fingerprint.of(bytes), state.fingerprint)
        assertEquals(listOf("bujo.md"), NioFileOps().list(dir))
    }

    @Test
    fun changedLineDiscardedNothingWritten() = runBlocking {
        val dir = folder.root.toPath()
        val file = dir.resolve("bujo.md")
        Files.write(file, utf8("# 2026\n\n${heading()}\n- [ ] a\n- [ ] b\n"))
        val repo = testRepository()
        repo.setActiveFile(file.toString())
        val planned = loadedModel(repo)
        val action = Actions.tapCircle(planned, indexOfLine(repo, "- [ ] b"))

        val external = utf8("# 2026\n\n${heading()}\n- [ ] a\n- [ ] b cambiado fuera\n")
        Files.write(file, external)
        val discarded = async(start = CoroutineStart.UNDISPATCHED) {
            repo.events.first { it is RepositoryEvent.ActionDiscarded }
        }

        val outcome = repo.write(action, planned)

        assertTrue(outcome is WriteOutcome.Discarded)
        val info = (outcome as WriteOutcome.Discarded).info
        assertEquals(ActionKind.TOGGLE_DONE, info.attempted.kind)
        assertEquals(listOf("- [ ] b"), info.lineBefore)
        assertEquals(listOf("- [ ] b cambiado fuera"), info.lineNow)
        assertEquals(String(external, Charsets.UTF_8), String(Files.readAllBytes(file), Charsets.UTF_8))
        assertEquals(listOf("bujo.md"), NioFileOps().list(dir))
        val state = repo.state.value as RepositoryState.Loaded
        assertEquals(Fingerprint.of(external), state.fingerprint)
        val event = withTimeout(2_000) { discarded.await() } as RepositoryEvent.ActionDiscarded
        assertEquals(info, event.info)
    }

    @Test
    fun insertionRetriedAfterExternalChange() = runBlocking {
        val file = folder.root.toPath().resolve("bujo.md")
        Files.write(file, utf8("# 2026\n\n${heading()}\n- [ ] a\n"))
        val repo = testRepository()
        repo.setActiveFile(file.toString())

        Files.write(file, utf8("# 2026\n\n${heading()}\n- [ ] a\n- [ ] externa\n"))
        val outcome = repo.write(Actions.createEntry(LocalDate.of(2026, 12, 1), NewEntryKind.TASK, "b", emptyList()), file.toString())

        assertTrue(outcome is WriteOutcome.Written)
        assertEquals(
            "# 2026\n\n${heading()}\n- [ ] a\n- [ ] externa\n- [ ] b\n",
            String(Files.readAllBytes(file), Charsets.UTF_8),
        )
    }

    @Test
    fun dragBlockChangedDiscarded() = runBlocking {
        val dir = folder.root.toPath()
        val file = dir.resolve("bujo.md")
        Files.write(file, utf8("# 2026\n\n${heading()}\n- [ ] p\n\t- [ ] c\n"))
        val repo = testRepository()
        repo.setActiveFile(file.toString())
        val planned = loadedModel(repo)
        val action = Actions.tapCircle(planned, indexOfLine(repo, "- [ ] p"))

        val external = utf8("# 2026\n\n${heading()}\n- [ ] p\n\t- [ ] c\n\t- [ ] c2\n")
        Files.write(file, external)
        val outcome = repo.write(action, planned)

        assertTrue(outcome is WriteOutcome.Discarded)
        assertEquals(DiscardReason.BLOCK_CHANGED, (outcome as WriteOutcome.Discarded).info.reason)
        assertEquals(String(external, Charsets.UTF_8), String(Files.readAllBytes(file), Charsets.UTF_8))
        assertEquals(listOf("bujo.md"), NioFileOps().list(dir))
        assertEquals(Fingerprint.of(external), (repo.state.value as RepositoryState.Loaded).fingerprint)
    }

    @Test
    fun ioFailureLeavesOriginal() = runBlocking {
        val dir = folder.root.toPath()
        val file = dir.resolve("bujo.md")
        val original = utf8("# 2026\n\n${heading()}\n- [ ] a\n")
        Files.write(file, original)
        val ops = FaultyFileOps()
        val repo = testRepository(ops = ops)
        repo.setActiveFile(file.toString())
        val before = repo.state.value as RepositoryState.Loaded
        ops.failAt = FaultyFileOps.FailPoint.REPLACE

        val outcome = repo.write(Actions.createEntry(LocalDate.of(2026, 12, 1), NewEntryKind.TASK, "b", emptyList()), file.toString())

        assertTrue(outcome is WriteOutcome.Failed)
        assertTrue((outcome as WriteOutcome.Failed).cause.endsWith("Exception"))
        assertArrayEquals(original, Files.readAllBytes(file))
        assertEquals(listOf("bujo.md"), NioFileOps().list(dir))
        assertEquals(before, repo.state.value)
    }

    @Test
    fun noChangeWritesNothing() = runBlocking {
        val dir = folder.root.toPath()
        val file = dir.resolve("bujo.md")
        val original = utf8("# 2026\n\n${heading()}\n- [ ] a\n")
        Files.write(file, original)
        val ops = FaultyFileOps()
        var writes = 0
        ops.beforeWriteNew = { writes++ }
        val repo = testRepository(ops = ops)
        repo.setActiveFile(file.toString())
        val before = repo.state.value

        val outcome = loadedModel(repo).let { planned -> repo.write(Actions.editEntry(planned, indexOfLine(repo, "- [ ] a"), "a", emptyList()), planned) }

        assertEquals(WriteOutcome.NoChange, outcome)
        assertEquals(0, writes)
        assertArrayEquals(original, Files.readAllBytes(file))
        assertEquals(listOf("bujo.md"), NioFileOps().list(dir))
        assertEquals(before, repo.state.value)
    }

    @Test
    fun undoThroughRepository() = runBlocking {
        val file = folder.root.toPath().resolve("bujo.md")
        val original = utf8("# 2026\n\n${heading()}\n- [ ] a\n")
        Files.write(file, original)
        val repo = testRepository()
        repo.setActiveFile(file.toString())
        val written = repo.write(Actions.createEntry(LocalDate.of(2026, 12, 1), NewEntryKind.TASK, "b", emptyList()), file.toString())
        assertTrue(written is WriteOutcome.Written)
        written as WriteOutcome.Written

        val undone = repo.write(EditAction(AttemptedAction(ActionKind.UNDO, null), written.model, written.inverse), written.model)

        assertTrue(undone is WriteOutcome.Written)
        assertArrayEquals(original, Files.readAllBytes(file))
    }
}
