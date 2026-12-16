package dev.tonatiuham.dotmark.widget

import dev.tonatiuham.dotmark.data.ByteDiff
import dev.tonatiuham.dotmark.data.FileOps
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.NioFileOps
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.UseCaseResult
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.WidgetSnapshot
import dev.tonatiuham.dotmark.domain.projection.WidgetTaskRef
import dev.tonatiuham.dotmark.domain.projection.WidgetTasks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.file.Path
import java.time.LocalDate

/**
 * The tick from the widget (WID-02, spec 12 §3 "marcar desde el widget", D-08, research Pattern 2): the same use case as the
 * app's circle, after re-finding the drawn line on the file as it is now, on an undo stack of its own (research A9). Every
 * case compares the bytes of a real journal in a temp folder (spec 03, spec 04 §3.5): only the ticked line changes, plus
 * its pending subtasks as the app's own tap changes them (ADR-089). Synthetic journals only, never the live journal.
 */
class WidgetTickTest {
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 2)
    private val day = dayHeading(today)

    /** A year, a blank line and today's heading, then [entries]: entry n is line n + 3 of the file. */
    private fun journal(vararg entries: String): List<String> = listOf("# 2026", "", day) + entries

    private fun bytesOf(lines: List<String>, eol: String = "\n", bom: Boolean = false): ByteArray {
        val body = lines.joinToString(eol, postfix = eol).toByteArray(Charsets.UTF_8)
        return if (bom) BOM + body else body
    }

    private fun newJournal(bytes: ByteArray): File = File(folder.newFolder(), "bujo.md").also { it.writeBytes(bytes) }

    /** A process: a new repository and container over [prefs], never started. */
    private fun process(
        prefs: InMemoryPreferencesStore = InMemoryPreferencesStore(),
        permission: PermissionChecker = PermissionChecker { true },
        ops: FileOps = NioFileOps(),
    ) = AppContainer(testRepository(ops = ops, prefs = prefs, permission = permission), prefs, permission, Clock { today })

    /** A process whose app opened [file]: the warm case, the app and the widget in one process. */
    private fun opened(
        file: File,
        prefs: InMemoryPreferencesStore = InMemoryPreferencesStore(),
        permission: PermissionChecker = PermissionChecker { true },
    ): AppContainer = process(prefs, permission).also { runBlocking { it.repository.setActiveFile(file.absolutePath) } }

    /** The reference of the [nth] widget row with [text], drawn from the container's state as the widget draws it. */
    private fun drawn(container: AppContainer, text: String, nth: Int = 0): WidgetTaskRef {
        val content = WidgetTasks.contentOf(container.repository.state.value, showNotes = true, today = today)
        assertTrue("expected the task rows, got $content", content is WidgetSnapshot.Tasks)
        return (content as WidgetSnapshot.Tasks).rows.filter { it.text == text }[nth].ref
    }

    private fun loadedModel(container: AppContainer) = (container.repository.state.value as RepositoryState.Loaded).model

    private fun indexOf(container: AppContainer, line: String): Int =
        loadedModel(container).document.lines.indexOfFirst { it.text == line }.also { check(it >= 0) { "no such line" } }

    /** The ticking keys at each render, in order. */
    private class Renders(private val container: AppContainer) {
        val seen = ArrayList<Set<String>>()

        /** When each render came, from the monotonic clock. */
        val at = ArrayList<Long>()

        fun render() {
            at += System.nanoTime()
            seen += container.widgetTicks.keys.value
        }
    }

    private fun tick(
        container: AppContainer,
        ref: WidgetTaskRef,
        renders: Renders = Renders(container),
        glyphMillis: Long = 0,
    ): WidgetTickOutcome = runBlocking { WidgetTick.run(container, ref, render = { renders.render() }, glyphMillis = glyphMillis) }

    /** Syncthing rewrites the journal while the app is closed: nothing tells the repository, the widget keeps its picture. */
    private fun rewrittenOutside(file: File, lines: List<String>): ByteArray =
        bytesOf(lines).also { file.writeBytes(it) }

    /** Only line [line] of the file differs, in place. */
    private fun assertOnlyLineChanged(before: ByteArray, after: ByteArray, vararg line: Int) {
        val diff = ByteDiff.diff(before, after)
        assertEquals("removed", line.toList(), diff.removed)
        assertEquals("added", line.toList(), diff.added)
    }

    // ---- one line, the app's bytes ----

    @Test
    fun aWidgetTickChangesOnlyItsLineFromPendingToDone() {
        val before = bytesOf(journal("- [ ] a", "- [ ] b", "- [ ] c"))
        val file = newJournal(before)
        val container = opened(file)

        val outcome = tick(container, drawn(container, "b"))

        assertEquals(WidgetTickOutcome.WRITTEN, outcome)
        assertArrayEquals(bytesOf(journal("- [ ] a", "- [x] b", "- [ ] c")), file.readBytes())
        assertOnlyLineChanged(before, file.readBytes(), 4)
    }

    @Test
    fun inACrlfFileTheLineEndingsAreKept() {
        val before = bytesOf(journal("- [ ] a", "- [ ] b"), eol = "\r\n")
        val file = newJournal(before)
        val container = opened(file)

        assertEquals(WidgetTickOutcome.WRITTEN, tick(container, drawn(container, "a")))

        assertArrayEquals(bytesOf(journal("- [x] a", "- [ ] b"), eol = "\r\n"), file.readBytes())
        assertOnlyLineChanged(before, file.readBytes(), 3)
    }

    @Test
    fun inAFileWithABomTheBomIsKept() {
        val before = bytesOf(journal("- [ ] a", "- [ ] b"), bom = true)
        val file = newJournal(before)
        val container = opened(file)

        assertEquals(WidgetTickOutcome.WRITTEN, tick(container, drawn(container, "b")))

        assertArrayEquals(bytesOf(journal("- [ ] a", "- [x] b"), bom = true), file.readBytes())
        assertOnlyLineChanged(before, file.readBytes(), 4)
    }

    @Test
    fun aParentWithPendingSubtasksIsWrittenAsTheAppsTapWritesIt() {
        val lines = journal("- [ ] p", "\t- [ ] uno", "\t- [ ] dos", "\t- [x] hecha", "- [ ] siguiente")
        val before = bytesOf(lines)
        val widgetFile = newJournal(before)
        val appFile = newJournal(before)
        val widgetSide = opened(widgetFile)
        val appSide = opened(appFile)

        val outcome = tick(widgetSide, drawn(widgetSide, "p"))
        val tapped = runBlocking { appSide.taskUseCases.toggleDone(loadedModel(appSide), indexOf(appSide, "- [ ] p")) }

        assertEquals(WidgetTickOutcome.WRITTEN, outcome)
        assertTrue("the app's tap wrote, got $tapped", tapped is UseCaseResult.Done)
        assertArrayEquals(appFile.readBytes(), widgetFile.readBytes())
        // ADR-089: the parent and its two pending subtasks; the done subtask and the next task are left as they are.
        assertOnlyLineChanged(before, widgetFile.readBytes(), 3, 4, 5)
    }

    // ---- the undo stacks (research A9) ----

    @Test
    fun aWidgetTickPushesNothingOnTheAppsUndoStack() {
        val file = newJournal(bytesOf(journal("- [ ] a")))
        val container = opened(file)

        assertEquals(WidgetTickOutcome.WRITTEN, tick(container, drawn(container, "a")))

        assertEquals(0, container.undoStack.size)
    }

    @Test
    fun afterAWidgetTickDeshacerStillUndoesTheAppsOwnLastAction() {
        val before = bytesOf(journal("- [ ] a", "- [ ] b"))
        val file = newJournal(before)
        val container = opened(file)
        runBlocking { container.taskUseCases.toggleDone(loadedModel(container), indexOf(container, "- [ ] a")) }
        val appEntry = container.undoStack.peek()

        assertEquals(WidgetTickOutcome.WRITTEN, tick(container, drawn(container, "b")))

        assertEquals(1, container.undoStack.size)
        assertSame(appEntry, container.undoStack.peek())
        // The app's "Deshacer" undoes the app's tap of a, not the widget's tick of b.
        runBlocking { container.taskUseCases.undo() }
        assertArrayEquals(bytesOf(journal("- [ ] a", "- [x] b")), file.readBytes())
        // The widget's own stack holds exactly the tick of b: undoing it leaves the file as it was and nothing more.
        val widgetUndo = runBlocking { container.widgetTaskUseCases.undo() }
        assertEquals(UseCaseResult.Done(offerUndo = null), widgetUndo)
        assertArrayEquals(before, file.readBytes())
    }

    // ---- cold process, no file, no access (Pitfall 3, T-06-10) ----

    @Test
    fun fromAColdProcessTheTickWritesTheSameBytes() {
        val prefs = InMemoryPreferencesStore()
        val file = newJournal(bytesOf(journal("- [ ] a", "- [ ] b")))
        // The widget was drawn by an earlier process; this one was created by the launcher for the tap.
        val ref = drawn(opened(file, prefs), "a")
        val cold = process(prefs)
        assertEquals(RepositoryState.Loading, cold.repository.state.value)

        val outcome = tick(cold, ref)

        assertEquals(WidgetTickOutcome.WRITTEN, outcome)
        assertArrayEquals(bytesOf(journal("- [x] a", "- [ ] b")), file.readBytes())
    }

    @Test
    fun withNoActiveFileNothingIsWritten() {
        val before = bytesOf(journal("- [ ] a"))
        val file = newJournal(before)
        val ref = drawn(opened(file), "a")
        val noFile = process(InMemoryPreferencesStore())

        val outcome = tick(noFile, ref)

        assertEquals(WidgetTickOutcome.NOT_LOADED, outcome)
        assertEquals(RepositoryState.NoFile, noFile.repository.state.value)
        assertArrayEquals(before, file.readBytes())
    }

    @Test
    fun withTheAccessRevokedNothingIsWritten() {
        val before = bytesOf(journal("- [ ] a"))
        val file = newJournal(before)
        var granted = true
        val container = opened(file, permission = PermissionChecker { granted })
        val ref = drawn(container, "a")
        granted = false

        val outcome = tick(container, ref)

        assertEquals(WidgetTickOutcome.NOT_LOADED, outcome)
        assertEquals(RepositoryState.NoPermission, container.repository.state.value)
        assertArrayEquals(before, file.readBytes())
    }

    // ---- a widget drawn before the file changed (research Pitfall 2, T-06-24, T-06-06) ----

    @Test
    fun withLinesAddedAboveTheDrawnTaskIsStillTheOneTicked() {
        val file = newJournal(bytesOf(journal("- [ ] a", "- [ ] b")))
        val container = opened(file)
        val ref = drawn(container, "b")
        val stale = rewrittenOutside(file, journal("- [ ] nueva", "- [ ] otra", "- [ ] a", "- [ ] b"))

        assertEquals(WidgetTickOutcome.WRITTEN, tick(container, ref))

        assertArrayEquals(bytesOf(journal("- [ ] nueva", "- [ ] otra", "- [ ] a", "- [x] b")), file.readBytes())
        assertOnlyLineChanged(stale, file.readBytes(), 6)
    }

    /** Drawn from [drawnLines], the [text] row is ticked after the file became [nowLines]: nothing is written. */
    private fun assertLeftAsItIs(drawnLines: List<String>, text: String, nowLines: List<String>, nth: Int = 0) {
        val file = newJournal(bytesOf(drawnLines))
        val container = opened(file)
        val ref = drawn(container, text, nth)
        val stale = rewrittenOutside(file, nowLines)
        val renders = Renders(container)

        val outcome = tick(container, ref, renders)

        assertEquals(nowLines.toString(), WidgetTickOutcome.MISSING, outcome)
        assertArrayEquals(nowLines.toString(), stale, file.readBytes())
        assertEquals(emptySet<String>(), container.widgetTicks.keys.value)
        assertEquals(listOf(setOf(ref.key), emptySet()), renders.seen)
    }

    @Test
    fun anEditedTaskIsLeftAsItIs() {
        assertLeftAsItIs(journal("- [ ] a", "- [ ] b"), "b", journal("- [ ] a", "- [ ] b editada"))
    }

    @Test
    fun aDeletedTaskIsLeftAsItIs() {
        assertLeftAsItIs(journal("- [ ] a", "- [ ] b", "- [ ] c"), "b", journal("- [ ] a", "- [ ] c"))
    }

    @Test
    fun aThirdIdenticalLineTheSameDayLeavesBothAsTheyAre() {
        val drawnLines = journal("- [ ] igual", "- [ ] otra", "- [ ] igual")
        val now = journal("- [ ] igual", "- [ ] otra", "- [ ] igual", "- [ ] igual")
        assertLeftAsItIs(drawnLines, "igual", now, nth = 0)
        assertLeftAsItIs(drawnLines, "igual", now, nth = 1)
    }

    @Test
    fun aSubtaskAddedRemovedOrTickedLeavesTheParentAsItIs() {
        val drawnLines = journal("- [ ] p", "\t- [ ] uno", "\t- [ ] dos", "- [ ] siguiente")
        assertLeftAsItIs(drawnLines, "p", journal("- [ ] p", "\t- [ ] uno", "\t- [ ] dos", "\t- [ ] tres", "- [ ] siguiente"))
        assertLeftAsItIs(drawnLines, "p", journal("- [ ] p", "\t- [ ] uno", "- [ ] siguiente"))
        assertLeftAsItIs(drawnLines, "p", journal("- [ ] p", "\t- [x] uno", "\t- [ ] dos", "- [ ] siguiente"))
    }

    @Test
    fun aTaskAlreadyTickedInTheEditorIsNotUnticked() {
        assertLeftAsItIs(journal("- [ ] a", "- [ ] b"), "b", journal("- [ ] a", "- [x] b"))
    }

    // ---- the ticking set, the renders and the glyph (D-08, UI-SPEC P-7) ----

    @Test
    fun theKeyIsTickingAtTheFirstRenderAndGoneAtTheFinalOne() {
        val file = newJournal(bytesOf(journal("- [ ] a")))
        val container = opened(file)
        val ref = drawn(container, "a")
        val renders = Renders(container)

        tick(container, ref, renders)

        assertEquals(listOf(setOf(ref.key), emptySet()), renders.seen)
        assertEquals(emptySet<String>(), container.widgetTicks.keys.value)
    }

    /** A disk that fails in a way the pipeline does not expect: the write throws, nothing reaches the file. */
    private class ThrowingWrites(private val real: FileOps = NioFileOps()) : FileOps by real {
        override fun writeNew(path: Path, bytes: ByteArray): Unit = throw IllegalStateException("the disk went away")
    }

    @Test
    fun whenTheUseCaseThrowsTheTaskStillComesBack() {
        val before = bytesOf(journal("- [ ] a"))
        val file = newJournal(before)
        val prefs = InMemoryPreferencesStore()
        val ref = drawn(opened(file, prefs), "a")
        val container = process(prefs, ops = ThrowingWrites())
        val renders = Renders(container)

        val thrown = runCatching { tick(container, ref, renders) }.exceptionOrNull()

        assertTrue("expected the failure to reach the caller, got $thrown", thrown is IllegalStateException)
        assertEquals(listOf(setOf(ref.key), emptySet()), renders.seen)
        assertEquals(emptySet<String>(), container.widgetTicks.keys.value)
        assertArrayEquals(before, file.readBytes())
    }

    @Test
    fun theDoneGlyphShowsAtLeastItsMinimumTime() {
        val file = newJournal(bytesOf(journal("- [ ] a")))
        val container = opened(file)
        val renders = Renders(container)

        tick(container, drawn(container, "a"), renders, glyphMillis = WidgetTick.DONE_GLYPH_MIN_MS)

        assertEquals(2, renders.at.size)
        val shownMillis = (renders.at[1] - renders.at[0]) / 1_000_000
        assertTrue("the glyph showed $shownMillis ms", shownMillis >= 250)
    }

    /**
     * A render returns once the widget is drawn, and the first one can be slow (a process the tap created starts the
     * repository while it draws). The glyph's time counts from when it is on the screen, not from when it was asked for.
     */
    @Test
    fun theDoneGlyphStaysItsMinimumTimeFromWhenTheFirstRenderHasDrawnIt() {
        val file = newJournal(bytesOf(journal("- [ ] a", "- [ ] b")))
        val container = opened(file)
        val starts = ArrayList<Long>()
        val ends = ArrayList<Long>()

        runBlocking {
            WidgetTick.run(container, drawn(container, "b"), glyphMillis = WidgetTick.DONE_GLYPH_MIN_MS, render = {
                starts += System.nanoTime()
                if (starts.size == 1) delay(400)
                ends += System.nanoTime()
            })
        }

        assertEquals(2, starts.size)
        val onScreenMillis = (starts[1] - ends[0]) / 1_000_000
        assertTrue("the glyph was on the screen $onScreenMillis ms", onScreenMillis >= WidgetTick.DONE_GLYPH_MIN_MS)
    }

    // ---- a widget tick and an app tap at once (T-06-08) ----

    @Test
    fun aWidgetTickAndAnAppTapTogetherBothWrite() {
        repeat(10) { round ->
            val file = newJournal(bytesOf(journal("- [ ] a", "- [ ] b", "- [ ] c")))
            val container = opened(file)
            val ref = drawn(container, "a")
            val rendered = loadedModel(container)
            val b = indexOf(container, "- [ ] b")

            runBlocking {
                coroutineScope {
                    launch(Dispatchers.Default) { WidgetTick.run(container, ref, render = {}, glyphMillis = 0) }
                    launch(Dispatchers.Default) { container.taskUseCases.toggleDone(rendered, b) }
                }
            }

            assertArrayEquals("round $round", bytesOf(journal("- [x] a", "- [x] b", "- [ ] c")), file.readBytes())
        }
    }

    private companion object {
        val BOM = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
    }
}
