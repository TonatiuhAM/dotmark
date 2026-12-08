package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.core.action.ActionKind
import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.writer.FixBatch
import dev.tonatiuham.dotmark.data.ByteDiff
import dev.tonatiuham.dotmark.data.FaultyFileOps
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.FileOps
import dev.tonatiuham.dotmark.data.FileRepository
import dev.tonatiuham.dotmark.data.FileWatcher
import dev.tonatiuham.dotmark.data.NioFileOps
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.data.testRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.file.Path
import java.time.LocalDate

/** Edit, convert, format fixes and file switch (spec 03 sections 3.9 and 3.11, spec 08, SET-02). */
class EntryUseCasesTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 4)

    private class Harness(val fixture: UseCaseFixture, val entries: EntryUseCases)

    private fun harness(vararg lines: String, ops: FileOps = NioFileOps()): Harness {
        val fixture = UseCaseFixture(folder, listOf("# 2026", "", "## 04.Dic.Vie") + lines, today, ops)
        return Harness(fixture, EntryUseCases(fixture.repository, fixture.undo, Clock { today }))
    }

    private val Harness.model: JournalModel get() = fixture.model

    private val day = listOf("# 2026", "", "## 04.Dic.Vie")

    private fun fingerprint(h: Harness): String =
        (h.fixture.repository.state.value as RepositoryState.Loaded).fingerprint

    private fun changedLines(before: ByteArray, after: ByteArray): Int {
        val diff = ByteDiff.diff(before, after)
        return maxOf(diff.removed.size, diff.added.size)
    }

    // ---- editEntry (ACT-04) ---------------------------------------------------------------------------------

    @Test
    fun editRewritesOnlyTheEntryLineWithNewTextAndTags() = runBlocking {
        val h = harness("- [ ] antes", "- [ ] a", "- [ ] despues")
        val before = h.fixture.bytes()

        val result = h.entries.editEntry(h.model, h.fixture.index("- [ ] a"), "b", listOf("casa"))

        assertEquals(UseCaseResult.Done(), result)
        assertEquals(day + listOf("- [ ] antes", "- [ ] \$CASA: b", "- [ ] despues"), h.fixture.textLines())
        assertEquals(1, changedLines(before, h.fixture.bytes()))
        assertEquals(0, h.fixture.undo.size)
    }

    @Test
    fun savingUnchangedTextAndTagsWritesNothing() = runBlocking {
        val h = harness("- [ ] \$CASA: b")
        val before = h.fixture.bytes()
        val printBefore = fingerprint(h)

        val result = h.entries.editEntry(h.model, h.fixture.index("- [ ] \$CASA: b"), "b", listOf("casa"))

        assertEquals(UseCaseResult.Done(), result)
        assertArrayEquals(before, h.fixture.bytes())
        assertEquals(printBefore, fingerprint(h))
    }

    @Test
    fun blankEditTextIsRolledBackBeforeTheRepositoryIsTouched() = runBlocking {
        val h = harness("- [ ] a")
        val before = h.fixture.bytes()
        val printBefore = fingerprint(h)

        val result = h.entries.editEntry(h.model, h.fixture.index("- [ ] a"), "  \t ", listOf("casa"))

        assertEquals(UseCaseResult.RolledBack("EMPTY_TEXT"), result)
        assertArrayEquals(before, h.fixture.bytes())
        assertEquals(printBefore, fingerprint(h))
    }

    @Test
    fun editedTagsAreUppercaseAndUnicodeTextRoundTripsInUtf8() = runBlocking {
        val h = harness("- [ ] a")

        h.entries.editEntry(h.model, h.fixture.index("- [ ] a"), "señal ñandú café 😀", listOf("psico", "Casa"))

        assertEquals(day + "- [ ] \$PSICO: \$CASA: señal ñandú café 😀", h.fixture.textLines())
        assertTrue(h.fixture.bytes().decodeToString().contains("señal ñandú café 😀"))
    }

    @Test
    fun editingAChildKeepsItsIndentAndStateAndTouchesNothingElse() = runBlocking {
        val h = harness("- [ ] padre", "\t- [x] hija", "- [ ] otra")
        val before = h.fixture.bytes()

        h.entries.editEntry(h.model, h.fixture.index("\t- [x] hija"), "hija nueva", emptyList())

        assertEquals(day + listOf("- [ ] padre", "\t- [x] hija nueva", "- [ ] otra"), h.fixture.textLines())
        assertEquals(1, changedLines(before, h.fixture.bytes()))
    }

    @Test
    fun anEditWhoseLineChangedOutsideTheAppWarnsAndWritesNothing() = runBlocking {
        val h = harness("- [ ] a", "- [ ] b")
        val rendered = h.model
        val index = h.fixture.index("- [ ] a")
        h.fixture.externalRewrite(day + listOf("- [ ] a cambiada", "- [ ] b"))
        val before = h.fixture.bytes()

        val result = h.entries.editEntry(rendered, index, "x", emptyList())

        assertTrue("was $result", result is UseCaseResult.Warn)
        assertArrayEquals(before, h.fixture.bytes())
    }

    @Test
    fun aNoteEditWhoseLineChangedOutsideTheAppWarnsAndWritesNothing() = runBlocking {
        val h = harness("- nota", "- [ ] b")
        val rendered = h.model
        val index = h.fixture.index("- nota")
        h.fixture.externalRewrite(day + listOf("- nota cambiada", "- [ ] b"))
        val before = h.fixture.bytes()

        val result = h.entries.editEntry(rendered, index, "x", emptyList())

        assertTrue("was $result", result is UseCaseResult.Warn)
        assertArrayEquals(before, h.fixture.bytes())
    }

    // ---- convertNoteToTask (NOTE-02) ------------------------------------------------------------------------

    @Test
    fun convertInsertsTheCheckboxAfterTheBulletAndNothingElse() = runBlocking {
        val h = harness("- [ ] antes", "- \$X: nota", "- [ ] despues")
        val before = h.fixture.bytes()

        val result = h.entries.convertNoteToTask(h.model, h.fixture.index("- \$X: nota"))

        assertEquals(UseCaseResult.Done(), result)
        assertEquals(day + listOf("- [ ] antes", "- [ ] \$X: nota", "- [ ] despues"), h.fixture.textLines())
        assertEquals(1, changedLines(before, h.fixture.bytes()))
        assertEquals(0, h.fixture.undo.size)
    }

    @Test
    fun convertKeepsTheNotesDayAndItsExactTextBytes() = runBlocking {
        val h = harness("- ñandú \$a: ==x== 😀")
        val before = h.fixture.bytes()

        h.entries.convertNoteToTask(h.model, h.fixture.index("- ñandú \$a: ==x== 😀"))

        assertEquals(day + "- [ ] ñandú \$a: ==x== 😀", h.fixture.textLines())
        // The same heading still owns the line: nothing moved, one line changed.
        assertEquals(1, changedLines(before, h.fixture.bytes()))
    }

    @Test
    fun convertOfANoteRewrittenOutsideTheAppWarnsAndWritesNothing() = runBlocking {
        val h = harness("- nota")
        val rendered = h.model
        val index = h.fixture.index("- nota")
        h.fixture.externalRewrite(day + "- nota reescrita")
        val before = h.fixture.bytes()

        val result = h.entries.convertNoteToTask(rendered, index)

        assertTrue("was $result", result is UseCaseResult.Warn)
        assertArrayEquals(before, h.fixture.bytes())
    }

    // ---- format fixes (spec 03 section 3.9) -----------------------------------------------------------------

    private fun malformedHeadingHarness(heading: String): Harness {
        val fixture = UseCaseFixture(folder, listOf("# 2026", "", heading, "- [ ] a"), today)
        return Harness(fixture, EntryUseCases(fixture.repository, fixture.undo, Clock { today }))
    }

    @Test
    fun headingPreviewShowsTheCurrentAndTheCorrectedHeadingWithoutWriting() = runBlocking {
        val h = malformedHeadingHarness("## 1.dic.mar")
        val before = h.fixture.bytes()

        val preview = h.entries.fixHeadingPreview(h.model, h.fixture.index("## 1.dic.mar"))

        assertEquals(HeadingFixPreview.Ready(current = "## 1.dic.mar", preview = "## 01.Dic.Mar"), preview)
        assertArrayEquals(before, h.fixture.bytes())
        assertEquals(0, h.fixture.undo.size)
    }

    @Test
    fun anUnfixableHeadingHasNoPreviewAndNoFix() = runBlocking {
        val h = malformedHeadingHarness("## 1.Oc.Mar")
        val index = h.fixture.index("## 1.Oc.Mar")
        val before = h.fixture.bytes()

        val preview = h.entries.fixHeadingPreview(h.model, index)
        val fix = h.entries.fixHeading(h.model, index)

        assertTrue("was $preview", preview is HeadingFixPreview.CannotFix)
        assertEquals(UseCaseResult.RolledBack("Rejected"), fix)
        assertArrayEquals(before, h.fixture.bytes())
    }

    @Test
    fun fixHeadingWritesTheExactPreviewAndPushesNoUndo() = runBlocking {
        val h = malformedHeadingHarness("## 1.dic.mar")
        val index = h.fixture.index("## 1.dic.mar")
        val before = h.fixture.bytes()
        val preview = (h.entries.fixHeadingPreview(h.model, index) as HeadingFixPreview.Ready).preview

        val result = h.entries.fixHeading(h.model, index)

        assertEquals(UseCaseResult.Done(), result)
        assertEquals(listOf("# 2026", "", preview, "- [ ] a"), h.fixture.textLines())
        assertEquals(1, changedLines(before, h.fixture.bytes()))
        assertEquals(0, h.fixture.undo.size)
    }

    @Test
    fun hoistMalformedRemovesTheInvalidIndentAndPushesNoUndo() = runBlocking {
        val h = harness("- [ ] a", " - [ ] torcida", "- [ ] b")
        val before = h.fixture.bytes()

        val result = h.entries.hoistMalformed(h.model, h.fixture.index(" - [ ] torcida"))

        assertEquals(UseCaseResult.Done(), result)
        assertEquals(day + listOf("- [ ] a", "- [ ] torcida", "- [ ] b"), h.fixture.textLines())
        assertEquals(1, changedLines(before, h.fixture.bytes()))
        assertEquals(0, h.fixture.undo.size)
    }

    @Test
    fun childOfPreviousUsesTheDominantUnitAndPushesNoUndo() = runBlocking {
        val h = harness("- [ ] uno", "    - [ ] hija", "- [ ] dos", "  - [ ] torcida")
        val before = h.fixture.bytes()

        val result = h.entries.childOfPrevious(h.model, h.fixture.index("  - [ ] torcida"))

        assertEquals(UseCaseResult.Done(), result)
        assertEquals(day + listOf("- [ ] uno", "    - [ ] hija", "- [ ] dos", "    - [ ] torcida"), h.fixture.textLines())
        assertEquals(1, changedLines(before, h.fixture.bytes()))
        assertEquals(0, h.fixture.undo.size)
    }

    @Test
    fun childOfPreviousIsRefusedWhenNoEntryPrecedesInTheDay() = runBlocking {
        val h = harness(" - [ ] torcida", "- [ ] b")
        val index = h.fixture.index(" - [ ] torcida")
        val before = h.fixture.bytes()

        val result = h.entries.childOfPrevious(h.model, index)

        assertEquals(UseCaseResult.RolledBack("Rejected"), result)
        assertArrayEquals(before, h.fixture.bytes())
    }

    @Test
    fun canMakeChildOfPreviousFollowsThePrecedingEntryInTheDay() = runBlocking {
        val first = harness(" - [ ] torcida", "- [ ] b")
        assertFalse(first.entries.canMakeChildOfPrevious(first.model, first.fixture.index(" - [ ] torcida")))

        val second = harness("- [ ] a", " - [ ] torcida")
        val before = second.fixture.bytes()
        assertTrue(second.entries.canMakeChildOfPrevious(second.model, second.fixture.index(" - [ ] torcida")))
        // Pure: asking never writes.
        assertArrayEquals(before, second.fixture.bytes())
    }

    @Test
    fun aFixOnALineThatChangedOutsideTheAppWarnsAndWritesNothing() = runBlocking {
        val h = harness("- [ ] a", " - [ ] torcida")
        val rendered = h.model
        val index = h.fixture.index(" - [ ] torcida")
        h.fixture.externalRewrite(day + listOf("- [ ] a", " - [ ] torcida cambiada"))
        val before = h.fixture.bytes()

        val result = h.entries.childOfPrevious(rendered, index)

        assertTrue("was $result", result is UseCaseResult.Warn)
        assertArrayEquals(before, h.fixture.bytes())
    }

    // ---- "Corregir todo" (C-03, ADR-210) --------------------------------------------------------------------

    private val fixAllLines = listOf(
        "# 2026", "", "## 04.Dic.Vie",
        "- [ ] uno", "    - [ ] hija", "- [ ] dos", "  - [ ] torcida",
        "## 1.dic.mar", " - [ ] huerfana",
        "## 1.Oc.Mar",
    )

    private fun fixAllHarness(lines: List<String> = fixAllLines): Harness {
        val fixture = UseCaseFixture(folder, lines, today)
        return Harness(fixture, EntryUseCases(fixture.repository, fixture.undo, Clock { today }))
    }

    @Test
    fun fixAllWritesExactlyTheThreeCorrectedLinesAndPushesNoUndo() = runBlocking {
        val h = fixAllHarness()
        val before = h.fixture.bytes()
        val batch = h.entries.fixAllPreview(h.model)

        val result = h.entries.fixAll(h.model, batch)

        assertEquals(UseCaseResult.Done(), result)
        assertEquals(
            listOf(
                "# 2026", "", "## 04.Dic.Vie",
                "- [ ] uno", "    - [ ] hija", "- [ ] dos", "    - [ ] torcida",
                "## 01.Dic.Mar", "- [ ] huerfana",
                "## 1.Oc.Mar",
            ),
            h.fixture.textLines(),
        )
        assertEquals(3, changedLines(before, h.fixture.bytes()))
        assertEquals(0, h.fixture.undo.size)
    }

    @Test
    fun fixAllWithAnEmptyBatchHasNothingToWriteAndIsNotAFailure() = runBlocking {
        // Review IN-05: the use case is public, so it keeps its own guard (Actions.fixAll requires a batch with items and
        // would throw), but an empty batch is "nothing to fix", not "No se pudo guardar el cambio".
        val h = fixAllHarness()
        val before = h.fixture.bytes()

        val result = h.entries.fixAll(h.model, FixBatch(emptyList(), Edit.NONE))

        assertEquals(UseCaseResult.Done(), result)
        assertArrayEquals(before, h.fixture.bytes())
        assertEquals(0, h.fixture.undo.size)
    }

    @Test
    fun fixAllPreviewListsTheFixableLinesAndWritesNothing() = runBlocking {
        val h = fixAllHarness()
        val before = h.fixture.bytes()

        val batch = h.entries.fixAllPreview(h.model)

        assertEquals(3, batch.items.size)
        assertArrayEquals(before, h.fixture.bytes())
        assertEquals(0, h.fixture.undo.size)
    }

    @Test
    fun fixAllAfterAnOutsideChangeOnABatchLineWarnsWithTheFixAllActionAndLeavesTheOutsideBytes() = runBlocking {
        val h = fixAllHarness()
        val rendered = h.model
        val batch = h.entries.fixAllPreview(rendered)
        h.fixture.externalRewrite(fixAllLines.map { if (it == " - [ ] huerfana") " - [ ] huerfana cambiada" else it })
        val before = h.fixture.bytes()

        val result = h.entries.fixAll(rendered, batch)

        assertTrue("was $result", result is UseCaseResult.Warn)
        assertEquals(
            ActionKind.FIX_ALL,
            (result as UseCaseResult.Warn).info.attempted.kind,
        )
        assertArrayEquals(before, h.fixture.bytes())
        assertEquals(0, h.fixture.undo.size)
    }

    @Test
    fun aFileWithOnlyAnUnfixableHeadingHasNoFixAllItems() = runBlocking {
        val h = fixAllHarness(listOf("# 2026", "", "## 1.Oc.Mar", "- [ ] a"))

        assertTrue(h.entries.fixAllPreview(h.model).items.isEmpty())
    }

    // ---- switchFile (SET-02) --------------------------------------------------------------------------------

    private class TwoFiles(val a: File, val b: File, val repository: FileRepository, val watcher: FakeFileWatcher) {
        val undo = UndoStack()
        val tasks = TaskUseCases(repository, undo, Clock { LocalDate.of(2026, 12, 4) })
        val entries = EntryUseCases(repository, undo, Clock { LocalDate.of(2026, 12, 4) })
        val model: JournalModel get() = (repository.state.value as RepositoryState.Loaded).model
        val activePath: String? get() = (repository.state.value as? RepositoryState.Loaded)?.path
    }

    private fun twoFiles(watcher: FileWatcher? = null): TwoFiles {
        val dir = folder.newFolder()
        val a = File(dir, "a.md")
        val b = File(dir, "b.md")
        val journal = listOf("# 2026", "", "## 04.Dic.Vie", "- [ ] uno", "- [ ] dos").joinToString("\n", postfix = "\n")
        a.writeText(journal)
        b.writeText(journal)
        val fake = FakeFileWatcher()
        val repository = testRepository(watcher = watcher ?: fake)
        return TwoFiles(a, b, repository, fake).also {
            runBlocking {
                repository.setActiveFile(a.absolutePath)
                repository.startObserving()
            }
        }
    }

    private suspend fun TwoFiles.completeBoth() {
        tasks.toggleDone(model, model.document.lines.indexOfFirst { it.text == "- [ ] uno" })
        tasks.toggleDone(model, model.document.lines.indexOfFirst { it.text == "- [ ] dos" })
    }

    @Test
    fun switchingToAnotherFileEmptiesTheStackAndMovesTheRepositoryAndTheWatcher() = runBlocking {
        val t = twoFiles()
        t.completeBoth()
        assertEquals(2, t.undo.size)

        val result = t.entries.switchFile(t.b.absolutePath)

        assertEquals(UseCaseResult.Done(), result)
        assertEquals(0, t.undo.size)
        assertEquals(t.b.absolutePath, t.activePath)
        assertEquals("b.md", t.watcher.starts.last().fileName)
    }

    @Test
    fun switchingToAPathThatDoesNotExistChangesNothing() = runBlocking {
        val t = twoFiles()
        t.completeBoth()
        val missing = File(t.a.parentFile, "no-existe.md")
        val printBefore = (t.repository.state.value as RepositoryState.Loaded).fingerprint

        val result = t.entries.switchFile(missing.absolutePath)

        assertEquals(UseCaseResult.RolledBack(EntryUseCases.FILE_NOT_FOUND), result)
        assertEquals("the undo stack stays", 2, t.undo.size)
        assertEquals(t.a.absolutePath, t.activePath)
        assertEquals(printBefore, (t.repository.state.value as RepositoryState.Loaded).fingerprint)
        assertEquals("the missing path is not in the recents", listOf(t.a.absolutePath), t.repository.recentFiles.value.map { it.path })
    }

    @Test
    fun switchingToTheActiveFileDoesNothing() = runBlocking {
        val t = twoFiles()
        t.completeBoth()
        val startsBefore = t.watcher.starts.size
        val printBefore = (t.repository.state.value as RepositoryState.Loaded).fingerprint

        val result = t.entries.switchFile(t.a.absolutePath)

        assertEquals(UseCaseResult.Done(), result)
        assertEquals(2, t.undo.size)
        assertEquals(startsBefore, t.watcher.starts.size)
        assertEquals(printBefore, (t.repository.state.value as RepositoryState.Loaded).fingerprint)
        assertEquals(t.a.absolutePath, t.activePath)
    }

    @Test
    fun theStackIsAlreadyEmptyWhenTheRepositoryMovesToTheNewFile() = runBlocking {
        val dir = folder.newFolder()
        val a = File(dir, "a.md").apply { writeText("# 2026\n\n## 04.Dic.Vie\n- [ ] uno\n") }
        val b = File(dir, "b.md").apply { writeText("# 2026\n\n## 04.Dic.Vie\n- [ ] otro\n") }
        val undo = UndoStack()
        val sizeWhenWatcherMoved = ArrayList<Int>()
        val watcher = object : FileWatcher {
            override fun start(directory: Path, fileName: String, onEvent: (name: String?) -> Unit) {
                sizeWhenWatcherMoved += undo.size
            }

            override fun stop() = Unit
        }
        val repository = testRepository(watcher = watcher)
        repository.setActiveFile(a.absolutePath)
        repository.startObserving()
        val tasks = TaskUseCases(repository, undo, Clock { today })
        val model = (repository.state.value as RepositoryState.Loaded).model
        tasks.toggleDone(model, model.document.lines.indexOfFirst { it.text == "- [ ] uno" })
        assertEquals(1, undo.size)
        sizeWhenWatcherMoved.clear()

        EntryUseCases(repository, undo, Clock { today }).switchFile(b.absolutePath)

        // The restart of the watcher happens inside setActiveFile; the stack must already be empty by then.
        assertEquals(listOf(0), sizeWhenWatcherMoved)
        assertEquals(0, undo.size)
    }

    @Test
    fun aWriteThatCompletesAfterTheStackWasClearedDoesNotPushItsEntry() = runBlocking {
        val faulty = FaultyFileOps()
        val h = harness("- [ ] a", ops = faulty)
        // The switch clears the stack while the write is in flight (between its re-read and its rename).
        faulty.beforeReplace = { _, _ -> h.fixture.undo.clear() }
        val tasks = TaskUseCases(h.fixture.repository, h.fixture.undo, Clock { today })

        val result = tasks.toggleDone(h.model, h.fixture.index("- [ ] a"))

        assertEquals(day + "- [x] a", h.fixture.textLines())
        assertTrue("was $result", result is UseCaseResult.Done)
        assertEquals(0, h.fixture.undo.size)
    }
}
