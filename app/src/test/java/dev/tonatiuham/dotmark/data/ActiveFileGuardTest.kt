package dev.tonatiuham.dotmark.data

import dev.tonatiuham.dotmark.core.action.ActionKind
import dev.tonatiuham.dotmark.core.action.Actions
import dev.tonatiuham.dotmark.core.action.AttemptedAction
import dev.tonatiuham.dotmark.core.action.DiscardReason
import dev.tonatiuham.dotmark.core.action.EditAction
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.parse.LosslessCodec
import dev.tonatiuham.dotmark.core.model.ParseResult
import dev.tonatiuham.dotmark.core.writer.FixEdits
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDate

/**
 * Review CR-01: every write carries the file it was planned on, and the repository refuses it, before reading or writing
 * anything, when that file is no longer the active one. The refusal is the discard of spec 04 section 3.5 ("No se aplicó
 * el cambio", the target "Ya no existe"). The second file is a byte copy of the first with the same name in another folder,
 * so every anchor of the first file would also be found in it. Synthetic text only.
 */
class ActiveFileGuardTest {
    @get:Rule val folder = TemporaryFolder()

    private val day = LocalDate.of(2026, 12, 1)
    private val text = "# 2026\n\n## 01.Dic.Mar\n- [ ] uno\n- [ ] dos\n"

    private lateinit var first: Path
    private lateinit var copy: Path
    private lateinit var repo: FileRepository

    private fun open() = runBlocking {
        first = folder.newFolder("trabajo").toPath().resolve("bujo.md").also { Files.write(it, text.toByteArray(Charsets.UTF_8)) }
        copy = folder.newFolder("respaldo").toPath().resolve("bujo.md").also { Files.write(it, text.toByteArray(Charsets.UTF_8)) }
        repo = testRepository()
        repo.setActiveFile(first.toString())
    }

    private fun model(): JournalModel = (repo.state.value as RepositoryState.Loaded).model

    private fun index(model: JournalModel, line: String) = model.document.lines.indexOfFirst { it.text == line }

    private fun assertBothUntouched(firstBefore: ByteArray, copyBefore: ByteArray) {
        assertArrayEquals("the first file is byte-identical", firstBefore, Files.readAllBytes(first))
        assertArrayEquals("the active copy is byte-identical", copyBefore, Files.readAllBytes(copy))
    }

    @Test
    fun aLineActionPlannedOnThePreviousFileIsDiscardedAndWritesNeitherFile() = runBlocking {
        open()
        val planned = model()
        val action = Actions.tapCircle(planned, index(planned, "- [ ] uno"))
        repo.setActiveFile(copy.toString())
        val firstBefore = Files.readAllBytes(first)
        val copyBefore = Files.readAllBytes(copy)
        val discarded = async(start = CoroutineStart.UNDISPATCHED) { repo.events.first { it is RepositoryEvent.ActionDiscarded } }

        val outcome = repo.write(action, planned)

        assertTrue("expected Discarded but was $outcome", outcome is WriteOutcome.Discarded)
        val info = (outcome as WriteOutcome.Discarded).info
        assertEquals(ActionKind.TOGGLE_DONE, info.attempted.kind)
        assertEquals("it was anchored on this line", listOf("- [ ] uno"), info.lineBefore)
        assertEquals("the target is not in the active file", null, info.lineNow)
        assertEquals(DiscardReason.TARGET_GONE, info.reason)
        assertEquals(RepositoryEvent.ActionDiscarded(info), discarded.await())
        assertBothUntouched(firstBefore, copyBefore)
    }

    @Test
    fun aNewEntryPlannedOnThePreviousFileIsDiscardedAndWritesNeitherFile() = runBlocking {
        open()
        repo.setActiveFile(copy.toString())
        val firstBefore = Files.readAllBytes(first)
        val copyBefore = Files.readAllBytes(copy)

        val outcome = repo.write(Actions.createEntry(day, NewEntryKind.TASK, "nueva", emptyList()), first.toString())

        assertTrue("expected Discarded but was $outcome", outcome is WriteOutcome.Discarded)
        assertBothUntouched(firstBefore, copyBefore)
    }

