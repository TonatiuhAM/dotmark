package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.tags.Combiner
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.ui.filter.ACTIVE_FILTER_ROW_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.lists.EMPTY_STATE_TAG
import dev.tonatiuham.dotmark.ui.lists.FILTER_EMPTY_TAG
import dev.tonatiuham.dotmark.ui.nav.SECTION_CAPSULE_TAG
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

private const val INNER_SCREEN = "w933dp-h704dp"

/**
 * NAV-23 under Robolectric (spec 17 §3.6, D14, ADR-225, ADR-230 R-5, ADR-232 (b), ADR-233, ADR-234): on one pane every list item but
 * the screen title keeps 76 dp clear on the thumb side, where the capsule and the circles float. Right-handed it is on the
 * end of the row text and of the other items; left-handed it is on the start and moves the whole row content, the
 * "Marcar como hecha" circle included, so no floating control covers it. Two panes have no inset. The inset never changes
 * with scrolling, and the list's bottom padding clears the "+". Every position is measured against the screen title, which
 * spans the list's full width (its 16 dp content padding aside) and is never inset. The default window is 320 x 470 dp
 * with no system-bar insets.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ListMarginTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private lateinit var file: File
    private lateinit var viewModel: AppViewModel

    private val day = LocalDate.of(2026, 12, 1)

    /** Enough words to wrap on any window here, so a text node is as wide as the room its item gives it. */
    private val words = "palabra ".repeat(100).trim()

    private val taskCasa = "uno $words"
    private val taskTrabajo = "dos $words"
    private val doneCasa = "hecha $words"
    private val noteCasa = "nota $words"

    /** Pendientes: one $CASA task, one $TRABAJO task and a done $CASA task (the recent-done block); Notas: a $CASA note. */
    private val mixed = listOf(
        "# 2026", "",
        dayHeading(day),
        "- [ ] \$CASA: $taskCasa",
        "- [ ] \$TRABAJO: $taskTrabajo",
        "- [x] \$CASA: $doneCasa",
        "- \$CASA: $noteCasa",
    )

    private fun tasks(count: Int, text: (Int) -> String = { "tarea $it" }): List<String> =
        listOf("# 2026", "", dayHeading(day)) + (1..count).map { "- [ ] ${text(it)}" }

    private fun launch(lines: List<String>, leftHanded: Boolean) {
        file = folder.newFile("bujo.md")
        file.writeBytes(lines.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8))
        val preferences = InMemoryPreferencesStore()
        runBlocking { preferences.setLeftHanded(leftHanded) }
        val repository = testRepository(prefs = preferences, watcher = FakeFileWatcher())
        runBlocking { repository.setActiveFile(file.absolutePath) }
        val container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { LocalDate.of(2026, 12, 2) })
        viewModel = AppViewModel(container)
        rule.setContent { AppRoot(viewModel) }
        waitFor { titleCount() > 0 && viewModel.settings.value.leftHanded == leftHanded }
    }

    private fun titleCount(): Int = rule.onAllNodesWithTag(SHELL_TITLE_TAG).fetchSemanticsNodes().size

    /** Polls [condition] in real time: file writes run on another thread, so the test clock alone could give up early. */
    private fun waitFor(timeoutMillis: Long = 10_000, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMillis
        rule.waitForIdle()
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "condition not met after $timeoutMillis ms" }
            Thread.sleep(10)
            rule.waitForIdle()
        }
    }

    private fun dp(value: Int): Float = with(rule.density) { value.dp.toPx() }

    private fun window(): Rect = rule.onRoot().fetchSemanticsNode().boundsInRoot

    /**
     * Scrolls the list until a node matching [matcher] is composed, then returns that node's bounds: in the unmerged tree (a
     * text's own node), or with [merged] the node that merges it (a button, whose text sits inside its padding).
     */
    private fun bounds(matcher: SemanticsMatcher, merged: Boolean = false): Rect {
        rule.onNodeWithTag(SHELL_LIST_TAG).performScrollToNode(matcher)
        rule.waitForIdle()
        return rule.onNode(matcher, useUnmergedTree = !merged).fetchSemanticsNode().boundsInRoot
    }

    private fun title(): Rect = bounds(hasTestTag(SHELL_TITLE_TAG))

    private fun text(value: String): Rect = bounds(hasText(value))

    private val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

    /** The "Marcar como hecha" (or "Marcar como pendiente") circle on the line of the text at [textBounds]. */
    private fun circleBeside(textBounds: Rect, description: String = "Marcar como hecha"): Rect =
        rule.onAllNodesWithContentDescription(description).fetchSemanticsNodes().map { it.boundsInRoot }
            .single { it.top <= textBounds.top && it.bottom > textBounds.top }

    private fun assertPx(message: String, expected: Float, actual: Float) =
        assertEquals("$message (px)", expected, actual, 1f)

    /** A non-row item spans the title's width minus [start] on the left and [end] on the right. */
    private fun assertItem(name: String, item: Rect, title: Rect, start: Int, end: Int) {
        assertPx("$name left", title.left + dp(start), item.left)
        assertPx("$name right", title.right - dp(end), item.right)
    }

    /** A task row: its circle at the title's left plus [start], its text ending 12 dp plus [end] before the title's right. */
    private fun assertTask(name: String, value: String, title: Rect, start: Int, end: Int, description: String = "Marcar como hecha") {
        val textBounds = text(value)
        assertPx("$name circle left", title.left + dp(start), circleBeside(textBounds, description).left)
        assertPx("$name text right", title.right - dp(12 + end), textBounds.right)
    }

    /** Every item of the mixed journal against an inset of [start] and [end] dp. */
    private fun assertEveryItem(start: Int, end: Int) {
        val title = title()
        // Pendientes, filtered by CASA and grouped: the chip row, the CASA header, the task, the done task and "Ver todas".
        rule.runOnIdle { viewModel.applyView(TagFilter(included = setOf("CASA")), grouped = true) }
        waitFor { rule.onAllNodesWithTag(ACTIVE_FILTER_ROW_TAG).fetchSemanticsNodes().isNotEmpty() }
        assertItem("the active-filter row", bounds(hasTestTag(ACTIVE_FILTER_ROW_TAG)), title, start, end)
        assertItem("the group header", bounds(hasText("CASA") and heading), title, start, end)
        assertTask("the task", taskCasa, title, start, end)
        assertTask("the recent done task", doneCasa, title, start, end, description = "Marcar como pendiente")
        assertItem("Ver todas", bounds(hasText("Ver todas"), merged = true), title, start, end)
        // No entry meets CASA and TRABAJO: the empty-by-filter state.
        rule.runOnIdle { viewModel.applyView(TagFilter(included = setOf("CASA", "TRABAJO"), combiner = Combiner.AND), grouped = false) }
        waitFor { rule.onAllNodesWithTag(FILTER_EMPTY_TAG).fetchSemanticsNodes().isNotEmpty() }
        assertItem("the empty-by-filter state", bounds(hasTestTag(FILTER_EMPTY_TAG)), title, start, end)
        rule.runOnIdle { viewModel.clearFilter() }
        waitFor { rule.onAllNodesWithTag(FILTER_EMPTY_TAG).fetchSemanticsNodes().isEmpty() }
        assertTask("the untagged task", taskTrabajo, title, start, end)
        // Canceladas has nothing: its empty state.
        rule.runOnIdle { viewModel.navigate(Screen.Entries(ListScreen.CANCELADAS)) }
        waitFor { rule.onAllNodesWithTag(EMPTY_STATE_TAG).fetchSemanticsNodes().isNotEmpty() }
        assertItem("the empty state", bounds(hasTestTag(EMPTY_STATE_TAG)), title(), start, end)
        // Notas: a note row has no circle; its text has the 12 dp of the body on both sides.
        rule.runOnIdle { viewModel.navigate(Screen.Entries(ListScreen.NOTAS)) }
        waitFor { rule.onAllNodes(hasText(noteCasa)).fetchSemanticsNodes().isNotEmpty() }
        val noteTitle = title()
        val note = text(noteCasa)
        assertPx("the note text left", noteTitle.left + dp(12 + start), note.left)
        assertPx("the note text right", noteTitle.right - dp(12 + end), note.right)
        // The day view lists the day's entries with the same rows.
        rule.runOnIdle { viewModel.navigate(Screen.Day(day)) }
        waitFor { viewModel.screen.value == Screen.Day(day) && rule.onAllNodes(hasText(taskCasa)).fetchSemanticsNodes().isNotEmpty() }
        assertTask("the day view task", taskCasa, title(), start, end)
    }

    // ---- One pane ----

    @Test
    fun rightHandedTheWholeListEndsBeforeTheControlsColumnAndNothingInItIsInset() {
        // Trial "controls column" (ADR-249, A prueba): 52 + 18 + 12 dp on the thumb side, no 76 dp inset inside.
        launch(mixed, leftHanded = false)
        val title = title()
        assertPx("the list starts 16 dp from the left", window().left + dp(16), title.left)
        assertPx("the list ends before the controls' column", window().right - dp(82), title.right)
        assertEveryItem(start = 0, end = 0)
    }

    @Test
    fun leftHandedTheWholeListStartsAfterTheControlsColumnAndNothingInItIsInset() {
        // Trial "controls column" (ADR-249, A prueba): the mirror of the right hand.
        launch(mixed, leftHanded = true)
        val title = title()
        assertPx("the list starts after the controls' column", window().left + dp(82), title.left)
        assertPx("the list ends 16 dp from the right", window().right - dp(16), title.right)
        assertEveryItem(start = 0, end = 0)
    }

    @Test
    fun leftHandedNoCheckCircleIsUnderAFloatingControlAndATouchOnOneMarksOnlyItsLine() {
        val lines = tasks(12)
        launch(lines, leftHanded = true)
        val original = file.readBytes()
        // At rest the title keeps the circles' room (ADR-247): scrolled, rows pass under the circles too.
        rule.onNodeWithTag(SHELL_LIST_TAG).performScrollToIndex(2)
        rule.mainClock.advanceTimeBy(2_000)
        rule.waitForIdle()
        val controls = listOf("Configuración", "Filtros", "Agregar").map {
            rule.onNodeWithContentDescription(it).fetchSemanticsNode().boundsInRoot
        } + rule.onNodeWithTag(SECTION_CAPSULE_TAG).fetchSemanticsNode().boundsInRoot
        val circles = rule.onAllNodesWithContentDescription("Marcar como hecha").fetchSemanticsNodes().map { it.boundsInRoot }
        assertTrue("rows pass under the controls on this window: $circles", circles.size >= 4)
        circles.forEachIndexed { at, circle ->
            controls.forEach { control -> assertFalse("circle ${at + 1} $circle is under a control $control", circle.overlaps(control)) }
        }
        // The circle of a row level with the capsule takes a real touch (no semantics action).
        val capsule = rule.onNodeWithTag(SECTION_CAPSULE_TAG).fetchSemanticsNode().boundsInRoot
        val target = circles.indexOfFirst { it.center.y > capsule.top && it.center.y < capsule.bottom }
        assertTrue("a row is level with the capsule", target >= 0)
        // The list is scrolled, so the task is read off the row's own text, level with its circle.
        val level = circles[target].center.y
        val task = rule.onAllNodes(hasText("tarea ", substring = true), useUnmergedTree = true).fetchSemanticsNodes()
            .single { it.boundsInRoot.top <= level && it.boundsInRoot.bottom >= level }
            .config[SemanticsProperties.Text].joinToString("") { it.text }
        rule.onAllNodesWithContentDescription("Marcar como hecha")[target].performClick()
        val expected = lines.map { if (it == "- [ ] $task") "- [x] $task" else it }
            .joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)
        waitFor { !file.readBytes().contentEquals(original) }
        assertArrayEquals("only the line of the touched circle changed", expected, file.readBytes())
    }

    @Test
    fun rightHandedTheCheckCirclesStayAtTheRowStartAndATouchMarksOnlyItsLine() {
        val lines = tasks(12)
        launch(lines, leftHanded = false)
        val original = file.readBytes()
        val title = title()
        val capsule = rule.onNodeWithTag(SECTION_CAPSULE_TAG).fetchSemanticsNode().boundsInRoot
        val circles = rule.onAllNodesWithContentDescription("Marcar como hecha").fetchSemanticsNodes().map { it.boundsInRoot }
        circles.forEach { assertPx("right-handed the circle stays at the row start", title.left, it.left) }
        val target = circles.indexOfFirst { it.center.y > capsule.top && it.center.y < capsule.bottom }
        assertTrue("a row is level with the capsule", target >= 0)
        rule.onAllNodesWithContentDescription("Marcar como hecha")[target].performClick()
        val expected = lines.map { if (it == "- [ ] tarea ${target + 1}") "- [x] tarea ${target + 1}" else it }
            .joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)
        waitFor { !file.readBytes().contentEquals(original) }
        assertArrayEquals("only the line of the touched circle changed", expected, file.readBytes())
    }

    @Test
    fun scrollingTheListNeverChangesARowsTextWidth() {
        launch(tasks(12) { "tarea $it $words" }, leftHanded = false)
        val before = (2..3).associateWith { text("tarea $it $words") }
        rule.onNodeWithTag(SHELL_LIST_TAG).performTouchInput { swipeUp(startY = centerY, endY = centerY - 120f) }
        rule.waitForIdle()
        before.forEach { (n, was) ->
            val now = rule.onNode(hasText("tarea $n $words"), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            assertTrue("row $n scrolled", now.top < was.top)
            assertPx("row $n keeps its text left", was.left, now.left)
            assertPx("row $n keeps its text right", was.right, now.right)
        }
    }

    @Test
    fun leftHandedTheLastRowEndsAboveThePlus() {
        launch(tasks(40), leftHanded = true)
        // The title is item 0, so index 40 is the last row.
        rule.onNodeWithTag(SHELL_LIST_TAG).performScrollToIndex(40)
        rule.waitForIdle()
        val lastRowBottom = rule.onNodeWithText("tarea 40").fetchSemanticsNode().boundsInRoot.bottom
        val plusTop = rule.onNodeWithContentDescription("Agregar").fetchSemanticsNode().boundsInRoot.top
        assertTrue("last row bottom $lastRowBottom must not pass the + top $plusTop", lastRowBottom <= plusTop)
    }

    // ---- Two panes: nothing floats over the content list, so nothing is inset (UI-SPEC "Content pane list") ----

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun twoPanesRightHandedNoItemIsInset() {
        launch(mixed, leftHanded = false)
        assertEveryItem(start = 0, end = 0)
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun twoPanesLeftHandedNoItemIsInset() {
        launch(mixed, leftHanded = true)
        assertEveryItem(start = 0, end = 0)
    }
}
