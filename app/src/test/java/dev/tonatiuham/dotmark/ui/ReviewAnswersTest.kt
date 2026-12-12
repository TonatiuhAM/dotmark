package dev.tonatiuham.dotmark.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import dev.tonatiuham.dotmark.data.ByteDiff
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.data.hasStarted
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_CONFIRM_TAG
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_TEXT_TAG
import dev.tonatiuham.dotmark.ui.sheets.EDIT_TEXT_TAG
import dev.tonatiuham.dotmark.ui.sheets.TAG_FIELD_TAG
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

/**
 * The user's answers to the review (ADR-251) end to end over real temp files: one tap on "Deshacer" undoes one action (a),
 * what is typed in a panel outlives a file that cannot be read for a moment (b), and adding a child saves the panel first (c).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReviewAnswersTest {
    @get:Rule val rule = createComposeRule()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 2)
    private lateinit var file: File
    private lateinit var watcher: FakeFileWatcher
    private lateinit var viewModel: AppViewModel

    private fun bytesOf(lines: List<String>): ByteArray =
        lines.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)

    /** Opens the app on a journal whose lines are [lines], under today's heading. */
    private fun launch(vararg lines: String) {
        file = folder.newFile("bujo.md")
        file.writeBytes(bytesOf(listOf("# 2026", "", dayHeading(today)) + lines))
        val preferences = InMemoryPreferencesStore()
        watcher = FakeFileWatcher()
        val repository = testRepository(prefs = preferences, watcher = watcher, debounceMillis = 50)
        runBlocking { repository.setActiveFile(file.absolutePath) }
        val container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { today })
        viewModel = AppViewModel(container)
        rule.setContent { DotmarkTheme { AppRoot(viewModel) } }
        waitFor { rule.onAllNodesWithTag(SHELL_TITLE_TAG).fetchSemanticsNodes().isNotEmpty() && repository.hasStarted(watcher) }
    }

    private fun count(text: String): Int = rule.onAllNodesWithText(text).fetchSemanticsNodes().size

    private fun countTag(tag: String): Int = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    /** Polls [condition] in real time: file writes run on another thread and the test clock does not wait for them. */
    private fun waitFor(timeoutMillis: Long = 10_000, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMillis
        rule.waitForIdle()
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "condition not met after $timeoutMillis ms" }
            Thread.sleep(10)
            rule.waitForIdle()
        }
    }

    private fun waitForText(text: String) = waitFor { count(text) > 0 }

    private fun fileLines(): List<String> = file.readText().removeSuffix("\n").split("\n")

    /** Real time for a write that was not asked for to land, if one were on its way. */
    private fun settle() {
        Thread.sleep(500)
        rule.waitForIdle()
    }

    // ---- (a) One tap, one action ----

    /** "idea" converted into a note with its text changed in the panel, then "otra" completed: the completion is on top. */
    private fun convertThenComplete(): Pair<ByteArray, ByteArray> {
        launch("- [ ] idea", "- [ ] otra")
        val original = file.readBytes()
        rule.onNodeWithText("idea").performClick()
        waitFor { countTag(EDIT_TEXT_TAG) == 1 }
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextReplacement("idea nueva")
        rule.onNodeWithText("Convertir en nota").performClick()
        waitFor { "- idea nueva" in fileLines() && countTag(EDIT_TEXT_TAG) == 0 }
        val converted = file.readBytes()
        waitFor { rule.onAllNodesWithContentDescription("Marcar como hecha").fetchSemanticsNodes().size == 1 }
        rule.onAllNodesWithContentDescription("Marcar como hecha")[0].performClick()
        waitFor { "- [x] otra" in fileLines() }
        waitForText("Tarea completada")
        return original to converted
    }

    @Test
    fun twoTapsOnDeshacerInOneFrameUndoOnlyTheNewestAction() {
        val (original, converted) = convertThenComplete()
        val tap = checkNotNull(rule.onNodeWithText("Deshacer").fetchSemanticsNode().config[SemanticsActions.OnClick].action)
        rule.runOnUiThread {
            tap()
            tap()
        }
        waitFor { file.readBytes().let { it.contentEquals(converted) || it.contentEquals(original) } }
        settle()
        assertTrue("the conversion and what was typed in it are still there", file.readBytes().contentEquals(converted))
    }

    @Test
    fun theNextDeshacerTakesATapOnlyOnceItsNoticeHasBeenShownForTheDoubleTapTime() {
        val (original, converted) = convertThenComplete()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("Deshacer").performClick()
        // The undo is written off the main thread; the frames go one at a time, so the next notice is tapped as it shows.
        val end = System.currentTimeMillis() + 10_000
        while (count("Convertida en nota") == 0) {
            check(System.currentTimeMillis() < end) { "the next offer never showed" }
            Thread.sleep(10)
            rule.mainClock.advanceTimeByFrame()
        }
        assertTrue(file.readBytes().contentEquals(converted))

        rule.onNodeWithText("Deshacer").performClick()
        settle()
        assertTrue("a tap as the notice shows undoes nothing", file.readBytes().contentEquals(converted))

        rule.mainClock.advanceTimeBy(android.view.ViewConfiguration.getDoubleTapTimeout().toLong() + 16)
        rule.onNodeWithText("Deshacer").performClick()
        rule.mainClock.autoAdvance = true
        waitFor { file.readBytes().contentEquals(original) }
    }

    // ---- (b) What is typed outlives a file that cannot be read for a moment ----

    private fun typed(tag: String): String =
        rule.onNodeWithTag(tag).fetchSemanticsNode().config[SemanticsProperties.EditableText].text

    /** The app sees the file go ([gone] is the state it shows meanwhile), then come back as it was. */
    private fun goAndComeBack(gone: (File) -> Unit, back: (File) -> Unit, state: (RepositoryState) -> Boolean) {
        val bytes = file.readBytes()
        gone(file)
        watcher.emit(null)
        waitFor { state(viewModel.repositoryState.value) }
        back(file)
        watcher.emit(null)
        waitFor { viewModel.repositoryState.value is RepositoryState.Loaded }
        check(file.readBytes().contentEquals(bytes))
    }

    /** The file is moved away for a moment (an editor or a sync tool that writes it again), and is back. */
    private fun vanishAndReturn() {
        val away = File(folder.root, "fuera.md")
        goAndComeBack(gone = { check(it.renameTo(away)) }, back = { check(away.renameTo(it)) }) { it is RepositoryState.NotFound }
    }

    /** The panel tagged [tag] shows [text] after the file came back, and nothing was written. */
    private fun assertKept(tag: String, text: String, original: ByteArray) {
        waitFor { countTag(tag) == 1 }
        assertEquals(text, typed(tag))
        settle()
        assertTrue("nothing is written without saving", file.readBytes().contentEquals(original))
    }

    @Test
    fun whatIsTypedInTheComposerIsThereWhenTheFileComesBack() {
        launch("- [ ] a")
        val original = file.readBytes()
        rule.onNodeWithContentDescription("Agregar").performClick()
        waitFor { countTag(COMPOSER_TEXT_TAG) == 1 }
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("mi texto")

        vanishAndReturn()

        assertKept(COMPOSER_TEXT_TAG, "mi texto", original)
    }

    @Test
    fun whatIsTypedInTheEditPanelIsThereWhenTheFileComesBack() {
        launch("- [ ] a", "- [ ] b")
        val original = file.readBytes()
        rule.onNodeWithText("a").performClick()
        waitFor { countTag(EDIT_TEXT_TAG) == 1 }
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextReplacement("a cambiada")

        vanishAndReturn()

        assertKept(EDIT_TEXT_TAG, "a cambiada", original)
    }

    @Test
    fun whatIsTypedInTheComposerOfAChildIsThereWhenTheFileComesBack() {
        launch("- [ ] p")
        val original = file.readBytes()
        rule.onNodeWithText("p").performClick()
        waitFor { count("Añadir subtarea") == 1 }
        rule.onNodeWithText("Añadir subtarea").performClick()
        waitFor { countTag(COMPOSER_TEXT_TAG) == 1 }
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("hija")

        vanishAndReturn()

        assertKept(COMPOSER_TEXT_TAG, "hija", original)
    }

    @Test
    fun whatIsTypedIsThereWhenTheFileComesBackFromReadOnlyAndTheFileIsUntouchedByteForByte() {
        launch("- [ ] a", "- [ ] b")
        val original = file.readBytes()
        rule.onNodeWithText("a").performClick()
        waitFor { countTag(EDIT_TEXT_TAG) == 1 }
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextReplacement("a cambiada")

        // For a moment the file is not UTF-8 (half written by another tool): read only.
        goAndComeBack(
            gone = { it.writeBytes(byteArrayOf(0xC3.toByte(), 0x28)) },
            back = { it.writeBytes(original) },
        ) { it is RepositoryState.ReadOnly }

        assertKept(EDIT_TEXT_TAG, "a cambiada", original)
        rule.runOnUiThread { viewModel.closeSheet() }
        waitFor { countTag(EDIT_TEXT_TAG) == 0 }
        settle()
        assertTrue("closing without saving writes nothing", file.readBytes().contentEquals(original))
    }

    // ---- (c) Adding a child saves the panel first ----

    @Test
    fun anadirSubtareaWritesTheChangedPanelToItsLineOnlyAndOpensTheChildComposer() {
        launch("- [ ] antes", "- [ ] p", "- [ ] otra")
        val original = file.readBytes()
        rule.onNodeWithText("p").performClick()
        waitFor { countTag(EDIT_TEXT_TAG) == 1 }
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextReplacement("p nueva")
        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("psico ")

        rule.onNodeWithText("Añadir subtarea").performClick()
        waitFor { !file.readBytes().contentEquals(original) }

        val saved = file.readBytes()
        val diff = ByteDiff.diff(original, saved)
        assertEquals("only the line of the entry changes", listOf(4), diff.removed)
        assertEquals(diff.removed, diff.added)
        assertEquals("- [ ] \$PSICO: p nueva", ByteDiff.lines(saved)[4].trimEnd('\n'))
        waitFor { countTag(EDIT_TEXT_TAG) == 0 && countTag(COMPOSER_TEXT_TAG) == 1 }
        assertEquals("the child's panel opens empty", "", typed(COMPOSER_TEXT_TAG))

        // The child goes under the saved parent.
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("hija")
        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).performClick()
        waitFor { "\t- [ ] hija" in fileLines() }
        assertEquals(
            listOf("# 2026", "", dayHeading(today), "- [ ] antes", "- [ ] \$PSICO: p nueva", "\t- [ ] hija", "- [ ] otra"),
            fileLines(),
        )
    }

    @Test
    fun anadirSubnotaWithNothingChangedWritesNothingAndOpensTheChildComposer() {
        launch("- [ ] p", "- [ ] otra")
        val original = file.readBytes()
        rule.onNodeWithText("p").performClick()
        waitFor { countTag(EDIT_TEXT_TAG) == 1 }

        rule.onNodeWithText("Añadir subnota").performClick()

        waitFor { countTag(EDIT_TEXT_TAG) == 0 && countTag(COMPOSER_TEXT_TAG) == 1 }
        settle()
        assertTrue("nothing is written", file.readBytes().contentEquals(original))
    }
}
