package dev.tonatiuham.dotmark.ui

import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.modelOf
import dev.tonatiuham.dotmark.domain.projection.DayFilter
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.projection.Projections
import dev.tonatiuham.dotmark.domain.projection.daySections
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.ui.filter.ACTIVE_DAY_CHIP_TAG
import dev.tonatiuham.dotmark.ui.filter.ACTIVE_FILTER_ROW_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_APPLY_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.lists.FILTER_EMPTY_CLEAR_TAG
import dev.tonatiuham.dotmark.ui.lists.cardParts
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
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
 * ADR-264 D-03, D-04, D-05, D-14, D-17 end to end over real temp files on one pane with today fixed at 2026-12-15: the
 * day filter chosen in the popover narrows a list to its day sections, the day chip removes it, and nothing here writes
 * to the file.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h1400dp-xhdpi")
class DaySectionsUiTest {
    @get:Rule val rule = createComposeRule()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 15)
    private val preferences = InMemoryPreferencesStore()
    private val watcher = FakeFileWatcher()
    private lateinit var file: File
    private lateinit var viewModel: AppViewModel
    private val shown = mutableStateOf<AppViewModel?>(null)
    private var leftHanded = false

    private fun d(day: Int): String = dayHeading(LocalDate.of(2026, 12, day))

    /** Opens the app on a file with [lines] under the heading `# 2026` and waits for the title. */
    private fun launch(vararg lines: String) {
        file = folder.newFile("bujo.md")
        file.writeBytes((listOf("# 2026", "") + lines).joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8))
        runBlocking { preferences.setLeftHanded(leftHanded) }
        val repository = testRepository(prefs = preferences, watcher = watcher, debounceMillis = 50)
        runBlocking { repository.setActiveFile(file.absolutePath) }
        viewModel = AppViewModel(AppContainer(repository, preferences, PermissionChecker { true }, Clock { today }))
        shown.value = viewModel
        rule.setContent {
            shown.value?.let { current -> key(current) { DotmarkTheme { AppRoot(current) } } }
        }
        waitFor { countTag(SHELL_TITLE_TAG) > 0 && viewModel.settings.value.leftHanded == leftHanded }
    }

    private fun count(text: String): Int = rule.onAllNodesWithText(text).fetchSemanticsNodes().size

    private fun countTag(tag: String): Int = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    /** Polls [condition] in real time: file reads and writes run on another thread and the test clock does not wait. */
    private fun waitFor(timeoutMillis: Long = 10_000, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMillis
        rule.waitForIdle()
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "condition not met after $timeoutMillis ms" }
            Thread.sleep(10)
            rule.waitForIdle()
        }
    }

    private fun showScreen(screen: ListScreen) {
        rule.runOnUiThread { viewModel.navigate(Screen.Entries(screen)) }
        waitFor { viewModel.screen.value == Screen.Entries(screen) }
        rule.onNodeWithTag(SHELL_TITLE_TAG).assert(hasText(screen.displayName()))
    }

    /** The day headings on screen, top to bottom: the headings with a date in them that are not the title of the screen. */
    private val dayHeadingNode = isHeading() and hasText(".Dic.", substring = true) and hasTestTag(SHELL_TITLE_TAG).not()

    private fun headings(): List<String> =
        rule.onAllNodes(dayHeadingNode).fetchSemanticsNodes().sortedBy { it.boundsInRoot.top }
            .map { node -> node.config[SemanticsProperties.Text].joinToString("") { it.text } }

    private fun top(text: String): Float = rule.onNodeWithText(text).fetchSemanticsNode().boundsInRoot.top

    private fun headingTop(text: String): Float = rule.onNode(isHeading() and hasText(text)).fetchSemanticsNode().boundsInRoot.top

    /** One journal for the four lists, with today at 2026-12-15 (Tuesday): each day has some entries of some lists only. */
    private val fourLists = arrayOf(
        d(15), "- [ ] pendiente de hoy", "- [x] hecha de hoy", "- nota de hoy",
        d(14), "- [>] migrada de ayer", "- [-] cancelada de ayer", "- nota de ayer",
        d(13), "- [x] hecha del 13", "- [/] cancelada del 13",
        d(12), "- [ ] pendiente del 12",
    )

    private fun chooseDayFromTheSheet(id: String) {
        rule.onNodeWithContentDescription("Filtros").performClick()
        waitFor { countTag(FILTER_APPLY_TAG) > 0 }
        rule.onNodeWithTag(FILTER_DAY_TAG_PREFIX + id).performClick()
        rule.onNodeWithTag(FILTER_APPLY_TAG).performClick()
        waitFor { countTag(FILTER_APPLY_TAG) == 0 }
    }

    @Test
    fun yesterdayChosenInThePopoverNarrowsTerminadasToItsDaySectionWithItsChipAndNoDateUnderTheRows() {
        launch(
            d(15), "- [x] hecha hoy",
            d(14), "- [x] hecha ayer uno", "- [x] hecha ayer dos",
            d(13), "- [x] hecha antes",
        )
        showScreen(ListScreen.TERMINADAS)
        waitFor { count("hecha ayer uno") > 0 }
        val before = file.readBytes()

        chooseDayFromTheSheet("yesterday")

        waitFor { count("hecha hoy") == 0 }
        assertEquals(DayFilter.Yesterday, viewModel.views.value.getValue(ViewKey.OfList(ListScreen.TERMINADAS)).days)
        rule.onAllNodes(isHeading() and hasText("Ayer · 14.Dic.Lun")).assertCountEquals(1)
        assertEquals(0, count("Hoy · 15.Dic.Mar"))
        assertEquals(0, count("13.Dic.Dom"))
        assertEquals(1, count("hecha ayer uno"))
        assertEquals(1, count("hecha ayer dos"))
        assertEquals(0, count("hecha hoy"))
        assertEquals(0, count("hecha antes"))
        // The date is the heading's: no row has a date line of its own.
        assertEquals(0, count("14.Dic.Lun"))
        // The chip row shows the day chip and the button that clears the filter.
        val inRow = hasAnyAncestor(hasTestTag(ACTIVE_FILTER_ROW_TAG))
        rule.onAllNodes(hasText("Ayer") and inRow).assertCountEquals(1)
        rule.onAllNodes(hasText("Quitar filtro") and inRow).assertCountEquals(1)

        // Tapping the chip brings every row back and the file is as it was.
        rule.onNodeWithTag(ACTIVE_DAY_CHIP_TAG).performClick()
        waitFor { count("hecha hoy") > 0 }
        assertEquals(1, count("hecha antes"))
        assertEquals(0, countTag(ACTIVE_FILTER_ROW_TAG))
        rule.onAllNodes(isHeading() and hasText("Hoy · 15.Dic.Mar")).assertCountEquals(1)
        rule.onAllNodes(isHeading() and hasText("13.Dic.Dom")).assertCountEquals(1)
        assertArrayEquals("nothing here writes to the file", before, file.readBytes())
    }

    private fun assertNoDateLine() {
        // A heading of another day is the plain date, so only what is not a heading can be the line of a row.
        listOf("15.Dic.Mar", "14.Dic.Lun", "13.Dic.Dom", "12.Dic.Sab").forEach {
            val lines = rule.onAllNodes(hasText(it) and isHeading().not()).fetchSemanticsNodes().size
            assertEquals("no row says $it", 0, lines)
        }
    }

    @Test
    fun terminadasHasOneHeadingPerDayNewestFirstEachAboveItsCardsAndNoDateOnTheRows() {
        launch(*fourLists)
        showScreen(ListScreen.TERMINADAS)
        waitFor { count("hecha de hoy") > 0 }

        assertEquals(listOf("Hoy · 15.Dic.Mar", "13.Dic.Dom"), headings())
        assertTrue(headingTop("Hoy · 15.Dic.Mar") < top("hecha de hoy"))
        assertTrue(top("hecha de hoy") < headingTop("13.Dic.Dom"))
        assertTrue(headingTop("13.Dic.Dom") < top("hecha del 13"))
        assertNoDateLine()
    }

    @Test
    fun migradasHasTheHeadingOfTheDayOfTheMigratedOriginalAndNothingForOtherDays() {
        launch(*fourLists)
        showScreen(ListScreen.MIGRADAS)
        waitFor { count("migrada de ayer") > 0 }

        assertEquals(listOf("Ayer · 14.Dic.Lun"), headings())
        assertTrue(headingTop("Ayer · 14.Dic.Lun") < top("migrada de ayer"))
        assertNoDateLine()
    }

    @Test
    fun canceladasHasOneHeadingPerDayWithACancelledTask() {
        launch(*fourLists)
        showScreen(ListScreen.CANCELADAS)
        waitFor { count("cancelada de ayer") > 0 }

        assertEquals(listOf("Ayer · 14.Dic.Lun", "13.Dic.Dom"), headings())
        assertTrue(headingTop("Ayer · 14.Dic.Lun") < top("cancelada de ayer"))
        assertTrue(headingTop("13.Dic.Dom") < top("cancelada del 13"))
        assertNoDateLine()
    }

    @Test
    fun notasHasOneHeadingPerDayWithANoteAndNoDateOnTheNotes() {
        launch(*fourLists)
        showScreen(ListScreen.NOTAS)
        waitFor { count("nota de hoy") > 0 }

        assertEquals(listOf("Hoy · 15.Dic.Mar", "Ayer · 14.Dic.Lun"), headings())
        assertTrue(headingTop("Hoy · 15.Dic.Mar") < top("nota de hoy"))
        assertTrue(top("nota de hoy") < headingTop("Ayer · 14.Dic.Lun"))
        assertNoDateLine()
    }

    @Test
    fun aListWithNoEntriesShowsItsEmptyStateAndNoHeading() {
        launch(d(15), "- [ ] pendiente")
        showScreen(ListScreen.TERMINADAS)
        waitFor { count("Aún no hay tareas terminadas") > 0 }

        assertEquals(emptyList<String>(), headings())
    }

    @Test
    fun theHeadingsOfTwoDatesInTheFileAreOneSection() {
        launch(d(15), "- [x] primera", d(14), "- [x] de ayer", d(15), "- [x] segunda")
        showScreen(ListScreen.TERMINADAS)
        waitFor { count("segunda") > 0 }

        assertEquals(listOf("Hoy · 15.Dic.Mar", "Ayer · 14.Dic.Lun"), headings())
        assertTrue(top("primera") < top("segunda"))
        assertTrue(top("segunda") < headingTop("Ayer · 14.Dic.Lun"))
    }

    @Test
    fun pendientesHasNoDayHeadingAndKeepsTheDateUnderEachTaskAndSoDoesTheDoneBlock() {
        launch(*fourLists)
        waitFor { count("pendiente de hoy") > 0 }

        assertEquals(emptyList<String>(), headings())
        // The date under the pending tasks of two days and under the recent done task: one line of text each.
        assertTrue(count("15.Dic.Mar") >= 2)
        assertEquals(1, count("12.Dic.Sab"))
        assertTrue("the done block shows the done task of today", count("hecha de hoy") > 0)
    }

    @Test
    fun theViewOfADayHasNoDayHeadingAndKeepsTheDateUnderItsRows() {
        launch(*fourLists)
        rule.runOnUiThread { viewModel.navigate(Screen.Day(LocalDate.of(2026, 12, 14))) }
        waitFor { count("cancelada de ayer") > 0 }

        assertEquals(emptyList<String>(), headings())
        // The title and the three rows of the day each say the date.
        assertEquals(4, count("14.Dic.Lun"))
    }

    @Test
    fun withAgruparPorTagThereIsNoDayHeadingAndTheDateIsBackUnderEachEntry() {
        launch(d(15), "- [x] \$CASA: hecha de hoy", d(14), "- [x] \$CASA: hecha de ayer")
        showScreen(ListScreen.TERMINADAS)
        waitFor { count("hecha de hoy") > 0 }
        rule.runOnUiThread { viewModel.applyView(TagFilter(), grouped = true) }
        waitFor { headings().isEmpty() && count("15.Dic.Mar") > 0 }

        assertEquals(emptyList<String>(), headings())
        assertEquals(1, count("15.Dic.Mar"))
        assertEquals(1, count("14.Dic.Lun"))
    }

    @Test
    fun aDayFilterStillNarrowsTheGroupedListAndItsChipStillShows() {
        launch(d(15), "- [x] \$CASA: hecha de hoy", d(14), "- [x] \$CASA: hecha de ayer")
        showScreen(ListScreen.TERMINADAS)
        waitFor { count("hecha de hoy") > 0 }

        rule.runOnUiThread { viewModel.applyView(TagFilter(), DayFilter.Yesterday, grouped = true) }
        waitFor { count("hecha de hoy") == 0 }

        assertEquals(emptyList<String>(), headings())
        assertEquals(1, count("hecha de ayer"))
        assertEquals(1, count("14.Dic.Lun"))
        rule.onNodeWithTag(ACTIVE_DAY_CHIP_TAG).assertExists()
    }

    @Test
    fun aDayAndATagKeepOnlyTheRowsThatMeetBothWithTheHeadingsOfTheirDaysOnly() {
        launch(
            d(15), "- [x] \$CASA: hoy con casa",
            d(14), "- [x] \$CASA: ayer con casa", "- [x] \$PSICO: ayer con psico",
            d(13), "- [x] \$CASA: del 13 con casa",
        )
        showScreen(ListScreen.TERMINADAS)
        waitFor { count("hoy con casa") > 0 }

        rule.runOnUiThread { viewModel.applyView(TagFilter(included = setOf("CASA")), DayFilter.LastSevenDays, grouped = false) }
        waitFor { count("ayer con psico") == 0 }

        assertEquals(listOf("Hoy · 15.Dic.Mar", "Ayer · 14.Dic.Lun", "13.Dic.Dom"), headings())
        rule.runOnUiThread { viewModel.applyView(TagFilter(included = setOf("CASA")), DayFilter.Yesterday, grouped = false) }
        waitFor { count("hoy con casa") == 0 }

        assertEquals(listOf("Ayer · 14.Dic.Lun"), headings())
        assertEquals(1, count("ayer con casa"))
        assertEquals(0, count("ayer con psico"))
    }

    @Test
    fun withNothingLeftTheListSaysSoAndQuitarFiltroClearsTheDayAndTheTags() {
        launch(d(15), "- [x] \$CASA: hoy con casa", d(14), "- [x] \$PSICO: ayer con psico")
        showScreen(ListScreen.TERMINADAS)
        waitFor { count("hoy con casa") > 0 }

        rule.runOnUiThread { viewModel.applyView(TagFilter(included = setOf("CASA")), DayFilter.Yesterday, grouped = false) }
        waitFor { count("Ninguna entrada cumple el filtro") > 0 }

        assertEquals(emptyList<String>(), headings())
        rule.onNodeWithTag(FILTER_EMPTY_CLEAR_TAG).performClick()
        waitFor { count("hoy con casa") > 0 }

        val view = viewModel.views.value.getValue(ViewKey.OfList(ListScreen.TERMINADAS))
        assertEquals(null, view.days)
        assertEquals(TagFilter(), view.filter)
        assertEquals(listOf("Hoy · 15.Dic.Mar", "Ayer · 14.Dic.Lun"), headings())
    }

    /** A long Terminadas list, so its first heading can be scrolled away, and the checks that go with the hand. */
    private fun assertTheHeadingFollowsTheListAndIsNotSticky(leftHandedMode: Boolean) {
        leftHanded = leftHandedMode
        launch(*(arrayOf(d(15)) + (1..60).map { "- [x] tarea $it" } + arrayOf(d(14), "- [x] de ayer")))
        showScreen(ListScreen.TERMINADAS)
        waitFor { count("tarea 1") > 0 }

        val title = rule.onNodeWithTag(SHELL_TITLE_TAG).fetchSemanticsNode().boundsInRoot
        val heading = rule.onNode(dayHeadingNode, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertEquals("left edge of the list", title.left, heading.left, 1f)
        assertEquals("right edge of the list", title.right, heading.right, 1f)

        rule.onNodeWithTag(SHELL_LIST_TAG).performScrollToIndex(40)
        waitFor { count("tarea 1") == 0 }

        assertEquals("the first heading is not kept on top", 0, rule.onAllNodes(isHeading() and hasText("Hoy · 15.Dic.Mar")).fetchSemanticsNodes().size)
    }

    @Test
    fun theHeadingScrollsAwayWithTheListAndKeepsItsEdgesRightHanded() = assertTheHeadingFollowsTheListAndIsNotSticky(leftHandedMode = false)

    @Test
    fun theHeadingScrollsAwayWithTheListAndKeepsItsEdgesLeftHanded() = assertTheHeadingFollowsTheListAndIsNotSticky(leftHandedMode = true)

    @Test
    fun inNotasANoteUnderATaskStartsItsOwnCardInsideItsSection() {
        val model = modelOf("# 2026\n\n${d(15)}\n- [ ] tarea\n\t- nota bajo la tarea\n- nota suelta\n\t- hija de la suelta\n")

        val section = daySections(Projections.notas(model)).single()
        val parts = cardParts(section.rows)

        assertEquals(listOf("nota bajo la tarea", "nota suelta", "hija de la suelta"), section.rows.map { it.text })
        assertEquals(listOf(true to true, true to false, false to true), parts.map { it.first to it.last })
    }

    @Test
    fun theViewOfADayNeverHoldsADayAndItsFilterSheetOffersNoDay() {
        launch(*fourLists)
        rule.runOnUiThread { viewModel.navigate(Screen.Day(LocalDate.of(2026, 12, 14))) }
        waitFor { count("cancelada de ayer") > 0 }

        rule.runOnUiThread { viewModel.applyView(TagFilter(), DayFilter.Today, grouped = false) }

        assertEquals(null, viewModel.views.value.getValue(ViewKey.OfDay).days)
        rule.onNodeWithContentDescription("Filtros").performClick()
        waitFor { countTag(FILTER_APPLY_TAG) > 0 }
        assertEquals(0, countTag(FILTER_DAY_TAG_PREFIX + "today"))
        assertEquals(0, count("Día"))
    }
}
