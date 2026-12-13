package dev.tonatiuham.dotmark.ui

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.data.ByteDiff
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.FaultyFileOps
import dev.tonatiuham.dotmark.data.FileOps
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.NioFileOps
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.hasStarted
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_CONFIRM_TAG
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_TEXT_TAG
import dev.tonatiuham.dotmark.ui.sheets.DELETE_CONFIRM_TAG
import dev.tonatiuham.dotmark.ui.sheets.EDIT_SAVE_TAG
import dev.tonatiuham.dotmark.ui.sheets.EDIT_TEXT_TAG
import dev.tonatiuham.dotmark.ui.sheets.FORMAT_LIST_TAG
import dev.tonatiuham.dotmark.ui.sheets.SHEET_SCRIM_TAG
import dev.tonatiuham.dotmark.ui.sheets.TAG_ERROR_TAG
import dev.tonatiuham.dotmark.ui.sheets.TAG_FIELD_TAG
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/**
 * The sheets end to end over real temp files (CRE-01..03, ACT-04, NOTE-02, STATE-01): the composer, the edit sheet, the
 * child composer, the conversion, the delete with its undo and the format fixes write exactly their lines, a failure
 * keeps the sheet open with the text, and a note changed outside is discarded with its own banner.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SheetsFlowTest {
    @get:Rule val rule = createComposeRule()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 2)
    private lateinit var file: File
    private lateinit var container: AppContainer
    private lateinit var viewModel: AppViewModel

    private fun bytesOf(lines: List<String>): ByteArray =
        lines.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)

    /** Opens the app on a journal whose lines are [lines] (under today's heading unless [raw]). */
    private fun launch(vararg lines: String, ops: FileOps = NioFileOps(), raw: Boolean = false) {
        val content = if (raw) lines.toList() else listOf("# 2026", "", dayHeading(today)) + lines
        file = folder.newFile("bujo.md")
        file.writeBytes(bytesOf(content))
        val preferences = InMemoryPreferencesStore()
        val watcher = FakeFileWatcher()
        val repository = testRepository(ops = ops, prefs = preferences, watcher = watcher, debounceMillis = 50)
        runBlocking { repository.setActiveFile(file.absolutePath) }
        container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { today })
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

    private fun waitForNoText(text: String) = waitFor { count(text) == 0 }

    private fun waitForBytes(original: ByteArray) = waitFor { !file.readBytes().contentEquals(original) }

    private fun fileLines(): List<String> = file.readText().removeSuffix("\n").split("\n")

    private fun openComposer() {
        rule.onNodeWithContentDescription("Agregar").performClick()
        waitFor { countTag(COMPOSER_TEXT_TAG) > 0 }
    }

    private fun showScreen(screen: ListScreen) {
        rule.runOnUiThread { viewModel.navigate(Screen.Entries(screen)) }
        rule.waitForIdle()
    }

    /**
     * What TalkBack reaches, read from the nodes Compose gives it: an ancestor with `hideFromAccessibility` does not hide a node
     * (review WR-01).
     */
    private val reached = rule.reachedByTalkBack()

    /** TalkBack reaches nothing that [matcher] matches, nor anything inside it. */
    private fun assertHidden(matcher: SemanticsMatcher) = rule.assertNotReachedByTalkBack(matcher or hasAnyAncestor(matcher))

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun anOpenSheetHidesTheListTheRailAndThePlusFromAccessibilityAndClosingItBringsThemBack() {
        launch("- [ ] a")
        rule.onNodeWithTag(SHELL_LIST_TAG).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.HideFromAccessibility))
        rule.onNodeWithTag(SHELL_LIST_TAG).assert(reached)
        rule.onNodeWithContentDescription("Agregar").assert(reached)

        openComposer()

        rule.onNodeWithTag(SHELL_LIST_TAG).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.HideFromAccessibility))
        assertHidden(hasTestTag(SHELL_LIST_TAG))
        assertHidden(hasContentDescription("Agregar"))
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).assert(reached)

        rule.runOnUiThread { viewModel.closeSheet() }
        waitFor { countTag(COMPOSER_TEXT_TAG) == 0 }
        rule.onNodeWithTag(SHELL_LIST_TAG).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.HideFromAccessibility))
        rule.onNodeWithContentDescription("Agregar").assert(reached)
    }

    @Test
    fun theScrimOfASheetIsAButtonThatSaysItCloses() {
        launch("- [ ] a")
        openComposer()

        val scrim = rule.onNodeWithTag(SHEET_SCRIM_TAG).fetchSemanticsNode().config
        assertEquals(Role.Button, scrim[SemanticsProperties.Role])
        assertEquals("Cerrar", scrim[SemanticsActions.OnClick].label)
    }

    @Test
    fun plusThenTextAndATagWritesTheLineUnderTodaysHeadingAndClosesTheSheet() {
        launch("- [ ] a")
        val original = file.readBytes()

        openComposer()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar")
        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("psico ")
        rule.onNodeWithText("Agregar tarea").performClick()
        waitForBytes(original)

        val diff = ByteDiff.diff(original, file.readBytes())
        assertEquals("nothing is removed", emptyList<Int>(), diff.removed)
        assertEquals(1, diff.added.size)
        assertEquals("- [ ] \$PSICO: llamar", ByteDiff.lines(file.readBytes())[diff.added.single()].trimEnd('\n'))
        assertTrue("under today's heading", fileLines().indexOf(dayHeading(today)) < fileLines().indexOf("- [ ] \$PSICO: llamar"))
        waitFor { countTag(COMPOSER_TEXT_TAG) == 0 }
        waitForText("llamar")
    }

    @Test
    fun aTagCoreRejectsShowsTheErrorAndTheEntryIsCreatedWithoutIt() {
        launch("- [ ] a")
        val original = file.readBytes()

        openComposer()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar")
        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("psico ")
        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("año ")
        rule.onNodeWithTag(TAG_ERROR_TAG, useUnmergedTree = true).assertExists()
        assertTrue("nothing is written yet", file.readBytes().contentEquals(original))
        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).performClick()
        waitForBytes(original)

        val diff = ByteDiff.diff(original, file.readBytes())
        assertEquals("nothing is removed", emptyList<Int>(), diff.removed)
        assertEquals("- [ ] \$PSICO: llamar", ByteDiff.lines(file.readBytes())[diff.added.single()].trimEnd('\n'))
        waitFor { countTag(COMPOSER_TEXT_TAG) == 0 }
    }

    /** A search left in "Tags" is not a tag (ADR-243): neither the entry that is made nor the one that is edited has it. */
    @Test
    fun aSearchLeftInTheTagFieldIsWrittenNowhere() {
        launch("- [ ] a", "- [ ] \$CASA: b")
        val original = file.readBytes()
        openComposer()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("c")
        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("ca")
        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).performClick()
        waitForBytes(original)
        waitFor { countTag(COMPOSER_TEXT_TAG) == 0 }
        assertEquals(listOf("# 2026", "", dayHeading(today), "- [ ] a", "- [ ] \$CASA: b", "- [ ] c"), fileLines())

        val created = file.readBytes()
        rule.onNodeWithText("a").performClick()
        waitFor { countTag(EDIT_TEXT_TAG) > 0 }
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextReplacement("otra")
        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("ca")
        rule.onNodeWithTag(EDIT_SAVE_TAG).performClick()
        waitForBytes(created)
        assertEquals(listOf("# 2026", "", dayHeading(today), "- [ ] otra", "- [ ] \$CASA: b", "- [ ] c"), fileLines())
    }

    @Test
    fun aTextThatIsOnlyATagPrefixWritesNothingAndTheViewModelRefusesTheCallToo() {
        launch("- [ ] a")
        val original = file.readBytes()

        openComposer()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("\$A: ")
        rule.onNodeWithTag(TAG_ERROR_TAG, useUnmergedTree = true).assertExists()
        // Even a call that gets past the sheet writes nothing and leaves the composer open.
        rule.runOnUiThread { viewModel.onCompose(NewEntryKind.TASK, "\$A: ", emptyList()) }
        rule.runOnUiThread { viewModel.onCompose(NewEntryKind.TASK, "llamar", listOf("año")) }
        rule.waitForIdle()
        Thread.sleep(200)
        rule.waitForIdle()

        assertTrue("nothing was written", file.readBytes().contentEquals(original))
        assertEquals(1, countTag(COMPOSER_TEXT_TAG))
        assertFalse(viewModel.busy.value)
    }

    @Test
    fun switchingToNotaAndConfirmingWritesAPlainNoteThatShowsInNotas() {
        launch("- [ ] a")
        val original = file.readBytes()

        openComposer()
        rule.onNode(hasText("Nota") and isSelectable()).performClick()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("idea")
        rule.onNodeWithText("Agregar nota").performClick()
        waitForBytes(original)

        assertTrue("- idea" in fileLines())
        waitFor { countTag(COMPOSER_TEXT_TAG) == 0 }
        showScreen(ListScreen.NOTAS)
        waitForText("idea")
    }

    /** Adds one entry with [create] and checks that the file gained exactly [line], and lost nothing. Returns the new lines. */
    private fun assertAddsExactly(line: String, create: () -> Unit): List<String> {
        val before = file.readBytes()
        create()
        waitForBytes(before)
        val diff = ByteDiff.diff(before, file.readBytes())
        assertEquals("$line: nothing is removed", emptyList<Int>(), diff.removed)
        assertEquals("$line: one line is added", 1, diff.added.size)
        assertEquals(line, ByteDiff.lines(file.readBytes())[diff.added.single()].trimEnd('\n'))
        waitFor { countTag(COMPOSER_TEXT_TAG) == 0 }
        return fileLines()
    }

    /** ADR-252: the panel "Crear" is only presentation; what it writes is the line of before, for every kind. */
    @Test
    fun thePanelCrearWritesExactlyTheLinesOfBeforeForATaskANoteTagsAndAChild() {
        launch("- [ ] p")

        assertAddsExactly("- [ ] llamar") {
            openComposer()
            rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar")
            rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).performClick()
        }
        assertAddsExactly("- [ ] \$PSICO: \$CASA: pagar") {
            openComposer()
            rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("pagar")
            rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("psico casa ")
            rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).performClick()
        }
        assertAddsExactly("- \$IDEAS: idea") {
            openComposer()
            rule.onNode(hasText("Nota") and isSelectable()).performClick()
            rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("idea")
            rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("ideas ")
            rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).performClick()
        }
        val lines = assertAddsExactly("\t- [ ] \$CASA: hija") {
            rule.onNodeWithText("p").performClick()
            waitFor { count("Añadir subtarea") > 0 }
            rule.onNodeWithText("Añadir subtarea").performClick()
            waitFor { countTag(COMPOSER_TEXT_TAG) > 0 }
            rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("hija")
            rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("casa ")
            rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).performClick()
        }
        assertEquals("the child is right after its parent", "\t- [ ] \$CASA: hija", lines[lines.indexOf("- [ ] p") + 1])
        assertEquals(
            listOf("# 2026", "", dayHeading(today), "- [ ] p"),
            lines.take(4),
        )
    }

    @Test
    fun twoQuickTapsOnAgregarTareaWriteExactlyOneEntry() {
        launch("- [ ] a")
        val original = file.readBytes()

        openComposer()
        // Both taps reach the view model before the first write answers, as two quick taps would.
        rule.runOnUiThread {
            viewModel.onCompose(NewEntryKind.TASK, "una vez", emptyList())
            viewModel.onCompose(NewEntryKind.TASK, "una vez", emptyList())
        }
        waitForBytes(original)
        waitFor { countTag(COMPOSER_TEXT_TAG) == 0 }

        assertEquals(1, fileLines().count { it == "- [ ] una vez" })
        assertEquals(1, ByteDiff.diff(original, file.readBytes()).added.size)
    }

    @Test
    fun anExternalChangeWhileTheComposerIsOpenKeepsTheTextAndTheInsertionKeepsTheOtherLines() {
        launch("- [ ] a")
        openComposer()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("mi texto")
        // An editor outside the app appends a task while the composer is open.
        val external = bytesOf(listOf("# 2026", "", dayHeading(today), "- [ ] a", "- [ ] externa"))
        file.writeBytes(external)
        rule.waitForIdle()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).assertTextContains("mi texto")

        rule.onNodeWithText("Agregar tarea").performClick()
        waitFor { fileLines().contains("- [ ] mi texto") }

        val lines = fileLines()
        assertTrue("the external line is still there", "- [ ] externa" in lines)
        val diff = ByteDiff.diff(external, file.readBytes())
        assertEquals(emptyList<Int>(), diff.removed)
        assertEquals(1, diff.added.size)
    }

    @Test
    fun savingAnEditedChildKeepsItsIndentationAndCheckboxAndChangesOnlyThatLine() {
        launch("- [ ] a", "\t- [ ] b")
        val original = file.readBytes()

        rule.onNodeWithText("b").performClick()
        waitFor { countTag(EDIT_TEXT_TAG) > 0 }
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextClearance()
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextInput("nuevo")
        rule.onNodeWithTag(EDIT_SAVE_TAG).performClick()
        waitForBytes(original)

        val diff = ByteDiff.diff(original, file.readBytes())
        assertEquals(1, diff.removed.size)
        assertEquals(1, diff.added.size)
        assertEquals("\t- [ ] b", ByteDiff.lines(original)[diff.removed.single()].trimEnd('\n'))
        assertEquals("\t- [ ] nuevo", ByteDiff.lines(file.readBytes())[diff.added.single()].trimEnd('\n'))
        waitFor { countTag(EDIT_TEXT_TAG) == 0 }
    }

    @Test
    fun aFailedSaveKeepsTheSheetOpenWithTheTextAndShowsTheFailureNotice() {
        val faulty = FaultyFileOps()
        launch("- [ ] a", ops = faulty)
        val original = file.readBytes()

        rule.onNodeWithText("a").performClick()
        waitFor { countTag(EDIT_TEXT_TAG) > 0 }
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextClearance()
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextInput("nuevo")
        faulty.failAt = FaultyFileOps.FailPoint.TEMP_WRITE
        rule.onNodeWithTag(EDIT_SAVE_TAG).performClick()

        waitForText("No se pudo guardar el cambio. El archivo no se modificó.")
        rule.onNodeWithTag(EDIT_TEXT_TAG).assertTextContains("nuevo")
        assertTrue(file.readBytes().contentEquals(original))
        assertFalse("the busy flag is released so the user can try again", viewModel.busy.value)
    }

    @Test
    fun anadirSubtareaInsertsTheChildOneLevelDeeperRightAfterTheParent() {
        launch("- [ ] p", "- [ ] otra")
        val original = file.readBytes()

        rule.onNodeWithText("p").performClick()
        waitFor { count("Añadir subtarea") > 0 }
        rule.onNodeWithText("Añadir subtarea").performClick()
        waitFor { countTag(COMPOSER_TEXT_TAG) > 0 }
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("hija")
        rule.runOnUiThread {
            viewModel.onCompose(NewEntryKind.TASK, "hija", emptyList())
            viewModel.onCompose(NewEntryKind.TASK, "hija", emptyList())
        }
        waitForBytes(original)

        val lines = fileLines()
        assertEquals("right after the parent, one unit deeper", "\t- [ ] hija", lines[lines.indexOf("- [ ] p") + 1])
        assertEquals("exactly one child", 1, lines.count { it == "\t- [ ] hija" })
        assertEquals(1, ByteDiff.diff(original, file.readBytes()).added.size)
    }

    @Test
    fun convertirEnTareaTurnsTheNoteIntoATaskAndItLeavesNotas() {
        launch("- idea")
        showScreen(ListScreen.NOTAS)
        waitForText("idea")
        val original = file.readBytes()

        rule.onNodeWithText("idea").performClick()
        waitFor { count("Convertir en tarea") > 0 }
        rule.onNodeWithText("Convertir en tarea").performClick()
        waitForBytes(original)

        assertTrue("- [ ] idea" in fileLines())
        assertTrue("- idea" !in fileLines())
        val diff = ByteDiff.diff(original, file.readBytes())
        assertEquals("only the checkbox is inserted in that one line", 1, diff.removed.size)
        assertEquals(1, diff.added.size)
        waitForNoText("idea")
        waitForText("Convertida en tarea")

        rule.onNodeWithText("Deshacer").performClick()
        waitFor { file.readBytes().contentEquals(original) }
    }

    /** Two taps on the button that says [text], the second before the first has had any effect. */
    private fun tapTwice(text: String) {
        val tap = checkNotNull(rule.onNodeWithText(text).fetchSemanticsNode().config[SemanticsActions.OnClick].action)
        rule.runOnUiThread {
            tap()
            tap()
        }
    }

    /** Changes the open panel of "idea" to "idea nueva" with the tag PSICO, taps [button] twice, and undoes it once. */
    private fun assertConvertsWhatWasTypedOnce(button: String, notice: String, line: String) {
        val original = file.readBytes()
        rule.onNodeWithText("idea").performClick()
        waitFor { countTag(EDIT_TEXT_TAG) > 0 }
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextReplacement("idea nueva")
        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("psico ")
        tapTwice(button)
        waitForBytes(original)
        waitForText(notice)

        assertEquals(listOf("# 2026", "", dayHeading(today), "- [ ] antes", line, "- [ ] otra"), fileLines())
        rule.onNodeWithText("Deshacer").performClick()
        waitFor { file.readBytes().contentEquals(original) }
        rule.waitForIdle()
        assertEquals("there was only one write to undo", 0, count("Deshacer"))
    }

    @Test
    fun anEditedNoteIsConvertedWithItsNewTextAndTagInOneWriteAndOneDeshacer() {
        launch("- [ ] antes", "- idea", "- [ ] otra")
        showScreen(ListScreen.NOTAS)
        waitForText("idea")
        assertConvertsWhatWasTypedOnce("Convertir en tarea", "Convertida en tarea", "- [ ] \$PSICO: idea nueva")
    }

    @Test
    fun anEditedTaskIsConvertedWithItsNewTextAndTagInOneWriteAndOneDeshacer() {
        launch("- [ ] antes", "- [ ] idea", "- [ ] otra")
        assertConvertsWhatWasTypedOnce("Convertir en nota", "Convertida en nota", "- \$PSICO: idea nueva")
    }

    /** "Convertir en nota" of the open task "idea" with [text] as its text fails: nothing is written or lost. */
    private fun assertConversionFails(text: String, beforeTap: () -> Unit = {}) {
        val original = file.readBytes()
        rule.onNodeWithText("idea").performClick()
        waitFor { countTag(EDIT_TEXT_TAG) > 0 }
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextReplacement(text)
        beforeTap()

        tapTwice("Convertir en nota")

        waitForText("No se pudo guardar el cambio. El archivo no se modificó.")
        rule.onNodeWithTag(EDIT_TEXT_TAG).assertTextContains(text)
        assertTrue(file.readBytes().contentEquals(original))
        assertEquals(0, count("Deshacer"))
        assertFalse("it can be tried again", viewModel.busy.value)
    }

    @Test
    fun aConversionThatCannotBeWrittenKeepsTheSheetOpenWithTheTextAndShowsTheFailureNotice() {
        val faulty = FaultyFileOps()
        launch("- [ ] idea", ops = faulty)
        assertConversionFails("nueva") { faulty.failAt = FaultyFileOps.FailPoint.TEMP_WRITE }
    }

    @Test
    fun aConversionThatWouldReadAsATaskWritesNothingAndKeepsTheSheetOpen() {
        launch("- [ ] idea")
        assertConversionFails("[x] algo")
    }

    @Test
    fun aTaskChangedOutsideIsNotConvertedAndVerQuePasoNamesTheButton() {
        launch("- [ ] idea")
        rule.onNodeWithText("idea").performClick()
        waitFor { countTag(EDIT_TEXT_TAG) > 0 }
        val rewritten = bytesOf(listOf("# 2026", "", dayHeading(today), "- [ ] idea editada fuera"))
        file.writeBytes(rewritten)

        tapTwice("Convertir en nota")

        waitForText("Ver qué pasó")
        // ADR-257 (c): only the line of "idea" changed in its day, so the panel stays open over it, with what was typed.
        waitFor { viewModel.editTarget.value?.row?.text == "idea editada fuera" }
        assertEquals(1, countTag(EDIT_TEXT_TAG))
        assertEquals("idea", rule.onNodeWithTag(EDIT_TEXT_TAG).fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
        assertTrue("nothing was written", file.readBytes().contentEquals(rewritten))
        rule.runOnUiThread { viewModel.closeSheet() }
        waitFor { countTag(EDIT_TEXT_TAG) == 0 }
        assertTrue("nothing was written", file.readBytes().contentEquals(rewritten))
        assertEquals(0, count("Convertir en nota"))
        rule.onNodeWithText("Ver qué pasó").performClick()
        waitForText("Convertir en nota")
        rule.onNodeWithText("- [ ] idea editada fuera").assertExists()
    }

    @Test
    fun convertirEnNotaTurnsThePendingTaskIntoANoteAndDeshacerRestoresTheBytes() {
        launch("- [ ] antes", "- [ ] \$CASA: idea", "\t- [ ] hija", "- [ ] otra")
        val original = file.readBytes()

        rule.onNodeWithText("idea").performClick()
        waitFor { count("Convertir en nota") > 0 }
        rule.onNodeWithText("Convertir en nota").performClick()
        waitForBytes(original)

        val diff = ByteDiff.diff(original, file.readBytes())
        assertEquals("only the line of the task changes", diff.removed, diff.added)
        assertEquals("- [ ] \$CASA: idea", ByteDiff.lines(original)[diff.removed.single()].trimEnd('\n'))
        assertEquals("- \$CASA: idea", ByteDiff.lines(file.readBytes())[diff.added.single()].trimEnd('\n'))
        waitFor { countTag(EDIT_TEXT_TAG) == 0 }
        waitForText("Convertida en nota")

        rule.onNodeWithText("Deshacer").performClick()
        waitFor { file.readBytes().contentEquals(original) }
    }

    // ---- Deleting asks first ----

    /** "Borrar" of the open edit panel, which opens the confirmation. */
    private fun askToDelete() {
        waitFor { count("Borrar") == 1 }
        rule.onNodeWithText("Borrar").performClick()
        waitFor { countTag(DELETE_CONFIRM_TAG) == 1 }
    }

    /** "Borrar" of the confirmation. */
    private fun confirmDelete() = rule.onNodeWithTag(DELETE_CONFIRM_TAG).performClick()

    /** The edit panel of the row that says [text]. */
    private fun openEntry(text: String) {
        // The first rows start under the circles' room (ADR-247): the row is brought into view first.
        rule.onNodeWithTag(SHELL_LIST_TAG).performScrollToNode(hasText(text))
        rule.waitForIdle()
        rule.onNode(hasText(text) and hasClickAction() and hasAnyAncestor(hasTestTag(SHELL_LIST_TAG))).performClick()
        waitFor { countTag(EDIT_TEXT_TAG) == 1 }
    }

    /** The confirmation of the row that says [text] asks [question] and says [children]; what it says is what goes. */
    private fun assertAsks(text: String, question: String, children: String?, gone: List<String>) {
        val original = file.readBytes()
        val sentences = listOf("También se borrará su hija.") + (0..9).map { "También se borrarán sus $it hijas." }
        openEntry(text)
        askToDelete()

        rule.onNodeWithText(question).assertExists()
        assertEquals("$text: what it says of its children", listOfNotNull(children), sentences.filter { count(it) > 0 })
        assertTrue("$text: asking writes nothing", file.readBytes().contentEquals(original))

        confirmDelete()
        waitForBytes(original)
        val diff = ByteDiff.diff(original, file.readBytes())
        assertEquals("$text: what goes", gone, diff.removed.map { ByteDiff.lines(original)[it].trimEnd('\n') })
        assertEquals("$text: nothing comes", emptyList<Int>(), diff.added)
        waitFor { countTag(EDIT_TEXT_TAG) == 0 && countTag(DELETE_CONFIRM_TAG) == 0 }
        waitForText("Entrada borrada")
        rule.onNodeWithText("Deshacer").performClick()
        waitFor { file.readBytes().contentEquals(original) }
        waitForText(text)
    }

    @Test
    fun borrarAsksAndSaysHowManyGoWithATaskAndTheyAreTheOnesThatGo() {
        launch(
            "- [ ] sola", "- [ ] madre", "\t- [ ] u", "- [ ] abuela", "\t- [ ] t", "\t\t- [ ] nieta", "texto suelto", "\t- una nota", "- [ ] otra",
        )
        assertAsks("sola", "¿Borrar esta tarea?", null, listOf("- [ ] sola"))
        assertAsks("madre", "¿Borrar esta tarea?", "También se borrará su hija.", listOf("- [ ] madre", "\t- [ ] u"))
        // All of them, and not only those right under it; a line that is not an entry stays (ADR-084).
        assertAsks(
            "abuela", "¿Borrar esta tarea?", "También se borrarán sus 3 hijas.",
            listOf("- [ ] abuela", "\t- [ ] t", "\t\t- [ ] nieta", "\t- una nota"),
        )
    }

    @Test
    fun borrarAsksAboutANoteByItsName() {
        launch("- idea", "\t- detalle", "- sola", "- [ ] a")
        showScreen(ListScreen.NOTAS)
        waitForText("idea")
        assertAsks("idea", "¿Borrar esta nota?", "También se borrará su hija.", listOf("- idea", "\t- detalle"))
        assertAsks("sola", "¿Borrar esta nota?", null, listOf("- sola"))
    }

    @Test
    fun notDeletingWritesNothingAndLeavesThePanelAsItWasTyped() {
        launch("- [ ] \$CASA: idea", "\t- [ ] hija", "- [ ] otra")
        val original = file.readBytes()
        openEntry("idea")
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextReplacement("idea nueva")
        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("psico ")
        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("cas")

        val ways = listOf<Pair<String, () -> Unit>>(
            "Dejar como está" to { rule.onNodeWithText("Dejar como está").performClick() },
            "back" to { rule.runOnUiThread { viewModel.onBack() } },
            "the scrim" to {
                rule.onAllNodesWithTag(SHEET_SCRIM_TAG).onLast().performTouchInput {
                    down(topCenter)
                    up()
                }
            },
        )
        for ((way, leave) in ways) {
            askToDelete()
            leave()
            waitFor { countTag(DELETE_CONFIRM_TAG) == 0 }
            rule.onNodeWithTag(EDIT_TEXT_TAG).assertTextContains("idea nueva")
            rule.onNodeWithTag(TAG_FIELD_TAG).assertTextContains("cas")
            assertTrue("$way writes nothing", file.readBytes().contentEquals(original))
        }

        rule.onNodeWithTag(EDIT_SAVE_TAG).performClick()
        waitForBytes(original)
        assertEquals(
            listOf("# 2026", "", dayHeading(today), "- [ ] \$CASA: \$PSICO: idea nueva", "\t- [ ] hija", "- [ ] otra"),
            fileLines(),
        )
    }

    @Test
    fun aDeleteThatCannotBeWrittenKeepsBothOpenAndShowsTheFailureNotice() {
        val faulty = FaultyFileOps()
        launch("- [ ] p", "\t- [ ] c", ops = faulty)
        val original = file.readBytes()
        openEntry("p")
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextReplacement("otra cosa")
        askToDelete()
        faulty.failAt = FaultyFileOps.FailPoint.TEMP_WRITE

        confirmDelete()

        waitForText("No se pudo guardar el cambio. El archivo no se modificó.")
        assertTrue(file.readBytes().contentEquals(original))
        assertEquals(0, count("Deshacer"))
        rule.onNodeWithText("¿Borrar esta tarea?").assertExists()
        rule.onNodeWithTag(EDIT_TEXT_TAG).assertTextContains("otra cosa")
        assertFalse("it can be tried again", viewModel.busy.value)
    }

    /** The confirmation said two lines, and now they would be three (T-05.1-35). */
    @Test
    fun aChildAddedOutsideMeanwhileDiscardsTheDeleteAndVerQuePasoIsOffered() {
        launch("- [ ] p", "\t- [ ] c", "- [ ] otra")
        openEntry("p")
        askToDelete()
        rule.onNodeWithText("También se borrará su hija.").assertExists()
        val outside = bytesOf(listOf("# 2026", "", dayHeading(today), "- [ ] p", "\t- [ ] c", "\t- [ ] nueva", "- [ ] otra"))
        file.writeBytes(outside)

        confirmDelete()

        waitForText("Ver qué pasó")
        waitFor { countTag(EDIT_TEXT_TAG) == 0 && countTag(DELETE_CONFIRM_TAG) == 0 }
        assertTrue("nothing is deleted", file.readBytes().contentEquals(outside))
        assertEquals(0, count("Deshacer"))
    }

    @Test
    fun openingAnotherFileClosesTheConfirmationAndThePanelAndDeletesNothing() {
        launch("- [ ] p", "\t- [ ] c")
        val original = file.readBytes()
        val other = folder.newFile("otro.md").also { it.writeBytes(original) }
        openEntry("p")
        askToDelete()

        rule.runOnUiThread { viewModel.onPanelRecent(other.absolutePath) }
        waitFor { viewModel.activePath.value == other.absolutePath && countTag(EDIT_TEXT_TAG) == 0 && countTag(DELETE_CONFIRM_TAG) == 0 }
        rule.runOnUiThread { viewModel.onConfirmDelete() }
        rule.waitForIdle()
        Thread.sleep(200)

        assertTrue(file.readBytes().contentEquals(original))
        assertTrue(other.readBytes().contentEquals(original))
    }

    /** Whatever closes the panel of the entry closes its confirmation: what it asks about is no longer there. */
    @Test
    fun theConfirmationGoesWithItsPanel() {
        launch("- [ ] p", "- [ ] otra")
        val original = file.readBytes()
        val leaving = listOf<Pair<String, () -> Unit>>(
            "closing the panel" to { viewModel.closeSheet() },
            "adding a child" to { viewModel.openChildComposer(NewEntryKind.TASK) },
        )
        for ((way, leave) in leaving) {
            openEntry("p")
            askToDelete()
            rule.runOnUiThread { leave() }
            waitFor { countTag(DELETE_CONFIRM_TAG) == 0 && countTag(EDIT_TEXT_TAG) == 0 }
            rule.runOnUiThread {
                viewModel.onConfirmDelete()
                viewModel.closeSheet()
            }
            waitFor { countTag(COMPOSER_TEXT_TAG) == 0 }
            assertTrue("$way deletes nothing", file.readBytes().contentEquals(original))
        }
    }

    /** While another write of the panel runs, its "Borrar" asks nothing: that write closes the panel. */
    @Test
    fun borrarAsksNothingWhileThePanelIsBeingSaved() {
        launch("- [ ] p", "- [ ] otra")
        val original = file.readBytes()
        openEntry("p")
        rule.runOnUiThread {
            viewModel.onSaveEdit("nueva", emptyList())
            viewModel.onDelete()
            assertEquals(null, viewModel.deleteConfirm.value)
        }
        waitForBytes(original)
        assertEquals(listOf("# 2026", "", dayHeading(today), "- [ ] nueva", "- [ ] otra"), fileLines())
    }

    @Test
    fun borrarRemovesTheEntryAndItsChildrenAndDeshacerRestoresTheBytes() {
        launch("- [ ] p", "\t- [ ] c1", "\t- [ ] c2", "- [ ] otra")
        val original = file.readBytes()

        rule.onNodeWithText("p").performClick()
        askToDelete()
        confirmDelete()
        waitForBytes(original)

        val lines = fileLines()
        assertTrue("the three lines are gone", "- [ ] p" !in lines && "\t- [ ] c1" !in lines && "\t- [ ] c2" !in lines)
        assertTrue("the neighbour stays", "- [ ] otra" in lines)
        assertEquals(3, ByteDiff.diff(original, file.readBytes()).removed.size)
        waitFor { countTag(EDIT_TEXT_TAG) == 0 && countTag(DELETE_CONFIRM_TAG) == 0 }
        waitForText("Entrada borrada")
        rule.onNodeWithText("Deshacer").assertExists()

        rule.onNodeWithText("Deshacer").performClick()
        waitFor { file.readBytes().contentEquals(original) }
    }

    @Test
    fun theUndoNoticeIsDrawnBelowTheScrimWhileASheetIsOpen() {
        launch("- [ ] p", "- [ ] otra")
        val original = file.readBytes()
        rule.onNodeWithText("p").performClick()
        askToDelete()
        confirmDelete()
        waitForBytes(original)
        waitForText("Deshacer")
        val afterDelete = file.readBytes()

        // UI-SPEC "Shell" layer order: the undo notice is drawn before the scrim and the sheets, so a tap on it while a sheet
        // is open reaches the sheet or the scrim and never the notice (user decision, point 49 of plan 04-14).
        openComposer()
        rule.onNodeWithText("Deshacer").performClick()
        rule.waitForIdle()
        Thread.sleep(500)
        rule.waitForIdle()
        assertTrue("the tap did not reach the notice: nothing was undone", file.readBytes().contentEquals(afterDelete))
        assertEquals("the notice is still offered", 1, count("Deshacer"))

        // Once the sheet is closed the notice is on top of the list again and works.
        rule.runOnUiThread { viewModel.closeSheet() }
        waitFor { countTag(COMPOSER_TEXT_TAG) == 0 }
        rule.onNodeWithText("Deshacer").performClick()
        waitFor { file.readBytes().contentEquals(original) }
    }

    @Test
    fun theFormatListFixesAHeadingOnlyAfterTheConfirmation() {
        launch("# 2026", "", "## 1.Dic.Mar", "- [ ] a", raw = true)
        waitForText("Revisar")
        rule.onNodeWithText("Revisar").performClick()
        waitForText("Problemas de formato")
        val original = file.readBytes()

        rule.onNodeWithText("Corregir").performClick()
        waitForText("Se cambiará «## 1.Dic.Mar» por «## 01.Dic.Mar».")
        assertTrue("nothing is written before the confirmation", file.readBytes().contentEquals(original))

        rule.onNodeWithText("Dejar como está").performClick()
        waitForNoText("Se cambiará «## 1.Dic.Mar» por «## 01.Dic.Mar».")
        assertTrue("Dejar como está writes nothing", file.readBytes().contentEquals(original))

        rule.onNodeWithText("Corregir").performClick()
        waitForText("Corregir encabezado")
        rule.onNodeWithText("Corregir encabezado").performClick()
        waitForBytes(original)

        val diff = ByteDiff.diff(original, file.readBytes())
        assertEquals(1, diff.removed.size)
        assertEquals(1, diff.added.size)
        assertEquals("## 01.Dic.Mar", ByteDiff.lines(file.readBytes())[diff.added.single()].trimEnd('\n'))
        assertEquals("no Deshacer after a format fix", 0, count("Deshacer"))
    }

    @Test
    fun aHeadingThatCannotBeFixedShowsTheReasonAndOffersNoFix() {
        launch("# 2026", "", "## 31.Feb.Lun", "- [ ] a", raw = true)
        waitForText("Revisar")
        rule.onNodeWithText("Revisar").performClick()
        waitForText("Problemas de formato")
        val original = file.readBytes()

        rule.onNodeWithText("Corregir").performClick()

        waitForText("No se puede corregir: el mes no se lee o la fecha no existe.")
        assertEquals(0, count("Corregir encabezado"))
        assertTrue(file.readBytes().contentEquals(original))
    }

    @Test
    fun aNoteChangedOutsideIsDiscardedWithItsOwnBannerAndTheSaveWritesNothing() {
        launch("- idea")
        showScreen(ListScreen.NOTAS)
        waitForText("idea")
        rule.onNodeWithText("idea").performClick()
        waitFor { countTag(EDIT_TEXT_TAG) > 0 }
        // An editor outside the app rewrites the note while its sheet is open.
        val rewritten = bytesOf(listOf("# 2026", "", dayHeading(today), "- idea editada fuera"))
        file.writeBytes(rewritten)
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextClearance()
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextInput("mi cambio")

        rule.onNodeWithTag(EDIT_SAVE_TAG).performClick()

        waitForText("La nota cambió por fuera; se recargó la lista.")
        assertEquals("not the generic discard text", 0, count("No se aplicó el cambio: el archivo cambió mientras tanto."))
        assertTrue("the save wrote nothing", file.readBytes().contentEquals(rewritten))
        // ADR-257 (c): only the line of the note changed in its day, so the panel stays open over it, with what was typed.
        waitFor { viewModel.editTarget.value?.row?.text == "idea editada fuera" }
        assertEquals(1, countTag(EDIT_TEXT_TAG))
        assertEquals("mi cambio", rule.onNodeWithTag(EDIT_TEXT_TAG).fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
        Thread.sleep(500)
        rule.waitForIdle()
        assertTrue("still nothing is written", file.readBytes().contentEquals(rewritten))
    }

    @Test
    fun backClosesAnOpenSheetBeforeLeavingTheScreen() {
        launch("- idea")
        showScreen(ListScreen.NOTAS)
        openComposer()

        val consumed = rule.runOnUiThread { viewModel.onBack() }

        assertTrue(consumed)
        waitFor { countTag(COMPOSER_TEXT_TAG) == 0 }
        assertEquals("the screen did not change", Screen.Entries(ListScreen.NOTAS), viewModel.screen.value)
    }

    @Test
    fun theComposerCreatesTodaysHeadingWhenTheFileHasNoneForToday() {
        val yesterday = today.minusDays(1)
        launch("# 2026", "", dayHeading(yesterday), "- [ ] a", raw = true)
        val original = file.readBytes()

        openComposer()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("de hoy")
        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).performClick()
        waitForBytes(original)

        val lines = fileLines()
        assertEquals("the new heading comes right before the entry", dayHeading(today), lines[lines.indexOf("- [ ] de hoy") - 1])
        assertEquals("nothing is removed", emptyList<Int>(), ByteDiff.diff(original, file.readBytes()).removed)
    }

    @Test
    fun borrarOnANoteRemovesItAndItsChildNotesAndDeshacerRestoresTheBytes() {
        launch("- idea", "\t- detalle", "- [ ] a")
        showScreen(ListScreen.NOTAS)
        waitForText("idea")
        val original = file.readBytes()

        rule.onNodeWithText("idea").performClick()
        askToDelete()
        confirmDelete()
        waitForBytes(original)

        val lines = fileLines()
        assertTrue("- idea" !in lines && "\t- detalle" !in lines)
        assertTrue("- [ ] a" in lines)
        assertEquals(2, ByteDiff.diff(original, file.readBytes()).removed.size)
        waitForText("Entrada borrada")

        rule.onNodeWithText("Deshacer").performClick()
        waitFor { file.readBytes().contentEquals(original) }
    }

    @Test
    fun corregirOnAMalformedEntryOffersBothFixesAndHoistingRewritesOnlyThatLine() {
        launch("- [ ] a", " - [ ] mal")
        val original = file.readBytes()

        rule.onNodeWithText("mal").performClick()
        waitForText("Pasar a nivel superior")
        rule.onNodeWithText("Hacer subtarea de la anterior").assertExists()
        rule.onNodeWithText("Pasar a nivel superior").performClick()
        waitForBytes(original)

        val diff = ByteDiff.diff(original, file.readBytes())
        assertEquals(1, diff.removed.size)
        assertEquals(1, diff.added.size)
        assertEquals(" - [ ] mal", ByteDiff.lines(original)[diff.removed.single()].trimEnd('\n'))
        assertEquals("- [ ] mal", ByteDiff.lines(file.readBytes())[diff.added.single()].trimEnd('\n'))
        assertEquals("no Deshacer after a format fix", 0, count("Deshacer"))
    }

    @Test
    fun theFormatListOffersTheTwoFixesOfAMalformedEntryAndChildOfPreviousIndentsOneUnit() {
        launch("- [ ] a", " - [ ] mal")
        waitForText("Revisar")
        rule.onNodeWithText("Revisar").performClick()
        waitForText("Problemas de formato")
        val original = file.readBytes()

        // The list row, not the badge of the entry behind the sheet.
        rule.onNode(hasText("Corregir") and hasAnyAncestor(hasTestTag(FORMAT_LIST_TAG))).performClick()
        waitForText("Hacer subtarea de la anterior")
        rule.onNodeWithText("Pasar a nivel superior").assertExists()
        rule.onNodeWithText("Hacer subtarea de la anterior").performClick()
        waitForBytes(original)

        val diff = ByteDiff.diff(original, file.readBytes())
        assertEquals(1, diff.removed.size)
        assertEquals(1, diff.added.size)
        assertEquals("\t- [ ] mal", ByteDiff.lines(file.readBytes())[diff.added.single()].trimEnd('\n'))
    }
}
