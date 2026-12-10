package dev.tonatiuham.dotmark.data

import dev.tonatiuham.dotmark.core.action.ActionKind
import dev.tonatiuham.dotmark.core.action.Action
import dev.tonatiuham.dotmark.core.action.Actions
import dev.tonatiuham.dotmark.core.action.AttemptedAction
import dev.tonatiuham.dotmark.core.action.EditAction
import dev.tonatiuham.dotmark.core.action.MigrationActions
import dev.tonatiuham.dotmark.core.dates.SpanishDates
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.core.model.JournalModel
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
 * SC-02 through the repository (spec 00 section 5, spec 03 section 3.1): every action type is written to a real file
 * in a temp folder and the bytes before and after are compared line by line with [ByteDiff]. Only the lines of the
 * action may change. Ties between identical lines resolve to the earliest line of the file (see [ByteDiff]), so a
 * blank line reused by an insertion is reported at the first position that keeps the rest in order.
 */
class RepositoryDiffTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val d2 = LocalDate.of(2026, 12, 2)
    private val d1 = LocalDate.of(2026, 12, 1)
    private val d0 = LocalDate.of(2026, 11, 30)

    private fun head(date: LocalDate): String = SpanishDates.formatDayHeading(date)

    private fun text(vararg lines: String, eol: String = "\n"): String = lines.joinToString("") { it + eol }

    private fun utf8(text: String) = text.toByteArray(Charsets.UTF_8)

    private fun create(date: LocalDate, line: String) = Actions.createEntry(date, NewEntryKind.TASK, line, emptyList())

    private class Run(
        val repo: FileRepository,
        val file: Path,
        val before: ByteArray,
        val after: ByteArray,
        val outcome: WriteOutcome,
    ) {
        val diff = ByteDiff.diff(before, after)
        val afterText = String(after, Charsets.UTF_8)
    }

    private fun model(repo: FileRepository): JournalModel = (repo.state.value as RepositoryState.Loaded).model

    private fun open(initial: ByteArray): Pair<FileRepository, Path> = runBlocking {
        val file = folder.root.toPath().resolve("bujo.md")
        Files.write(file, initial)
        val repo = testRepository()
        repo.setActiveFile(file.toString())
        repo to file
    }

    /** Loads [initial], builds the action from the loaded model, writes it and reads the file back. */
    private fun run(initial: ByteArray, action: (JournalModel) -> Action): Run = runBlocking {
        val (repo, file) = open(initial)
        val loaded = model(repo)
        val outcome = repo.write(action(loaded), loaded)
        Run(repo, file, initial, Files.readAllBytes(file), outcome)
    }

    private fun Run.assertWritten() = assertTrue("expected Written but was $outcome", outcome is WriteOutcome.Written)

    /** The expected removed (old indices) and added (new indices) sets; the pair must also reconstruct both files. */
    private fun Run.assertDiff(removed: List<Int>, added: List<Int>) {
        assertEquals("removed (old indices)", removed, diff.removed)
        assertEquals("added (new indices)", added, diff.added)
        assertConsistent(before, after, diff)
    }

    /** The lines that are not removed must be, in order, the lines that are not added (the diff is a valid one). */
    private fun assertConsistent(before: ByteArray, after: ByteArray, diff: ByteDiff.Diff) {
        val kept = ByteDiff.lines(before).filterIndexed { i, _ -> i !in diff.removed }
        val keptAfter = ByteDiff.lines(after).filterIndexed { i, _ -> i !in diff.added }
        assertTrue("diff does not reconstruct the files (removed=${diff.removed} added=${diff.added})", kept == keptAfter)
    }

    /** [old] and [new] differ in exactly one position and it is the character inside the `[ ]` of the task. */
    private fun assertOnlyStateCharChanged(old: String, new: String) {
        assertEquals("line length", old.length, new.length)
        val positions = old.indices.filter { old[it] != new[it] }
        assertEquals("number of changed characters", 1, positions.size)
        val at = positions.single()
        assertTrue("changed character is not the state character", old[at - 1] == '[' && old[at + 1] == ']')
    }

    private fun lineAt(bytes: ByteArray, index: Int): String = ByteDiff.lines(bytes)[index].trimEnd('\n', '\r')

    // ---- ByteDiff itself ---------------------------------------------------------------------------------------

    @Test
    fun byteDiffIdenticalInputsHaveNoDifferences() {
        val bytes = utf8("a\nb\nc\n")
        val diff = ByteDiff.diff(bytes, bytes.copyOf())
        assertEquals(emptyList<Int>(), diff.removed)
        assertEquals(emptyList<Int>(), diff.added)
    }

    @Test
    fun byteDiffOneByteChangedInLineThree() {
        val diff = ByteDiff.diff(utf8("l0\nl1\nl2\nl3\nl4\n"), utf8("l0\nl1\nl2\nX3\nl4\n"))
        assertEquals(listOf(3), diff.removed)
        assertEquals(listOf(3), diff.added)
    }

    @Test
    fun byteDiffCrlfToLfCountsAsChangedLine() {
        val diff = ByteDiff.diff(utf8("a\r\nb\r\nc\r\n"), utf8("a\r\nb\nc\r\n"))
        assertEquals(listOf(1), diff.removed)
        assertEquals(listOf(1), diff.added)
    }

    @Test
    fun byteDiffMovedLineIsReported() {
        val diff = ByteDiff.diff(utf8("a\nb\nc\n"), utf8("b\nc\na\n"))
        assertEquals(listOf(0), diff.removed)
        assertEquals(listOf(2), diff.added)
    }

    @Test
    fun byteDiffLinesKeepSeparatorsAndEveryByte() {
        assertEquals(listOf("a\r\n", "b\n", "c"), ByteDiff.lines(utf8("a\r\nb\nc")))
        assertEquals(emptyList<String>(), ByteDiff.lines(ByteArray(0)))
        assertEquals(listOf("Ã©\n"), ByteDiff.lines(utf8("é\n")))
    }

    // ---- create ------------------------------------------------------------------------------------------------

    @Test
    fun createEntryExistingDayAddsOneLine() {
        val before = text("# 2026", "", head(d1), "- [ ] a", "", head(d0), "- [ ] z")
        val run = run(utf8(before)) { create(d1, "b") }

        run.assertWritten()
        run.assertDiff(removed = emptyList(), added = listOf(4))
        assertEquals("- [ ] b", lineAt(run.after, 4))
    }

    @Test
    fun createEntryNextToAnotherEntryAddsOnlyTheInsertedIndex() {
        val before = text("# 2026", "", head(d1), "- [ ] a", head(d0), "- [ ] z")
        val run = run(utf8(before)) { create(d1, "b") }

        run.assertWritten()
        run.assertDiff(removed = emptyList(), added = listOf(4))
        assertEquals(text("# 2026", "", head(d1), "- [ ] a", "- [ ] b", head(d0), "- [ ] z"), run.afterText)
    }

    @Test
    fun createEntryNewDayAddsTheBlock() {
        val before = text("# 2026", "", head(d0), "- [ ] z")
        val run = run(utf8(before)) { create(d1, "b") }

        run.assertWritten()
        assertEquals(text("# 2026", "", head(d1), "- [ ] b", "", head(d0), "- [ ] z"), run.afterText)
        run.assertDiff(removed = emptyList(), added = listOf(2, 3, 4))
    }

    @Test
    fun createEntryNewYearAddsTheYearAndDayBlock() {
        val previousYear = LocalDate.of(2025, 12, 30)
        val before = text("# 2025", "", head(previousYear), "- [ ] z")
        val run = run(utf8(before)) { create(d1, "b") }

        run.assertWritten()
        assertEquals(
            text("# 2026", "", head(d1), "- [ ] b", "", "# 2025", "", head(previousYear), "- [ ] z"),
            run.afterText,
        )
        run.assertDiff(removed = emptyList(), added = listOf(0, 1, 2, 3, 4))
    }

    @Test
    fun createEntryInEmptyFileAddsFourLines() {
        val run = run(ByteArray(0)) { create(d1, "b") }

        run.assertWritten()
        assertEquals(text("# 2026", "", head(d1), "- [ ] b"), run.afterText)
        run.assertDiff(removed = emptyList(), added = listOf(0, 1, 2, 3))
    }

    @Test
    fun createEntryWithoutFinalNewlineRewritesOnlyThePreviousLastLine() {
        val before = "# 2026\n\n${head(d1)}\n- [ ] a"
        val run = run(utf8(before)) { create(d1, "b") }

        run.assertWritten()
        assertEquals("# 2026\n\n${head(d1)}\n- [ ] a\n- [ ] b", run.afterText)
        run.assertDiff(removed = listOf(3), added = listOf(3, 4))
    }

    @Test
    fun createEntryKeepsCrlfOfTheFile() {
        val before = text("# 2026", "", head(d1), "- [ ] a", eol = "\r\n")
        val run = run(utf8(before)) { create(d1, "b") }

        run.assertWritten()
        run.assertDiff(removed = emptyList(), added = listOf(4))
        assertEquals("- [ ] b\r\n", ByteDiff.lines(run.after)[4])
    }

    @Test
    fun createChildAddsOneIndentedLine() {
        val before = text("# 2026", "", head(d1), "- [ ] a", "- [ ] b")
        val run = run(utf8(before)) { MigrationActions.createChild(it, 3, NewEntryKind.TASK, "hija", emptyList()) }

        run.assertWritten()
        run.assertDiff(removed = emptyList(), added = listOf(4))
        assertEquals("\t- [ ] hija", lineAt(run.after, 4))
    }

    // ---- state changes -----------------------------------------------------------------------------------------

    @Test
    fun tapCircleWithPendingChildChangesOnlyTheStateCharacters() {
        val before = text("# 2026", "", head(d1), "- [ ] p", "\t- [ ] c", "- [ ] z")
        val run = run(utf8(before)) { Actions.tapCircle(it, 3) }

        run.assertWritten()
        run.assertDiff(removed = listOf(3, 4), added = listOf(3, 4))
        assertOnlyStateCharChanged(lineAt(run.before, 3), lineAt(run.after, 3))
        assertOnlyStateCharChanged(lineAt(run.before, 4), lineAt(run.after, 4))
    }

    @Test
    fun cancelWithPendingChildChangesOnlyTheStateCharacters() {
        val before = text("# 2026", "", head(d1), "- [ ] p", "\t- [ ] c", "- [ ] z")
        val run = run(utf8(before)) { Actions.cancel(it, 3) }

        run.assertWritten()
        run.assertDiff(removed = listOf(3, 4), added = listOf(3, 4))
        assertOnlyStateCharChanged(lineAt(run.before, 3), lineAt(run.after, 3))
        assertOnlyStateCharChanged(lineAt(run.before, 4), lineAt(run.after, 4))
    }

    @Test
    fun uncancelChangesOnlyTheParentLine() {
        val before = text("# 2026", "", head(d1), "- [-] p", "\t- [-] c", "- [ ] z")
        val run = run(utf8(before)) { Actions.uncancel(it, 3) }

        run.assertWritten()
        run.assertDiff(removed = listOf(3), added = listOf(3))
        assertOnlyStateCharChanged(lineAt(run.before, 3), lineAt(run.after, 3))
    }

    // ---- line edits --------------------------------------------------------------------------------------------

    @Test
    fun editEntryChangesOnlyThatLine() {
        val before = text("# 2026", "", head(d1), "- [ ] viejo", "- [ ] z")
        val run = run(utf8(before)) { Actions.editEntry(it, 3, "nuevo", emptyList()) }

        run.assertWritten()
        run.assertDiff(removed = listOf(3), added = listOf(3))
        assertEquals("- [ ] nuevo", lineAt(run.after, 3))
    }

    @Test
    fun convertNoteToTaskChangesOnlyThatLine() {
        val before = text("# 2026", "", head(d1), "- nota", "- [ ] z")
        val run = run(utf8(before)) { Actions.convertNoteToTask(it, 3) }

        run.assertWritten()
        run.assertDiff(removed = listOf(3), added = listOf(3))
        assertEquals("- [ ] nota", lineAt(run.after, 3))
    }

    @Test
    fun convertTaskToNoteChangesOnlyThatLine() {
        val before = text("# 2026", "", head(d1), "- [ ] \$CASA: idea", "\t- [ ] hija", "suelta", "- [ ] z")
        val run = run(utf8(before)) { Actions.convertTaskToNote(it, 3) }

        run.assertWritten()
        run.assertDiff(removed = listOf(3), added = listOf(3))
        assertEquals("- \$CASA: idea", lineAt(run.after, 3))
    }

    @Test
    fun deleteEntryRemovesTheEntryAndItsDescendants() {
        val before = text("# 2026", "", head(d1), "- [ ] p", "\t- [ ] c1", "\t- [ ] c2", "- [ ] z")
        val run = run(utf8(before)) { Actions.deleteEntry(it, 3) }

        run.assertWritten()
        run.assertDiff(removed = listOf(3, 4, 5), added = emptyList())
        assertEquals(text("# 2026", "", head(d1), "- [ ] z"), run.afterText)
    }

    // ---- fixes -------------------------------------------------------------------------------------------------

    @Test
    fun fixDayHeadingChangesOnlyTheHeading() {
        val before = text("# 2026", "", "## 1.Dic.Mar", "- [ ] a")
        val run = run(utf8(before)) { Actions.fixDayHeading(it, 2) }

        run.assertWritten()
        run.assertDiff(removed = listOf(2), added = listOf(2))
        assertEquals(head(d1), lineAt(run.after, 2))
    }

    @Test
    fun hoistMalformedEntryChangesOnlyThatLine() {
        val before = text("# 2026", "", head(d1), "- [ ] p", " - [ ] x", "- [ ] z")
        val run = run(utf8(before)) { Actions.hoistMalformedEntry(it, 4) }

        run.assertWritten()
        run.assertDiff(removed = listOf(4), added = listOf(4))
        assertEquals("- [ ] x", lineAt(run.after, 4))
    }

    @Test
    fun makeChildOfPreviousChangesOnlyThatLine() {
        val before = text("# 2026", "", head(d1), "- [ ] p", " - [ ] x", "- [ ] z")
        val run = run(utf8(before)) { Actions.makeChildOfPrevious(it, 4) }

        run.assertWritten()
        run.assertDiff(removed = listOf(4), added = listOf(4))
        assertEquals("\t- [ ] x", lineAt(run.after, 4))
    }

    // ---- migrate -----------------------------------------------------------------------------------------------

    @Test
    fun migrateRewritesTheOriginalAndAddsTheCopyBlock() {
        val before = text("# 2026", "", head(d1), "- [ ] p", "\t- [ ] c", "", head(d0), "- [ ] z")
        val run = run(utf8(before)) { MigrationActions.migrate(it, 3, d2) }

        run.assertWritten()
        assertEquals(
            text(
                "# 2026", "", head(d2), "- [ ] p", "\t- [ ] c", "", head(d1), "- [>] p", "\t- [>] c", "", head(d0),
                "- [ ] z",
            ),
            run.afterText,
        )
        // The copy is byte-identical to the pre-migration original, so the line diff aligns the copy with it and
        // reports the day heading and the rewritten original as the moved lines.
        run.assertDiff(removed = listOf(2), added = listOf(2, 6, 7, 8, 9))
    }

    @Test
    fun unmigrateRevertsTheOriginalAndRemovesTheCopy() {
        val before = text(
            "# 2026", "", head(d2), "- [ ] m", "- [ ] p", "\t- [ ] c", "", head(d1), "- [>] p", "\t- [>] c",
        )
        val run = run(utf8(before)) { MigrationActions.unmigrate(it, 8) }

        run.assertWritten()
        assertEquals(
            text("# 2026", "", head(d2), "- [ ] m", "", head(d1), "- [ ] p", "\t- [ ] c"),
            run.afterText,
        )
        run.assertDiff(removed = listOf(4, 5, 8, 9), added = listOf(6, 7))
    }

    // ---- undo, discard and sequences -----------------------------------------------------------------------------

    @Test
    fun undoOfTapCircleRestoresTheBytes() = runBlocking {
        val before = utf8(text("# 2026", "", head(d1), "- [ ] p", "\t- [ ] c", "- [ ] z"))
        val (repo, file) = open(before)

        val loaded = model(repo)
        val tapped = repo.write(Actions.tapCircle(loaded, 3), loaded) as WriteOutcome.Written
        assertTrue(ByteDiff.diff(before, Files.readAllBytes(file)).added.isNotEmpty())
        val undo = EditAction(AttemptedAction(ActionKind.UNDO, "- [ ] p"), tapped.model, tapped.inverse)
        val undone = repo.write(undo, tapped.model)

        assertTrue("expected Written but was $undone", undone is WriteOutcome.Written)
        val after = Files.readAllBytes(file)
        assertArrayEquals(before, after)
        val diff = ByteDiff.diff(before, after)
        assertEquals(emptyList<Int>(), diff.removed)
        assertEquals(emptyList<Int>(), diff.added)
    }

    @Test
    fun discardedActionLeavesTheFileUntouched() = runBlocking {
        val initial = utf8(text("# 2026", "", head(d1), "- [ ] a", "- [ ] z"))
        val (repo, file) = open(initial)
        val planned = model(repo)
        val action = Actions.tapCircle(planned, 3)
        val external = utf8(text("# 2026", "", head(d1), "- [ ] otra", "- [ ] z"))
        Files.write(file, external)

        val outcome = repo.write(action, planned)

        assertTrue("expected Discarded but was $outcome", outcome is WriteOutcome.Discarded)
        val after = Files.readAllBytes(file)
        assertArrayEquals(external, after)
        val diff = ByteDiff.diff(external, after)
        assertEquals(emptyList<Int>(), diff.removed)
        assertEquals(emptyList<Int>(), diff.added)
        assertEquals(Fingerprint.of(external), (repo.state.value as RepositoryState.Loaded).fingerprint)
    }

    @Test
    fun noChangeActionLeavesTheFileUntouched() {
        val before = text("# 2026", "", head(d1), "- [ ] a", "- [ ] z")
        val run = run(utf8(before)) { Actions.editEntry(it, 3, "a", emptyList()) }

        assertEquals(WriteOutcome.NoChange, run.outcome)
        assertArrayEquals(run.before, run.after)
        run.assertDiff(removed = emptyList(), added = emptyList())
        assertEquals(Fingerprint.of(run.before), (run.repo.state.value as RepositoryState.Loaded).fingerprint)
    }

    @Test
    fun twoWritesBackToBackEachChangeOnlyTheirOwnLines() = runBlocking {
        val initial = utf8(text("# 2026", "", head(d1), "- [ ] a"))
        val (repo, file) = open(initial)

        assertTrue(repo.write(create(d1, "b"), file.toString()) is WriteOutcome.Written)
        val afterFirst = Files.readAllBytes(file)
        assertTrue(repo.write(create(d1, "c"), file.toString()) is WriteOutcome.Written)
        val afterSecond = Files.readAllBytes(file)

        val first = ByteDiff.diff(initial, afterFirst)
        assertEquals(emptyList<Int>(), first.removed)
        assertEquals(listOf(4), first.added)
        val second = ByteDiff.diff(afterFirst, afterSecond)
        assertEquals(emptyList<Int>(), second.removed)
        assertEquals(listOf(5), second.added)
    }

    @Test
    fun writeAfterExternalEditIsMeasuredAgainstWhatItReread() = runBlocking {
        val initial = utf8(text("# 2026", "", head(d1), "- [ ] a"))
        val (repo, file) = open(initial)
        val external = utf8(text("# 2026", "", head(d1), "- [ ] a", "- [ ] externa"))
        Files.write(file, external)

        assertTrue(repo.write(create(d1, "b"), file.toString()) is WriteOutcome.Written)
        val after = Files.readAllBytes(file)

        val diff = ByteDiff.diff(external, after)
        assertEquals(emptyList<Int>(), diff.removed)
        assertEquals(listOf(5), diff.added)
    }
}
