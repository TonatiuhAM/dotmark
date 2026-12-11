package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.onLast
import dev.tonatiuham.dotmark.data.ByteDiff
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.hasStarted
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.ui.layout.CONTENT_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.sheets.ACTION_FIX
import dev.tonatiuham.dotmark.ui.sheets.ACTION_FIX_HEADING
import dev.tonatiuham.dotmark.ui.sheets.FIX_ALL_CONFIRM_TAG
import dev.tonatiuham.dotmark.ui.sheets.FIX_ALL_SHEET_TAG
import dev.tonatiuham.dotmark.ui.sheets.FIX_CHILD
import dev.tonatiuham.dotmark.ui.sheets.FIX_HOIST
import dev.tonatiuham.dotmark.ui.sheets.FORMAT_FIX_ALL_TAG
import dev.tonatiuham.dotmark.ui.sheets.FORMAT_LIST_TAG
import dev.tonatiuham.dotmark.ui.sheets.SHEET_SCRIM_TAG
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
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
 * "Corregir todo" end to end over real temporary files (C-03, ADR-210, EDIT-04, STATE-01): the action shows only when
 * something can be fixed, the confirmation lists every change, one confirmed write changes only the listed lines and
 * offers no "Deshacer", a file that changed meanwhile writes nothing and "Ver qué pasó" names the action, and the
 * confirmation follows back, the content pane (ADR-194) and a fold like the other sheets. Any fix started from the list
 * that is discarded closes the list, so "Ver qué pasó" can be tapped (ADR-221, ADR-232).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w933dp-h704dp")
class FormatFixAllTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 2)
    private lateinit var file: File
    private lateinit var viewModel: AppViewModel
    private lateinit var restoration: StateRestorationTester
    private var layout by mutableStateOf(PaneLayout.ONE)

    /** Two fixable entries below an entry, one right under a fixable heading, and one heading that cannot be fixed. */
    private val fourProblems = listOf(
        "# 2026", "", "## 04.Dic.Vie",
        "- [ ] uno", "    - [ ] hija", "- [ ] dos", "  - [ ] torcida",
        "## 1.dic.mar", " - [ ] huerfana",
        "## 1.Oc.Mar",
    )

    private fun bytesOf(lines: List<String>): ByteArray =
        lines.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)

    private fun launch(lines: List<String> = fourProblems) {
        file = folder.newFile("bujo.md")
        file.writeBytes(bytesOf(lines))
        val preferences = InMemoryPreferencesStore()
        val watcher = FakeFileWatcher()
        val repository = testRepository(prefs = preferences, watcher = watcher, debounceMillis = 50)
        runBlocking { repository.setActiveFile(file.absolutePath) }
        val container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { today })
        viewModel = AppViewModel(container)
        restoration = StateRestorationTester(rule)
        restoration.setContent { AppRoot(viewModel, paneLayout = layout) }
        waitFor { count(SHELL_TITLE_TAG) > 0 && repository.hasStarted(watcher) }
    }

    private fun count(tag: String) = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    private fun countText(text: String) = rule.onAllNodesWithText(text).fetchSemanticsNodes().size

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

    private fun openList() {
        waitFor { countText("Revisar") > 0 }
        rule.onNodeWithText("Revisar").performClick()
        waitFor { count(FORMAT_LIST_TAG) > 0 }
    }

    private fun openFixAll() {
        openList()
        waitFor { count(FORMAT_FIX_ALL_TAG) > 0 }
        rule.onNodeWithTag(FORMAT_FIX_ALL_TAG).performClick()
        waitFor { count(FIX_ALL_SHEET_TAG) > 0 }
    }

    private fun inSheet(matcher: SemanticsMatcher) = matcher and hasAnyAncestor(hasTestTag(FIX_ALL_SHEET_TAG))

    private fun hasPaneTitle(title: String) =
        SemanticsMatcher("has the pane title $title") { it.config.getOrNull(SemanticsProperties.PaneTitle) == title }

    private fun paneBounds(title: String): Rect = rule.onNode(hasPaneTitle(title)).fetchSemanticsNode().boundsInRoot

    private fun bounds(tag: String): Rect = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun onePx() = rule.density.density

    private fun fileLines(): List<String> = String(file.readBytes(), Charsets.UTF_8).removeSuffix("\n").split("\n")

    private val expectedAfterFixAll = listOf(
        "# 2026", "", "## 04.Dic.Vie",
        "- [ ] uno", "    - [ ] hija", "- [ ] dos", "    - [ ] torcida",
        "## 01.Dic.Mar", "- [ ] huerfana",
        "## 1.Oc.Mar",
    )

    @Test
    fun theListOffersCorregirTodoAndTheSheetListsEveryChangeWithoutWriting() {
        launch()
        val original = file.readBytes()

        openFixAll()

        rule.onNode(hasPaneTitle("Corregir todo")).assertExists()
        rule.onNode(inSheet(hasText("«## 1.dic.mar» → «## 01.Dic.Mar»"))).assertExists()
        rule.onNode(inSheet(hasText("- [ ] torcida") and hasText("Hacer subtarea de la anterior"))).assertExists()
        rule.onNode(inSheet(hasText("- [ ] huerfana") and hasText("Pasar a nivel superior"))).assertExists()
        assertEquals("the heading that cannot be fixed is not listed", 0,
            rule.onAllNodes(inSheet(hasText("## 1.Oc.Mar", substring = true))).fetchSemanticsNodes().size)
        assertTrue("the per-problem Corregir stays in the list", countText("Corregir") > 0)
        assertArrayEquals("opening the confirmation writes nothing", original, file.readBytes())
    }

    @Test
    fun confirmingWritesOnlyTheThreeLinesKeepsTheListOpenWithTheUnfixableHeadingAndOffersNoUndo() {
        launch()
        val original = file.readBytes()
        openFixAll()

        rule.onNodeWithTag(FIX_ALL_CONFIRM_TAG).performClick()
        waitFor { !file.readBytes().contentEquals(original) }

        assertEquals(expectedAfterFixAll, fileLines())
        val diff = ByteDiff.diff(original, file.readBytes())
        assertEquals(3, diff.removed.size)
        assertEquals(3, diff.added.size)
        waitFor { count(FIX_ALL_SHEET_TAG) == 0 }
        assertEquals("the list stays open", 1, count(FORMAT_LIST_TAG))
        waitFor { count(FORMAT_FIX_ALL_TAG) == 0 }
        rule.onNode(hasText("## 1.Oc.Mar") and hasAnyAncestor(hasTestTag(FORMAT_LIST_TAG))).assertExists()
        assertEquals("no Deshacer after Corregir todo", 0, countText("Deshacer"))
    }

    @Test
    fun dejarComoEstaClosesTheSheetWritesNothingAndLeavesTheList() {
        launch()
        val original = file.readBytes()
        openFixAll()

        rule.onNodeWithText("Dejar como está").performClick()
        waitFor { count(FIX_ALL_SHEET_TAG) == 0 }

        assertArrayEquals(original, file.readBytes())
        assertEquals(1, count(FORMAT_LIST_TAG))
        assertEquals("the action is still offered", 1, count(FORMAT_FIX_ALL_TAG))
    }

    @Test
    fun theConfirmationListsTheBatchOfTheModelTheButtonWasShownFrom() {
        launch()
        openFixAll()

        // Review IN-06: the button and the confirmation read one batch of one model, never two flows that may each hold
        // another version of the file right after an outside change.
        val problems = viewModel.formatProblems.value!!
        assertSame(problems.fixAll, viewModel.fixAllConfirm.value)
    }

    @Test
    fun aFileWithOnlyAnUnfixableHeadingHasNoCorregirTodo() {
        launch(listOf("# 2026", "", "## 1.Oc.Mar", "- [ ] a"))

        openList()

        assertEquals(0, count(FORMAT_FIX_ALL_TAG))
        assertTrue("the problem keeps its Corregir", countText("Corregir") > 0)
    }

    /** The other writer rewrites the line [from] of the file as [to] while the app still shows the old one. */
    private fun rewriteLine(from: String, to: String): ByteArray {
        val rewritten = bytesOf(fourProblems.map { if (it == from) to else it })
        file.writeBytes(rewritten)
        return rewritten
    }

    /** Taps the "Corregir" of the list row whose line contains [line] (each row has its own "Corregir"). */
    private fun fixInList(line: String) {
        val row = rule.onNode(hasText(line, substring = true) and hasAnyAncestor(hasTestTag(FORMAT_LIST_TAG)))
            .fetchSemanticsNode().boundsInRoot
        val buttons = rule.onAllNodes(hasText(ACTION_FIX) and hasAnyAncestor(hasTestTag(FORMAT_LIST_TAG)))
        val index = buttons.fetchSemanticsNodes().indexOfFirst { it.boundsInRoot.center.y in row.top..row.bottom }
        check(index >= 0) { "no Corregir on the row of $line" }
        buttons[index].performClick()
    }

    /**
     * After a fix started from the list was discarded: nothing was written over [otherWriter]'s bytes, no "Deshacer",
     * the list is closed without back (ADR-221, ADR-232), and "Ver qué pasó" is tapped directly and names [action].
     */
    private fun assertTheDiscardClosedTheListAndVerQuePasoNames(action: String, otherWriter: ByteArray) {
        waitFor { countText("Ver qué pasó") > 0 }
        assertArrayEquals("nothing was written", otherWriter, file.readBytes())
        assertEquals(0, countText("Deshacer"))
        // The discard and the closing of the list happen in the same step as the banner, so this is not a race.
        assertFalse("the discarded fix closed the list (ADR-221)", viewModel.formatListOpen.value)
        waitFor { count(FORMAT_LIST_TAG) == 0 }
        rule.onNodeWithText("Ver qué pasó").performClick()
        waitFor { countText("Qué se intentó") > 0 }
        // The panel merges its texts into its own node, which carries the pane title.
        rule.onNode(hasPaneTitle("Ver qué pasó") and hasText(action)).assertExists()
    }

    @Test
    fun aBatchLineChangedMeanwhileWritesNothingAndVerQuePasoNamesCorregirTodo() {
        launch()
        openFixAll()
        val rewritten = rewriteLine(" - [ ] huerfana", " - [ ] huerfana cambiada")

        rule.onNodeWithTag(FIX_ALL_CONFIRM_TAG).performClick()

        assertTheDiscardClosedTheListAndVerQuePasoNames("Corregir todo", rewritten)
        assertEquals("the confirmation closed too", 0, count(FIX_ALL_SHEET_TAG))
    }

    @Test
    fun aStaleHeadingFixClosesTheListAndVerQuePasoIsTappable() {
        launch()
        openList()
        fixInList("## 1.dic.mar")
        waitFor { countText(ACTION_FIX_HEADING) > 0 }
        val rewritten = rewriteLine("## 1.dic.mar", "## 2.dic.mar")

        rule.onNodeWithText(ACTION_FIX_HEADING).performClick()

        assertTheDiscardClosedTheListAndVerQuePasoNames(ACTION_FIX_HEADING, rewritten)
    }

    @Test
    fun aStaleHoistFromTheListClosesTheListAndVerQuePasoIsTappable() {
        launch()
        openList()
        fixInList("huerfana")
        waitFor { countText(FIX_HOIST) > 0 }
        val rewritten = rewriteLine(" - [ ] huerfana", " - [ ] huerfana cambiada")

        rule.onNodeWithText(FIX_HOIST).performClick()

        assertTheDiscardClosedTheListAndVerQuePasoNames(FIX_HOIST, rewritten)
    }

    @Test
    fun aStaleChildOfPreviousFromTheListClosesTheListAndVerQuePasoIsTappable() {
        launch()
        openList()
        fixInList("torcida")
        waitFor { countText(FIX_CHILD) > 0 }
        val rewritten = rewriteLine("  - [ ] torcida", "  - [ ] torcida cambiada")

        rule.onNodeWithText(FIX_CHILD).performClick()

        assertTheDiscardClosedTheListAndVerQuePasoNames(FIX_CHILD, rewritten)
    }

    @Test
    fun aStaleHoistFromTheEditSheetWithTheListNeverOpenedClosesTheSheetAndShowsTheNotice() {
        launch()
        waitFor { countText("torcida") > 0 }
        rule.onNodeWithText("torcida").performClick()
        waitFor { countText(FIX_HOIST) > 0 }
        val rewritten = rewriteLine("  - [ ] torcida", "  - [ ] torcida cambiada")

        rule.onNodeWithText(FIX_HOIST).performClick()

        waitFor { countText("Ver qué pasó") > 0 }
        assertArrayEquals("nothing was written", rewritten, file.readBytes())
        waitFor { countText(FIX_HOIST) == 0 }
        assertFalse("the list was never opened", viewModel.formatListOpen.value)
        rule.onNodeWithText("Ver qué pasó").performClick()
        waitFor { countText("Qué se intentó") > 0 }
        rule.onNode(hasPaneTitle("Ver qué pasó") and hasText(FIX_HOIST)).assertExists()
    }

    @Test
    fun backClosesTheSheetBeforeTheListAndTheListNext() {
        launch()
        openFixAll()

        assertTrue(rule.runOnUiThread { viewModel.onBack() })
        waitFor { count(FIX_ALL_SHEET_TAG) == 0 }
        assertEquals("the list is still open", 1, count(FORMAT_LIST_TAG))

        assertTrue(rule.runOnUiThread { viewModel.onBack() })
        waitFor { count(FORMAT_LIST_TAG) == 0 }
    }

    @Test
    fun theScrimIsACerrarButtonAndClosesTheSheetWithoutWriting() {
        launch()
        val original = file.readBytes()
        openFixAll()

        val scrim = rule.onAllNodesWithTag(SHEET_SCRIM_TAG).onLast()
        val node = scrim.fetchSemanticsNode()
        assertEquals(Role.Button, node.config.getOrNull(SemanticsProperties.Role))
        assertEquals("Cerrar", node.config.getOrNull(SemanticsActions.OnClick)?.label)
        // A tap in the corner of the window, above the sheet.
        scrim.performTouchInput { click(Offset(10f, 10f)) }

        waitFor { count(FIX_ALL_SHEET_TAG) == 0 }
        assertArrayEquals(original, file.readBytes())
        assertEquals(1, count(FORMAT_LIST_TAG))
    }

    @Test
    fun theSheetCoversTheContentPaneAtItsWidthAndSurvivesAFold() {
        launch()
        layout = PaneLayout.TWO
        restoration.emulateSavedInstanceStateRestore()
        waitFor { count(NAV_PANE_TAG) > 0 }
        val original = file.readBytes()
        openFixAll()

        assertSheetWidth(PaneLayout.TWO)

        layout = PaneLayout.ONE
        restoration.emulateSavedInstanceStateRestore()
        waitFor { count(NAV_PANE_TAG) == 0 }
        assertEquals("the sheet is still open", 1, count(FIX_ALL_SHEET_TAG))
        rule.onNode(inSheet(hasText("«## 1.dic.mar» → «## 01.Dic.Mar»"))).assertExists()
        assertSheetWidth(PaneLayout.ONE)

        layout = PaneLayout.TWO
        restoration.emulateSavedInstanceStateRestore()
        waitFor { count(NAV_PANE_TAG) > 0 }
        assertEquals(1, count(FIX_ALL_SHEET_TAG))
        assertSheetWidth(PaneLayout.TWO)
        assertArrayEquals("a fold writes nothing", original, file.readBytes())
    }

    private fun assertSheetWidth(layout: PaneLayout) {
        rule.waitForIdle()
        val sheet = paneBounds("Corregir todo")
        if (layout == PaneLayout.TWO) {
            val content = bounds(CONTENT_PANE_TAG)
            assertEquals("the sheet takes the width of the content pane", content.width, sheet.width, onePx())
            assertTrue(
                "the sheet lies inside the content pane: $sheet in $content",
                sheet.left >= content.left - onePx() && sheet.right <= content.right + onePx(),
            )
        } else {
            assertEquals("the sheet takes the window width", rule.onRoot().fetchSemanticsNode().boundsInRoot.width, sheet.width, onePx())
        }
    }

    @Test
    fun aHundredAndFiftyFixableProblemsScrollInTheSheet() {
        val many = listOf("# 2026", "", "## 04.Dic.Vie", "- [ ] a") + (0 until 150).map { " - [ ] m$it" }
        launch(many)
        openFixAll()

        rule.onNodeWithTag(FIX_ALL_SHEET_TAG).performScrollToIndex(149)

        rule.onNode(inSheet(hasText("- [ ] m149"))).assertExists()
    }
}
