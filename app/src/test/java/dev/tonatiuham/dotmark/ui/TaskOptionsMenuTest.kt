package dev.tonatiuham.dotmark.ui

import android.content.res.Configuration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.click
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.hasStarted
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.projection.RowKind
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.lists.hasOptions
import dev.tonatiuham.dotmark.ui.sheets.SHEET_SCRIM_TAG
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
 * The long-press menu of a task (spec 06 §3.4.4, ADR-250 (c)) end to end over a real temp file: holding a pending or unknown
 * task opens the anchored menu "Opciones" with "Marcar como terminada", which writes exactly what the circle writes and
 * offers the same "Deshacer"; nothing else has a menu; a swipe, a scroll, a body tap and a circle tap keep doing what they
 * did; it works on one and two panes and in the view of a day.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TaskOptionsMenuTest {
    @get:Rule val rule = createComposeRule()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 2)
    private val day1 = LocalDate.of(2026, 12, 1)
    private lateinit var file: File
    private lateinit var viewModel: AppViewModel
    private var windowWidthDp by mutableIntStateOf(0)

    private val journal = listOf(
        "# 2026", "",
        dayHeading(day1),
        "- [ ] padre",
        "    - [ ] hija",
        "- [?] rara",
        "- [ ] otra",
        "- nota",
        "- [x] hecha",
        "- [>] migrada",
        "- [-] cancelada",
    )

    private fun launch(widthDp: Int = 0) {
        windowWidthDp = widthDp
        file = folder.newFile("bujo.md")
        file.writeBytes(journal.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8))
        val preferences = InMemoryPreferencesStore()
        val watcher = FakeFileWatcher()
        val repository = testRepository(prefs = preferences, watcher = watcher, debounceMillis = 50)
        runBlocking { repository.setActiveFile(file.absolutePath) }
        val container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { today })
        viewModel = AppViewModel(container)
        rule.setContent {
            val base = LocalConfiguration.current
            val width = windowWidthDp
            val config = remember(base, width) { Configuration(base).apply { if (width > 0) screenWidthDp = width } }
            CompositionLocalProvider(LocalConfiguration provides config) { AppRoot(viewModel) }
        }
        waitFor { count(SHELL_TITLE_TAG, byTag = true) > 0 && repository.hasStarted(watcher) }
        waitFor { count("padre") > 0 }
    }

    private fun count(text: String, byTag: Boolean = false): Int =
        if (byTag) rule.onAllNodesWithTag(text).fetchSemanticsNodes().size else rule.onAllNodesWithText(text).fetchSemanticsNodes().size

    private fun waitFor(timeoutMillis: Long = 10_000, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMillis
        rule.waitForIdle()
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "condition not met after $timeoutMillis ms" }
            Thread.sleep(10)
            rule.waitForIdle()
        }
    }

    private val options = SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Opciones")

    private fun menuCount(): Int = rule.onAllNodes(options).fetchSemanticsNodes().size

    private fun markDone() = rule.onNode(hasText("Marcar como terminada") and hasClickAction())

    private fun hold(text: String) {
        rule.onNodeWithText(text).performTouchInput { longClick() }
        rule.waitForIdle()
    }

    private fun circleOf(index: Int) = rule.onAllNodesWithContentDescription("Marcar como hecha")[index]

    @Test
    fun holdingAPendingTaskOpensTheMenuWhoseOptionWritesExactlyWhatTheCircleWritesAndUndoRestoresTheBytes() {
        launch()
        val original = file.readBytes()

        // The circle first: what it writes, and its undo.
        circleOf(0).performClick()
        waitFor { !file.readBytes().contentEquals(original) }
        val byCircle = file.readBytes()
        waitFor { count("Tarea completada") > 0 }
        rule.onNodeWithText("Deshacer").performClick()
        waitFor { file.readBytes().contentEquals(original) }
        waitFor { count("Deshacer") == 0 && count("padre") > 0 }

        // Then the menu, on the same task.
        hold("padre")
        assertEquals("the menu \"Opciones\" is open", 1, menuCount())
        markDone().assertExists()
        assertArrayEquals("opening the menu writes nothing", original, file.readBytes())
        markDone().performClick()
        waitFor { !file.readBytes().contentEquals(original) }
        assertArrayEquals("the file changes exactly as with the circle", byCircle, file.readBytes())
        waitFor { menuCount() == 0 }
        waitFor { count("Tarea completada") > 0 }
        rule.onNodeWithText("Deshacer").performClick()
        waitFor { file.readBytes().contentEquals(original) }
        assertArrayEquals("undo restores the file byte for byte", original, file.readBytes())
    }

    @Test
    fun holdingAnUnknownTaskOpensTheMenuAndItsOptionMarksItDone() {
        launch()
        val original = file.readBytes()
        hold("rara")
        assertEquals(1, menuCount())
        markDone().performClick()
        waitFor { !file.readBytes().contentEquals(original) }
        val lines = file.readText().removeSuffix("\n").split("\n")
        assertEquals("only the [?] line changed, to [x]", journal.map { if (it == "- [?] rara") "- [x] rara" else it }, lines)
    }

    @Test
    fun aTapOnTheScrimClosesTheMenuWithoutWriting() {
        launch()
        val original = file.readBytes()
        hold("otra")
        assertEquals(1, menuCount())
        // A tap near the scrim's top start, away from the menu and the card.
        rule.onNodeWithTag(SHEET_SCRIM_TAG).performTouchInput { click(Offset(8f, 8f)) }
        waitFor { menuCount() == 0 }
        assertArrayEquals(original, file.readBytes())
    }

    @Test
    fun backClosesTheMenuWithoutWriting() {
        launch()
        val original = file.readBytes()
        hold("otra")
        assertEquals(1, menuCount())
        rule.runOnIdle { assertTrue(viewModel.onBack()) }
        waitFor { menuCount() == 0 }
        assertArrayEquals(original, file.readBytes())
    }

    @Test
    fun notesAndDoneTasksHaveNoMenu() {
        launch()
        rule.runOnIdle { viewModel.navigate(Screen.Entries(ListScreen.TERMINADAS)) }
        waitFor { count("hecha") == 1 }
        hold("hecha")
        assertEquals("a done task has no menu", 0, menuCount())
        rule.runOnIdle {
            viewModel.closeSheet()
            viewModel.navigate(Screen.Entries(ListScreen.NOTAS))
        }
        waitFor { count("nota") == 1 && count("Guardar cambios") == 0 }
        hold("nota")
        assertEquals("a note has no menu", 0, menuCount())
    }

    @Test
    fun migratedAndCancelledTasksHaveNoMenu() {
        launch()
        rule.runOnIdle { viewModel.navigate(Screen.Entries(ListScreen.MIGRADAS)) }
        waitFor { count("migrada") > 0 }
        hold("migrada")
        assertEquals("a migrated task has no menu", 0, menuCount())
        rule.runOnIdle {
            viewModel.closeSheet()
            viewModel.navigate(Screen.Entries(ListScreen.CANCELADAS))
        }
        waitFor { count("cancelada") > 0 }
        hold("cancelada")
        assertEquals("a cancelled task has no menu", 0, menuCount())
    }

    @Test
    fun onlyPendingAndUnknownTasksHaveOptions() {
        assertTrue(hasOptions(RowKind.Task(TaskState.PENDING)))
        assertTrue(hasOptions(RowKind.Task(TaskState.UNKNOWN)))
        assertFalse(hasOptions(RowKind.Task(TaskState.DONE)))
        assertFalse(hasOptions(RowKind.Task(TaskState.MIGRATED)))
        assertFalse(hasOptions(RowKind.Task(TaskState.CANCELLED)))
        assertFalse(hasOptions(RowKind.Note))
        assertFalse(hasOptions(RowKind.Malformed))
    }

    @Test
    fun aSwipeThatMovesBeforeTheTimeoutDoesNotOpenTheMenuAndStillCancels() {
        launch()
        val original = file.readBytes()
        val y = rule.onNodeWithText("otra").fetchSemanticsNode().boundsInRoot.center.y
        val list = rule.onNodeWithTag(SHELL_LIST_TAG)
        val width = list.fetchSemanticsNode().size.width.toFloat()
        // A slow left swipe, longer than the long-press timeout: it moves from the start, so it is a swipe.
        list.performTouchInput { swipe(Offset(width * 0.7f, y), Offset(width * 0.1f, y), durationMillis = 1_000) }
        rule.waitForIdle()
        assertEquals("no menu", 0, menuCount())
        waitFor { !file.readBytes().contentEquals(original) }
        assertTrue("the swipe cancelled it", "- [-] otra" in file.readText().split("\n"))
    }

    @Test
    fun aScrollThatMovesBeforeTheTimeoutDoesNotOpenTheMenu() {
        launch()
        val center = rule.onNodeWithText("otra").fetchSemanticsNode().boundsInRoot.center
        rule.onNodeWithTag(SHELL_LIST_TAG).performTouchInput {
            swipe(center, center + Offset(0f, -200f), durationMillis = 1_000)
        }
        rule.waitForIdle()
        assertEquals("no menu", 0, menuCount())
    }

    @Test
    fun aBodyTapStillOpensTheEditPanelAndACircleTapStillCompletes() {
        launch()
        val original = file.readBytes()
        rule.onNodeWithText("otra").performClick()
        waitFor { count("Guardar cambios") > 0 }
        assertEquals("a tap opens no menu", 0, menuCount())
        rule.runOnIdle { viewModel.closeSheet() }
        waitFor { count("Guardar cambios") == 0 }
        circleOf(0).performClick()
        waitFor { !file.readBytes().contentEquals(original) }
        assertEquals("no menu", 0, menuCount())
    }

    @Test
    fun theMenuWorksOnTwoPanes() {
        launch(widthDp = 933)
        val original = file.readBytes()
        hold("otra")
        assertEquals(1, menuCount())
        markDone().performClick()
        waitFor { !file.readBytes().contentEquals(original) }
        assertTrue("- [x] otra" in file.readText().split("\n"))
        waitFor { count("Tarea completada") > 0 }
    }

    @Test
    fun theMenuWorksInTheViewOfADay() {
        // The view of a day opens from the calendar of the sidebar, on two panes (spec 18 section 3.4 row 13).
        launch(widthDp = 933)
        val original = file.readBytes()
        rule.runOnIdle { viewModel.navigate(Screen.Day(day1)) }
        waitFor { viewModel.screen.value == Screen.Day(day1) && viewModel.content.value != null && count("otra") == 1 }
        hold("otra")
        assertEquals(1, menuCount())
        markDone().performClick()
        waitFor { !file.readBytes().contentEquals(original) }
        assertTrue("- [x] otra" in file.readText().split("\n"))
    }
}