    @Test
    fun anUndoPlannedOnThePreviousFileIsDiscardedAndWritesNeitherFile() = runBlocking {
        open()
        val planned = model()
        val written = repo.write(Actions.tapCircle(planned, index(planned, "- [ ] uno")), planned) as WriteOutcome.Written
        val undo = EditAction(AttemptedAction(ActionKind.UNDO, "- [ ] uno"), written.model, written.inverse)
        // The copy holds exactly what the undo expects, so without the guard the inverse would apply to it as is.
        Files.write(copy, Files.readAllBytes(first))
        repo.setActiveFile(copy.toString())
        val firstBefore = Files.readAllBytes(first)
        val copyBefore = Files.readAllBytes(copy)

        val outcome = repo.write(undo, written.model)

        assertTrue("expected Discarded but was $outcome", outcome is WriteOutcome.Discarded)
        assertBothUntouched(firstBefore, copyBefore)
    }

    @Test
    fun aCorregirTodoBatchPlannedOnThePreviousFileIsDiscardedAndWritesNeitherFile() = runBlocking {
        val malformed = "# 2026\n\n## 1.Dic.Mar\n- [ ] uno\n"
        first = folder.newFolder("trabajo").toPath().resolve("bujo.md").also { Files.write(it, malformed.toByteArray(Charsets.UTF_8)) }
        copy = folder.newFolder("respaldo").toPath().resolve("bujo.md").also { Files.write(it, malformed.toByteArray(Charsets.UTF_8)) }
        repo = testRepository()
        repo.setActiveFile(first.toString())
        val planned = model()
        val batch = FixEdits.fixAll(planned)
        assertTrue("the file has something to fix", batch.items.isNotEmpty())
        val action = Actions.fixAll(planned, batch)
        repo.setActiveFile(copy.toString())
        val firstBefore = Files.readAllBytes(first)
        val copyBefore = Files.readAllBytes(copy)

        val outcome = repo.write(action, planned)

        assertTrue("expected Discarded but was $outcome", outcome is WriteOutcome.Discarded)
        assertEquals(ActionKind.FIX_ALL, (outcome as WriteOutcome.Discarded).info.attempted.kind)
        assertBothUntouched(firstBefore, copyBefore)
    }

    @Test
    fun aModelTheRepositoryNeverHandedOutIsNeverWritten() = runBlocking {
        open()
        val foreign = JournalParser.parse((LosslessCodec.read(text.toByteArray(Charsets.UTF_8)) as ParseResult.Ok).document)
        val before = Files.readAllBytes(first)

        val outcome = repo.write(Actions.tapCircle(foreign, index(foreign, "- [ ] uno")), foreign)

        assertTrue("expected Discarded but was $outcome", outcome is WriteOutcome.Discarded)
        assertArrayEquals(before, Files.readAllBytes(first))
    }

    @Test
    fun anActionPlannedOnAFileThatIsActiveAgainIsWrittenThere() = runBlocking {
        open()
        val planned = model()
        val action = Actions.tapCircle(planned, index(planned, "- [ ] uno"))
        repo.setActiveFile(copy.toString())
        repo.setActiveFile(first.toString())
        val copyBefore = Files.readAllBytes(copy)

        val outcome = repo.write(action, planned)

        assertTrue("expected Written but was $outcome", outcome is WriteOutcome.Written)
        assertEquals("# 2026\n\n## 01.Dic.Mar\n- [x] uno\n- [ ] dos\n", String(Files.readAllBytes(first), Charsets.UTF_8))
        assertArrayEquals("the other file is byte-identical", copyBefore, Files.readAllBytes(copy))
    }
}
