package dev.tonatiuham.dotmark.ui

import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.filter
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.tonatiuham.dotmark.data.ByteDiff
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.FileOps
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.NioFileOps
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.hasStarted
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.sheets.ACTION_FIX
import dev.tonatiuham.dotmark.ui.sheets.FIX_HOIST
import dev.tonatiuham.dotmark.ui.sheets.FORMAT_LIST_TAG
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
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import dev.tonatiuham.dotmark.data.FaultyFileOps
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_TEXT_TAG
import dev.tonatiuham.dotmark.ui.sheets.EDIT_SAVE_TAG
import dev.tonatiuham.dotmark.ui.sheets.EDIT_TEXT_TAG
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.io.File
import java.time.LocalDate

/**
 * The decisions that close the review and the verification of phase 5.1 (ADR-257), end to end over real temp files. Every
 * test that writes the file compares its bytes: exactly the lines of the action change.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VerificationAnswersTest {
    @get:Rule val rule = createComposeRule()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 2)
    private lateinit var file: File
    private lateinit var watcher: FakeFileWatcher
    private lateinit var viewModel: AppViewModel

    private fun bytesOf(lines: List<String>): ByteArray =
        lines.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)

    private fun journal(vararg lines: String): List<String> = listOf("# 2026", "", dayHeading(today)) + lines

    /** Opens the app on a journal whose lines are [lines], under today's heading. */
    private fun launch(vararg lines: String, ops: FileOps = NioFileOps()) {
        file = folder.newFile("bujo.md")
        file.writeBytes(bytesOf(journal(*lines)))
        val preferences = InMemoryPreferencesStore()
        watcher = FakeFileWatcher()
        val repository = testRepository(ops = ops, prefs = preferences, watcher = watcher, debounceMillis = 50)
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

    /** Real time for a write that was not asked for to land, if one were on its way. */
    private fun settle() {
        Thread.sleep(500)
        rule.waitForIdle()
    }

    /** Asserts that from [before] to [after] exactly the lines [changed] (0-based, the same in both) were rewritten. */
    private fun assertOnlyRewritten(before: ByteArray, after: ByteArray, vararg changed: Int) {
        val diff = ByteDiff.diff(before, after)
        assertEquals("only these lines change", changed.toList(), diff.removed)
        assertEquals("and they keep their place", changed.toList(), diff.added)
    }

    // ---- (a) "Corregir" of the format list takes the line and the model of the list that was tapped ----

    /**
     * Opens the format list of a journal with two malformed lines, "torcida A" and "torcida B", lets the file change to
     * [changed] outside, and taps "Corregir" of "torcida A" on the list drawn before the change, then "Pasar a nivel
     * superior". Returns the bytes of [changed].
     */
    private fun hoistTorcidaAOnTheListDrawnBefore(changed: List<String>): ByteArray {
        launch("- [ ] uno", "  - [ ] torcida A", "  - [ ] torcida B")
        rule.runOnUiThread { viewModel.openFormatList() }
        waitFor { count("  - [ ] torcida A") == 1 && count("  - [ ] torcida B") == 1 }

        // The file changes outside. The view model sees the new file, but no frame goes by, so the list on the screen is
        // the one drawn before.
        rule.mainClock.autoAdvance = false
        val bytes = bytesOf(changed)
        file.writeBytes(bytes)
        watcher.emit(null)
        waitFor { viewModel.formatProblems.value?.model?.document?.lines?.size == changed.size }
        assertEquals("the list on the screen is still the one drawn before", 1, count("  - [ ] torcida A"))

        // "Corregir" of "torcida A", the first problem of the list drawn, tapped before the next frame (an injected touch
        // would let a frame go by between its down and its up).
        val corregir = rule.onAllNodesWithText(ACTION_FIX).filter(hasAnyAncestor(hasTestTag(FORMAT_LIST_TAG))).onFirst()
        val tap = checkNotNull(corregir.fetchSemanticsNode().config[SemanticsActions.OnClick].action)
        rule.runOnUiThread { tap() }
        rule.mainClock.autoAdvance = true
        waitFor { count(FIX_HOIST) == 1 }
        rule.onNodeWithText(FIX_HOIST).performClick()
        waitFor { !file.readBytes().contentEquals(bytes) || count("Ver qué pasó") > 0 }
        settle()
        return bytes
    }

    @Test
    fun corregirTappedBeforeTheListIsDrawnAgainFixesTheTappedLineAndOnlyIt() {
        // Another malformed line now stands where the tapped one was drawn; the tapped one moved down one line.
        val changed = hoistTorcidaAOnTheListDrawnBefore(
            journal("- [ ] uno", "  - [ ] torcida C", "  - [ ] torcida A", "  - [ ] torcida B"),
        )

        val after = file.readBytes()
        assertOnlyRewritten(changed, after, 5)
        assertEquals("- [ ] torcida A\n", ByteDiff.lines(after)[5])
    }

    @Test
    fun corregirOfALineThatWentMeanwhileWritesNothingEvenIfAnotherMalformedLineTookItsPlace() {
        // "torcida A" was taken out outside, and "torcida B" is now on its line.
        val changed = hoistTorcidaAOnTheListDrawnBefore(journal("- [ ] uno", "  - [ ] torcida B"))

        assertTrue("nothing is written", file.readBytes().contentEquals(changed))
        waitFor { count("Ver qué pasó") > 0 }
    }

    // ---- (b) A write that ends closes only the panel that asked for it ----

    private fun typed(tag: String): String =
        rule.onNodeWithTag(tag).fetchSemanticsNode().config[SemanticsProperties.EditableText].text

    @Test
    fun aSaveThatEndsLeavesTheComposerOpenedMeanwhileOpenWithWhatIsTypedInIt() {
        // Slow storage: the save waits at its rename until the test lets it go.
        val ops = FaultyFileOps()
        val writing = CountDownLatch(1)
        val release = CountDownLatch(1)
        ops.beforeReplace = { _, _ ->
            writing.countDown()
            release.await(10, TimeUnit.SECONDS)
        }
        try {
            launch("- [ ] a", "- [ ] b", ops = ops)
            val original = file.readBytes()
            rule.onNodeWithText("a").performClick()
            waitFor { countTag(EDIT_TEXT_TAG) == 1 }
            rule.onNodeWithTag(EDIT_TEXT_TAG).performTextReplacement("a cambiada")
            rule.onNodeWithTag(EDIT_SAVE_TAG).performClick()
            assertTrue("the save is writing", writing.await(5, TimeUnit.SECONDS))

            // The user leaves the panel by its scrim while it is still being saved, and opens the composer.
            rule.runOnUiThread { viewModel.closeSheet() }
            waitFor { countTag(EDIT_TEXT_TAG) == 0 }
            rule.onNodeWithContentDescription("Agregar").performClick()
            waitFor { countTag(COMPOSER_TEXT_TAG) == 1 }
            rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("mi entrada")

            release.countDown()
            waitFor { !file.readBytes().contentEquals(original) }
            settle()

            assertOnlyRewritten(original, file.readBytes(), 3)
            assertEquals("- [ ] a cambiada\n", ByteDiff.lines(file.readBytes())[3])
            assertEquals("the composer is still open", 1, countTag(COMPOSER_TEXT_TAG))
            assertEquals("with what is typed in it", "mi entrada", typed(COMPOSER_TEXT_TAG))
        } finally {
            release.countDown()
        }
    }
}
