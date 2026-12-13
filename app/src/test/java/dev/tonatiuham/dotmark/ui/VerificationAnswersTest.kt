package dev.tonatiuham.dotmark.ui

import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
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
import dev.tonatiuham.dotmark.data.GatedReadFileOps
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_TEXT_TAG
import dev.tonatiuham.dotmark.ui.sheets.EDIT_SAVE_TAG
import dev.tonatiuham.dotmark.ui.sheets.EDIT_TEXT_TAG
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextRange
import androidx.test.core.app.ApplicationProvider
import dev.tonatiuham.dotmark.ui.components.DISCARD_TYPED_TAG
import dev.tonatiuham.dotmark.ui.sheets.ACTION_ADD_SUBNOTE
import dev.tonatiuham.dotmark.ui.sheets.ACTION_ADD_SUBTASK
import dev.tonatiuham.dotmark.ui.sheets.ACTION_CONVERT_TO_NOTE
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_CONFIRM_TAG
import dev.tonatiuham.dotmark.ui.sheets.TAG_FIELD_TAG
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import dev.tonatiuham.dotmark.ui.components.ACTION_WHAT_HAPPENED
import dev.tonatiuham.dotmark.ui.components.DISCARD_BANNER_TEXT
import dev.tonatiuham.dotmark.ui.components.LABEL_ATTEMPTED
import org.junit.Assert.assertFalse
import org.robolectric.annotation.GraphicsMode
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

    // ---- (c) A discarded save, conversion or new child keeps what was typed ----

    private val discarded get() = viewModel.discard.value != null

    /** Opens the edit panel of [entry] and replaces its text with [text]. */
    private fun typeInto(entry: String, text: String) {
        rule.onNodeWithText(entry).performClick()
        waitFor { countTag(EDIT_TEXT_TAG) == 1 }
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextReplacement(text)
    }

    /** Writes [lines] under today's heading outside the app, unseen by it until its next read; returns their bytes. */
    private fun changeOutside(vararg lines: String): ByteArray = bytesOf(journal(*lines)).also { file.writeBytes(it) }

    /** Taps [button] of the edit panel, which is discarded: the panel stays open over the entry as it is now. */
    private fun assertKeptOpenAfter(button: () -> Unit, outside: ByteArray, typedText: String) {
        button()
        waitFor { discarded }
        settle()
        assertTrue("nothing is written", file.readBytes().contentEquals(outside))
        assertEquals("the panel stays open", 1, countTag(EDIT_TEXT_TAG))
        assertEquals("with what was typed", typedText, typed(EDIT_TEXT_TAG))
    }

    @Test
    fun aSaveDiscardedBecauseItsLineChangedOutsideKeepsThePanelOpenAndASecondSaveWritesOnlyThatLine() {
        launch("- [ ] antes", "- [ ] idea", "- [ ] despues")
        typeInto("idea", "idea mia")
        val outside = changeOutside("- [ ] antes", "- [ ] idea editada fuera", "- [ ] despues")

        assertKeptOpenAfter({ rule.onNodeWithTag(EDIT_SAVE_TAG).performClick() }, outside, "idea mia")

        rule.onNodeWithTag(EDIT_SAVE_TAG).performClick()
        waitFor { !file.readBytes().contentEquals(outside) }
        settle()
        assertOnlyRewritten(outside, file.readBytes(), 4)
        assertEquals("- [ ] idea mia\n", ByteDiff.lines(file.readBytes())[4])
        waitFor { countTag(EDIT_TEXT_TAG) == 0 }
    }

    @Test
    fun aConversionDiscardedBecauseItsLineChangedOutsideKeepsThePanelOpenAndASecondOneWritesOnlyThatLine() {
        launch("- [ ] antes", "- [ ] idea", "- [ ] despues")
        typeInto("idea", "idea mia")
        val outside = changeOutside("- [ ] antes", "- [ ] idea editada fuera", "- [ ] despues")

        assertKeptOpenAfter({ rule.onNodeWithText(ACTION_CONVERT_TO_NOTE).performClick() }, outside, "idea mia")

        rule.onNodeWithText(ACTION_CONVERT_TO_NOTE).performClick()
        waitFor { !file.readBytes().contentEquals(outside) }
        settle()
        assertOnlyRewritten(outside, file.readBytes(), 4)
        assertEquals("- idea mia\n", ByteDiff.lines(file.readBytes())[4])
    }

    @Test
    fun aNewChildDiscardedBecauseItsParentChangedOutsideKeepsItsPanelOpenAndASecondConfirmInsertsOnlyIt() {
        launch("- [ ] p", "- [ ] otra")
        rule.onNodeWithText("p").performClick()
        waitFor { count(ACTION_ADD_SUBTASK) == 1 }
        rule.onNodeWithText(ACTION_ADD_SUBTASK).performClick()
        waitFor { countTag(COMPOSER_TEXT_TAG) == 1 }
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("hija")
        val outside = changeOutside("- [ ] p editada fuera", "- [ ] otra")

        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).performClick()
        waitFor { discarded }
        settle()
        assertTrue("nothing is written", file.readBytes().contentEquals(outside))
        assertEquals("the panel of the child stays open", 1, countTag(COMPOSER_TEXT_TAG))
        assertEquals("with what was typed", "hija", typed(COMPOSER_TEXT_TAG))

        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).performClick()
        waitFor { !file.readBytes().contentEquals(outside) }
        settle()
        val diff = ByteDiff.diff(outside, file.readBytes())
        assertEquals("no line is rewritten", emptyList<Int>(), diff.removed)
        assertEquals("one line is added, under the parent as it is now", listOf(4), diff.added)
        assertEquals("\t- [ ] hija\n", ByteDiff.lines(file.readBytes())[4])
    }

    /**
     * "Ver qué pasó" shows [line] under "Lo que escribiste", and it can be selected and copied: what the copy puts on the
     * clipboard is exactly [line].
     */
    private fun assertVerQuePasoShowsWhatWasTyped(line: String) {
        waitFor { count("Ver qué pasó") > 0 }
        rule.onNodeWithText("Ver qué pasó").performClick()
        waitFor { count("Lo que escribiste") == 1 }
        val typedNode = rule.onNodeWithTag(DISCARD_TYPED_TAG)
        assertEquals(line, typedNode.fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
        typedNode.performTextInputSelection(TextRange(0, line.length))
        rule.waitForIdle()
        val copy = checkNotNull(typedNode.fetchSemanticsNode().config[SemanticsActions.CopyText].action)
        rule.runOnUiThread { copy() }
        val clipboard = ApplicationProvider.getApplicationContext<Context>().getSystemService(ClipboardManager::class.java)
        waitFor { clipboard.primaryClip?.getItemAt(0)?.text?.toString() == line }
    }

    @Test
    fun aSaveOfAnEntryThatIsGoneClosesThePanelAndVerQuePasoShowsWhatWasTypedToCopy() {
        launch("- [ ] antes", "- [ ] idea", "- [ ] despues")
        typeInto("idea", "idea mia")
        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("casa ")
        val outside = changeOutside("- [ ] antes", "- [ ] despues")

        rule.onNodeWithTag(EDIT_SAVE_TAG).performClick()
        waitFor { discarded && countTag(EDIT_TEXT_TAG) == 0 }
        settle()
        assertTrue("nothing is written", file.readBytes().contentEquals(outside))

        assertVerQuePasoShowsWhatWasTyped("\$CASA: idea mia")
        settle()
        assertTrue("still nothing is written", file.readBytes().contentEquals(outside))
    }

    @Test
    fun anEntryWhoseDayChangedElsewhereTooCountsAsGoneSoThePanelNeverMovesToAnotherLine() {
        launch("- [ ] antes", "- [ ] idea", "- [ ] despues")
        typeInto("idea", "idea mia")
        // Its line changed and another line of its day was taken out: there is no telling which line it is now.
        val outside = changeOutside("- [ ] idea editada fuera", "- [ ] despues")

        rule.onNodeWithTag(EDIT_SAVE_TAG).performClick()
        waitFor { discarded && countTag(EDIT_TEXT_TAG) == 0 }
        settle()
        assertTrue("nothing is written", file.readBytes().contentEquals(outside))
        assertVerQuePasoShowsWhatWasTyped("idea mia")
    }

    @Test
    fun aSaveDiscardedAfterItsPanelWasLeftShowsWhatWasTypedInVerQuePaso() {
        // Slow storage: the save's read of the file waits until the test lets it go.
        val ops = GatedReadFileOps()
        launch("- [ ] antes", "- [ ] idea", "- [ ] despues", ops = ops)
        typeInto("idea", "idea mia")
        ops.hold(file.toPath())
        rule.onNodeWithTag(EDIT_SAVE_TAG).performClick()
        try {
            assertTrue("the save is reading the file", ops.awaitHeld())
            rule.runOnUiThread { viewModel.closeSheet() }
            waitFor { countTag(EDIT_TEXT_TAG) == 0 }
            val outside = changeOutside("- [ ] antes", "- [ ] idea editada fuera", "- [ ] despues")
            ops.release()

            waitFor { discarded }
            settle()
            assertTrue("nothing is written", file.readBytes().contentEquals(outside))
            assertEquals("the panel that was left does not come back", 0, countTag(EDIT_TEXT_TAG))
            assertVerQuePasoShowsWhatWasTyped("idea mia")
        } finally {
            ops.release()
        }
    }

    // ---- (e) "Añadir subtarea" and "Añadir subnota" with a text that cannot be saved ----

    @Test
    fun withATextThatCannotBeSavedTheChildButtonsAreDisabledLikeConvertir() {
        launch("- [ ] p", "- [ ] otra")
        val original = file.readBytes()
        rule.onNodeWithText("p").performClick()
        waitFor { countTag(EDIT_TEXT_TAG) == 1 }

        for (text in listOf("", "   ", "\$CASA: ")) {
            rule.onNodeWithTag(EDIT_TEXT_TAG).performTextReplacement(text)
            rule.waitForIdle()
            rule.onNodeWithText(ACTION_CONVERT_TO_NOTE).assertIsNotEnabled()
            rule.onNodeWithText(ACTION_ADD_SUBTASK).assertIsNotEnabled()
            rule.onNodeWithText(ACTION_ADD_SUBNOTE).assertIsNotEnabled()
        }
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextReplacement("p nueva")
        rule.waitForIdle()
        rule.onNodeWithText(ACTION_ADD_SUBTASK).assertIsEnabled()
        rule.onNodeWithText(ACTION_ADD_SUBNOTE).assertIsEnabled()
        settle()
        assertTrue("nothing is written", file.readBytes().contentEquals(original))
    }

    @Test
    fun theSaveOfAnadirSubtareaOffersNoDeshacer() {
        launch("- [ ] p", "- [ ] otra")
        val original = file.readBytes()
        typeInto("p", "p nueva")
        rule.onNodeWithText(ACTION_ADD_SUBTASK).performClick()
        waitFor { countTag(COMPOSER_TEXT_TAG) == 1 && !file.readBytes().contentEquals(original) }
        assertOnlyRewritten(original, file.readBytes(), 3)
        rule.runOnUiThread { viewModel.closeSheet() }
        waitFor { countTag(COMPOSER_TEXT_TAG) == 0 }
        settle()
        assertEquals("no Deshacer is offered", 0, count("Deshacer"))
        assertEquals(null, viewModel.notice.value)
    }

    // ---- (c2) The notice of a discard that keeps the panel open is over the scrim ----

    /** How many nodes [matcher] matches that TalkBack reaches, each node of the unmerged tree on its own. */
    private fun reachedNodes(matcher: SemanticsMatcher): List<SemanticsNode> {
        val view = composeView(rule)
        return rule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().filter { talkBackReaches(view, it) }
    }

    /**
     * With the panel of [field] kept open by a discard: TalkBack reads and reaches its notice and "Ver qué pasó", which is
     * clear of the text field; "Ver qué pasó" opens its panel over it, and Back closes that one first, leaving [typedText].
     */
    private fun assertTheNoticeIsOverTheKeptPanel(field: String, typedText: String, notice: String = DISCARD_BANNER_TEXT) {
        val text = reachedNodes(hasText(notice))
        val action = reachedNodes(hasText(ACTION_WHAT_HAPPENED))
        assertEquals("TalkBack reaches the notice over the panel", 1, text.size)
        assertEquals("and its Ver qué pasó", 1, action.size)
        val fieldBounds = rule.onNodeWithTag(field).fetchSemanticsNode().boundsInRoot
        assertTrue("the text field is in view: $fieldBounds", fieldBounds.height >= 40f)
        for (node in text + action) {
            assertFalse("${node.boundsInRoot} does not cover the text field $fieldBounds", node.boundsInRoot.overlaps(fieldBounds))
        }

        rule.onNode(hasText(ACTION_WHAT_HAPPENED) and rule.reachedByTalkBack(), useUnmergedTree = true).performClick()
        waitFor { viewModel.discardOpen.value && count(LABEL_ATTEMPTED) > 0 }
        rule.runOnUiThread { viewModel.onBack() }
        waitFor { !viewModel.discardOpen.value }
        assertEquals("Back closed Ver qué pasó, not the panel under it", 1, countTag(field))
        assertEquals("with what was typed", typedText, typed(field))
    }

    private fun keepTheEditPanelOpenByADiscard(): ByteArray {
        launch("- [ ] antes", "- [ ] idea", "- [ ] despues")
        typeInto("idea", "idea mia")
        val outside = changeOutside("- [ ] antes", "- [ ] idea editada fuera", "- [ ] despues")
        assertKeptOpenAfter({ rule.onNodeWithTag(EDIT_SAVE_TAG).performClick() }, outside, "idea mia")
        return outside
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theNoticeOfASaveKeptOpenIsOverTheScrimReadByTalkBackAndVerQuePasoOpensOverThePanel() {
        val outside = keepTheEditPanelOpenByADiscard()
        assertTheNoticeIsOverTheKeptPanel(EDIT_TEXT_TAG, "idea mia")
        assertTrue("nothing is written", file.readBytes().contentEquals(outside))

        // Once that panel closes, the notice is under the scrim of any other panel again, as before.
        rule.runOnUiThread { viewModel.closeSheet() }
        waitFor { countTag(EDIT_TEXT_TAG) == 0 }
        rule.onNodeWithText("antes").performClick()
        waitFor { countTag(EDIT_TEXT_TAG) == 1 }
        rule.waitForIdle()
        assertEquals("under another panel TalkBack does not reach it", 0, reachedNodes(hasText(DISCARD_BANNER_TEXT)).size)
        assertEquals(1, rule.onAllNodesWithText(DISCARD_BANNER_TEXT, useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "w411dp-h891dp")
    fun onTheOuterScreenTheNoticeOverTheKeptPanelLeavesItsTextFieldClear() {
        keepTheEditPanelOpenByADiscard()
        assertTheNoticeIsOverTheKeptPanel(EDIT_TEXT_TAG, "idea mia")
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "w933dp-h704dp")
    fun onTheInnerScreenTheNoticeOverTheKeptPanelLeavesItsTextFieldClear() {
        keepTheEditPanelOpenByADiscard()
        assertTheNoticeIsOverTheKeptPanel(EDIT_TEXT_TAG, "idea mia")
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theNoticeOfANewChildKeptOpenIsOverTheScrimToo() {
        launch("- [ ] p", "- [ ] otra")
        rule.onNodeWithText("p").performClick()
        waitFor { count(ACTION_ADD_SUBTASK) == 1 }
        rule.onNodeWithText(ACTION_ADD_SUBTASK).performClick()
        waitFor { countTag(COMPOSER_TEXT_TAG) == 1 }
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("hija")
        val outside = changeOutside("- [ ] p editada fuera", "- [ ] otra")
        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).performClick()
        waitFor { discarded }
        settle()
        assertEquals("the panel of the child stays open", 1, countTag(COMPOSER_TEXT_TAG))

        assertTheNoticeIsOverTheKeptPanel(COMPOSER_TEXT_TAG, "hija")
        assertTrue("nothing is written", file.readBytes().contentEquals(outside))
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theNoticeOfANoteKeptOpenIsOverTheScrimWithItsOwnText() {
        launch("- [ ] antes", "- nota", "- [ ] despues")
        typeInto("nota", "nota mia")
        val outside = changeOutside("- [ ] antes", "- nota editada fuera", "- [ ] despues")
        assertKeptOpenAfter({ rule.onNodeWithTag(EDIT_SAVE_TAG).performClick() }, outside, "nota mia")

        assertTheNoticeIsOverTheKeptPanel(EDIT_TEXT_TAG, "nota mia", notice = NOTE_CHANGED_BANNER_TEXT)
    }
}
