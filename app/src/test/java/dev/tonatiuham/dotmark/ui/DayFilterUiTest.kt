package dev.tonatiuham.dotmark.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isNotSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.DayFilter
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.projection.dayFilterLabel
import dev.tonatiuham.dotmark.domain.projection.dayFilterSpokenLabel
import dev.tonatiuham.dotmark.domain.projection.MonthGroup
import dev.tonatiuham.dotmark.domain.projection.originalDateLabel
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.ui.filter.ACTIVE_DAY_CHIP_TAG
import dev.tonatiuham.dotmark.ui.filter.ACTIVE_FILTER_ROW_TAG
import dev.tonatiuham.dotmark.ui.filter.ActiveFilterRow
import dev.tonatiuham.dotmark.ui.filter.CLEAR_FILTER_TAG
import dev.tonatiuham.dotmark.ui.filter.DayFilterBlock
import dev.tonatiuham.dotmark.ui.filter.DAY_RANGE_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.DAY_RANGE_HINT_TAG
import dev.tonatiuham.dotmark.ui.filter.DAY_RANGE_MONTH_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.FILTER_APPLY_TAG
import dev.tonatiuham.dotmark.ui.filter.parseMonth
import dev.tonatiuham.dotmark.ui.filter.DAY_CALENDAR_TOGGLE_TAG
import dev.tonatiuham.dotmark.ui.filter.DAY_REMOVE_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.INLINE_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.NAV_FILTERS_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_TAG_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

/** The open Fold's inner screen, tall enough for the panel with its filter unfolded. */
private const val TWO_PANES = "w933dp-h1600dp-xhdpi"

/**
 * ADR-264 D-04, D-15, D-17 end to end over real temp files, one pane, today fixed at 2026-12-15: in the popover the user
 * unfolds «Otro día o rango», taps a day and another, and «Aplicar filtro» narrows the list to that range. The calendar is
 * drawn from the pure rule `pickDay`; nothing is applied before the button and nothing here writes to the file. The last tests are
 * the same filter in the sidebar of two panes, where every tap applies at once (06.1-07).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h1400dp-xhdpi")
class DayFilterUiTest {
    @get:Rule val rule = createComposeRule()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 15)
    private val preferences = InMemoryPreferencesStore()
    private val watcher = FakeFileWatcher()
    private lateinit var file: File
    private lateinit var viewModel: AppViewModel
    private val shown = mutableStateOf<AppViewModel?>(null)

    private fun day(n: Int): LocalDate = LocalDate.of(2026, 12, n)

    private fun heading(n: Int): String = dayHeading(day(n))

    private fun label(n: Int): String = originalDateLabel(day(n), today)

    /** The journal of the tests: done tasks on the 7th, 8th, 10th, 12th and 13th, and nothing on the 9th, 11th or today. */
    private val journal = arrayOf(
        heading(13), "- [x] hecha 13",
        heading(12), "- [x] hecha 12",
        heading(10), "- [x] hecha 10",
        heading(8), "- [x] hecha 8",
        heading(7), "- [x] hecha 7",
    )

    private fun launch(lines: Array<String> = journal, ready: String = "hecha 13") {
        file = folder.newFile("bujo.md")
        file.writeBytes((listOf("# 2026", "") + lines).joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8))
        val repository = testRepository(prefs = preferences, watcher = watcher, debounceMillis = 50)
        runBlocking { repository.setActiveFile(file.absolutePath) }
        viewModel = AppViewModel(AppContainer(repository, preferences, PermissionChecker { true }, Clock { today }))
        shown.value = viewModel
        rule.setContent {
            shown.value?.let { current -> key(current) { DotmarkTheme { AppRoot(current) } } }
        }
        waitFor { countTag(SHELL_TITLE_TAG) > 0 }
        rule.runOnUiThread { viewModel.navigate(Screen.Entries(ListScreen.TERMINADAS)) }
        waitFor { count(ready) > 0 }
    }

    private fun count(text: String): Int = rule.onAllNodesWithText(text).fetchSemanticsNodes().size

    private fun countTag(tag: String): Int = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    private fun waitFor(timeoutMillis: Long = 10_000, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMillis
        rule.waitForIdle()
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "condition not met after $timeoutMillis ms" }
            Thread.sleep(10)
            rule.waitForIdle()
        }
    }

    private val appliedDays: DayFilter? get() = viewModel.views.value.getValue(ViewKey.OfList(ListScreen.TERMINADAS)).days

    private fun openTheFilter() {
        rule.onNodeWithContentDescription("Filtros").performClick()
        waitFor { countTag(FILTER_APPLY_TAG) > 0 }
    }

    private val toggleTag = FILTER_DAY_TAG_PREFIX + "calendar"

    private fun unfoldTheCalendar() {
        rule.onNodeWithTag(toggleTag).performClick()
        waitFor { countTag(DAY_RANGE_MONTH_TAG_PREFIX + YearMonth.of(2026, 12)) > 0 }
    }

    private fun cell(n: Int) = rule.onNodeWithTag(DAY_RANGE_DAY_TAG_PREFIX + day(n))

    private fun tap(vararg days: Int) = days.forEach { cell(it).performClick() }

    private fun apply() {
        rule.onNodeWithTag(FILTER_APPLY_TAG).performClick()
        waitFor { countTag(FILTER_APPLY_TAG) == 0 }
    }

    private fun stateOf(tag: String): String? = rule.onNodeWithTag(tag).fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)

    private fun hint(): String =
        rule.onNodeWithTag(DAY_RANGE_HINT_TAG).fetchSemanticsNode().config[SemanticsProperties.Text].joinToString("") { it.text }

    /** The texts the row «Otro día o rango» is read with: the label, and under it the value line when there is one. */
    private fun rowTexts(): List<String> =
        rule.onNodeWithTag(toggleTag).fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text }

    @Test
    fun theRowOtroDiaORangoIsFoldedAndUnfoldsTheCalendarOnDecember2026() {
        launch()
        openTheFilter()

        assertEquals("Plegado", stateOf(toggleTag))
        assertEquals(0, countTag(DAY_RANGE_MONTH_TAG_PREFIX + YearMonth.of(2026, 12)))

        unfoldTheCalendar()

        assertEquals("Desplegado", stateOf(toggleTag))
        rule.onNodeWithTag(DAY_RANGE_MONTH_TAG_PREFIX + YearMonth.of(2026, 12)).assertIsDisplayed()
        rule.onNodeWithText("Diciembre 2026").assertIsDisplayed()
    }

    @Test
    fun tappingTheEighthAndTheTwelfthAndApplyingLeavesOnlyThoseDaysWithTheRangeChip() {
        launch()
        val before = file.readBytes()
        openTheFilter()
        unfoldTheCalendar()

        tap(8, 12)
        // Nothing is applied before «Aplicar filtro».
        assertNull(appliedDays)
        apply()

        waitFor { count("hecha 13") == 0 }
        assertEquals(DayFilter.Range(day(8), day(12)), appliedDays)
        for (kept in listOf("hecha 8", "hecha 10", "hecha 12")) assertEquals(kept, 1, count(kept))
        for (gone in listOf("hecha 7", "hecha 13")) assertEquals(gone, 0, count(gone))
        rule.onNodeWithTag(ACTIVE_DAY_CHIP_TAG).assert(hasText(dayFilterLabel(DayFilter.Range(day(8), day(12)), today)))
        assertEquals("08.Dic.Mar – 12.Dic.Sab", dayFilterLabel(DayFilter.Range(day(8), day(12)), today))
        assertArrayEquals("nothing here writes to the file", before, file.readBytes())
    }

    @Test
    fun theSecondTapInEitherOrderCompletesTheRangeAndAThirdOneStartsAgain() {
        launch()
        openTheFilter()
        unfoldTheCalendar()

        tap(12, 8)
        apply()
        assertEquals(DayFilter.Range(day(8), day(12)), appliedDays)

        openTheFilter()
        unfoldTheCalendar()
        // The range that is applied has no pending tap: the next one is a first tap, which starts again.
        tap(13, 7)
        apply()
        assertEquals(DayFilter.Range(day(7), day(13)), appliedDays)
    }

    @Test
    fun theSameDayTwiceLeavesThatOneDayAndTheNextTapStartsAgain() {
        launch()
        openTheFilter()
        unfoldTheCalendar()

        tap(10, 10)
        rule.onNodeWithTag(DAY_RANGE_DAY_TAG_PREFIX + day(10)).assertContentDescriptionEquals("${label(10)}, con entradas, seleccionado")
        assertEquals("Toca un día; toca otro para elegir un rango.", hint())
        tap(12)
        apply()

        // 12 started a new pick instead of closing a range from the 10th.
        assertEquals(DayFilter.Range(day(12), day(12)), appliedDays)
    }

    @Test
    fun aDayWithNoEntriesCanBeTappedAndEveryStateIsRead() {
        launch()
        openTheFilter()
        unfoldTheCalendar()

        // No entries on the 9th, on the 11th or today; today is read as «hoy».
        cell(9).assertContentDescriptionEquals(label(9))
        cell(15).assertContentDescriptionEquals("${label(15)}, hoy")
        cell(8).assertContentDescriptionEquals("${label(8)}, con entradas")

        tap(8)
        cell(8).assertContentDescriptionEquals("${label(8)}, con entradas, seleccionado")
        tap(12)
        cell(8).assertContentDescriptionEquals("${label(8)}, con entradas, inicio del rango")
        cell(9).assertContentDescriptionEquals("${label(9)}, dentro del rango")
        cell(10).assertContentDescriptionEquals("${label(10)}, con entradas, dentro del rango")
        cell(12).assertContentDescriptionEquals("${label(12)}, con entradas, fin del rango")
        cell(13).assertContentDescriptionEquals("${label(13)}, con entradas")
        // A day with no entries was tapped: the range is whole, from the 9th.
        tap(9)
        cell(9).assertContentDescriptionEquals("${label(9)}, seleccionado")
    }

    @Test
    fun theHintSaysThatTheFirstTapWaits() {
        launch()
        openTheFilter()
        unfoldTheCalendar()

        assertEquals("Toca un día; toca otro para elegir un rango.", hint())
        tap(10)
        assertEquals("Toca otro día para completar el rango.", hint())
        tap(12)
        assertEquals("Toca un día; toca otro para elegir un rango.", hint())
    }

    /** Spec 01 section 6: at least 48 dp for what the day filter adds; the cells of its calendar are the exception (ADR-264 Q-5 a). */
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE) // Real fonts: the width of a chip is the width of its text.
    fun everyControlOfTheDayFilterButTheCellsOfItsCalendarIsATargetOf48Dp() {
        val small = mutableListOf<String>()
        fun assertTarget(name: String, node: SemanticsNode) {
            val width = node.size.width / rule.density.density
            val height = node.size.height / rule.density.density
            if (width < 47.9f || height < 47.9f) small += "$name is $width x $height dp"
        }
        launch()
        openTheFilter()
        unfoldTheCalendar()
        tap(8, 12)

        for (id in listOf("today", "yesterday", "last7", "calendar", "remove")) {
            assertTarget(id, rule.onNodeWithTag(FILTER_DAY_TAG_PREFIX + id).fetchSemanticsNode())
        }
        assertTarget("previous month", previousMonth().fetchSemanticsNode())
        assertTarget("next month", nextMonth().fetchSemanticsNode())
        apply()
        assertTarget("the day chip", rule.onNodeWithTag(ACTIVE_DAY_CHIP_TAG).fetchSemanticsNode())
        assertTarget("the button that clears the filter", rule.onNodeWithTag(CLEAR_FILTER_TAG).fetchSemanticsNode())

        assertEquals("smaller than 48 dp", emptyList<String>(), small)
    }

    @Test
    fun theCellsOfTheFilterAreNotTheCellsOfFechas() {
        launch()
        openTheFilter()
        unfoldTheCalendar()

        assertEquals(0, countTag(NAV_DAY_TAG_PREFIX + day(8)))
        assertEquals(1, countTag(DAY_RANGE_DAY_TAG_PREFIX + day(8)))
    }

    @Test
    fun choosingAShortcutAfterAPickReplacesItDropsThePendingTapAndPaintsItsDaysInTheOpenCalendar() {
        launch()
        openTheFilter()
        unfoldTheCalendar()
        tap(10)
        assertEquals("Toca otro día para completar el rango.", hint())

        rule.onNodeWithText("Hoy").performClick()

        rule.onNodeWithText("Hoy").assertIsSelected()
        cell(15).assertContentDescriptionEquals("${label(15)}, hoy, seleccionado")
        cell(10).assertContentDescriptionEquals("${label(10)}, con entradas")
        assertEquals("Toca un día; toca otro para elegir un rango.", hint())
        // The tap after the shortcut is a first tap: it does not complete a range with the 10th.
        tap(12)
        apply()
        assertEquals(DayFilter.Range(day(12), day(12)), appliedDays)
    }

    @Test
    fun theValueLineUnderTheRowShowsOnlyWithACalendarPick() {
        launch()
        openTheFilter()
        unfoldTheCalendar()
        val line = dayFilterLabel(DayFilter.Range(day(8), day(12)), today)
        assertEquals(listOf("Otro día o rango"), rowTexts())

        tap(8, 12)
        assertEquals(listOf("Otro día o rango", line), rowTexts())

        rule.onNodeWithText("Ayer").performClick()
        assertEquals("a shortcut has no value line", listOf("Otro día o rango"), rowTexts())
    }

    @Test
    fun quitarDiaShowsOnlyWithADayChosenAndTakesItOutOfTheDraft() {
        launch()
        openTheFilter()
        assertEquals(0, count("Quitar día"))

        rule.onNodeWithText("Ayer").performClick()
        rule.onNodeWithText("Quitar día").assertIsDisplayed()
        rule.onNodeWithText("Quitar día").performClick()

        assertEquals(0, count("Quitar día"))
        rule.onNodeWithTag(FILTER_DAY_TAG_PREFIX + "yesterday").assert(isNotSelected())
        apply()
        assertNull(appliedDays)
        assertEquals(0, countTag(ACTIVE_FILTER_ROW_TAG))
    }

    @Test
    fun quitarDiaAlsoTakesAwayACalendarPickAndTheFilterStaysOpen() {
        launch()
        openTheFilter()
        unfoldTheCalendar()
        tap(8, 12)
        rule.onNodeWithText("Quitar día").assertIsDisplayed()

        rule.onNodeWithText("Quitar día").performClick()

        assertEquals(0, count("Quitar día"))
        cell(10).assertContentDescriptionEquals("${label(10)}, con entradas")
        rule.onNodeWithTag(FILTER_APPLY_TAG).assertIsDisplayed()
    }

    @Test
    fun openingTheFilterAgainWithAOneDayFilterAppliedHasNoPendingTap() {
        launch()
        openTheFilter()
        unfoldTheCalendar()
        tap(10, 10)
        apply()
        assertEquals(DayFilter.Range(day(10), day(10)), appliedDays)

        openTheFilter()
        // A new opening starts folded.
        assertEquals("Plegado", stateOf(toggleTag))
        unfoldTheCalendar()
        assertEquals("Toca un día; toca otro para elegir un rango.", hint())
        tap(12)
        apply()

        assertEquals(DayFilter.Range(day(12), day(12)), appliedDays)
    }

    // ---- The calendar at its limits (months, empty file, bands across months) ----

    private val octoberAndDecember = arrayOf(
        heading(13), "- [x] hecha 13",
        dayHeading(LocalDate.of(2026, 10, 9)), "- [x] hecha octubre",
    )

    private fun monthTag(year: Int, month: Int) = DAY_RANGE_MONTH_TAG_PREFIX + YearMonth.of(year, month)

    private fun cellOf(date: LocalDate) = rule.onNodeWithTag(DAY_RANGE_DAY_TAG_PREFIX + date)

    private fun labelOf(date: LocalDate) = originalDateLabel(date, today)

    private fun previousMonth() = rule.onNodeWithContentDescription("Mes anterior")

    private fun nextMonth() = rule.onNodeWithContentDescription("Mes siguiente")

    @Test
    fun theArrowsWalkThroughMonthsWithNoEntriesAndStopDimmedAndDisabledAtTheBounds() {
        launch(octoberAndDecember)
        openTheFilter()
        unfoldTheCalendar()
        nextMonth().assertIsNotEnabled()
        previousMonth().assertIsEnabled()

        previousMonth().performClick()

        // November has no entries and is reachable: month by month, not entry by entry.
        assertEquals(1, countTag(monthTag(2026, 11)))
        cellOf(LocalDate.of(2026, 11, 9)).assertContentDescriptionEquals(labelOf(LocalDate.of(2026, 11, 9)))
        previousMonth().assertIsEnabled()
        nextMonth().assertIsEnabled()
        previousMonth().performClick()
        assertEquals(1, countTag(monthTag(2026, 10)))
        cellOf(LocalDate.of(2026, 10, 9)).assertContentDescriptionEquals("${labelOf(LocalDate.of(2026, 10, 9))}, con entradas")
        previousMonth().assertIsNotEnabled()
        previousMonth().performClick()
        assertEquals("a dimmed arrow does nothing", 1, countTag(monthTag(2026, 10)))
        nextMonth().performClick()
        nextMonth().performClick()
        assertEquals(1, countTag(monthTag(2026, 12)))
        nextMonth().assertIsNotEnabled()
    }

    @Test
    fun anAppliedRangeOutsideTheMonthsWidensThemAndTheCalendarOpensOnItsEnd() {
        launch(octoberAndDecember)
        val range = DayFilter.Range(LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 3))
        rule.runOnUiThread { viewModel.applyView(TagFilter(), range, false) }
        waitFor { appliedDays == range }

        openTheFilter()
        unfoldTheCalendar2(2027, 2)

        cellOf(LocalDate.of(2027, 2, 1)).assertContentDescriptionEquals("${labelOf(LocalDate.of(2027, 2, 1))}, inicio del rango")
        nextMonth().assertIsNotEnabled()
        previousMonth().performClick()
        previousMonth().performClick()
        assertEquals("the range's month and today's are reachable one from the other", 1, countTag(monthTag(2026, 12)))
    }

    private fun unfoldTheCalendar2(year: Int, month: Int) {
        rule.onNodeWithTag(toggleTag).performClick()
        waitFor { countTag(monthTag(year, month)) > 0 }
    }

    @Test
    fun withNoEntriesInTheFileTheCalendarShowsTheMonthOfTodayWithNoHighlightedDayAndADayCanStillBeChosen() {
        launch(emptyArray(), ready = "Aún no hay tareas terminadas")
        openTheFilter()
        unfoldTheCalendar()

        for (n in 1..31) cellOf(day(n)).assertContentDescriptionEquals(if (n == 15) "${label(15)}, hoy" else label(n))
        previousMonth().assertIsNotEnabled()
        nextMonth().assertIsNotEnabled()
        tap(3)
        apply()

        assertEquals(DayFilter.Range(day(3), day(3)), appliedDays)
    }

    @Test
    fun aRangeFromThe28thToThe3rdOfTheNextMonthShowsItsBandInEachOfTheTwoMonths() {
        launch(arrayOf(*journal, dayHeading(LocalDate.of(2026, 11, 20)), "- [x] hecha noviembre"))
        openTheFilter()
        unfoldTheCalendar()
        previousMonth().performClick()
        val nov = { n: Int -> LocalDate.of(2026, 11, n) }

        cellOf(nov(28)).performClick()
        nextMonth().performClick()
        // The month shown is where the user is: the first tap did not move it, and neither does the second.
        assertEquals(1, countTag(monthTag(2026, 12)))
        tap(3)
        assertEquals(1, countTag(monthTag(2026, 12)))

        cellOf(day(1)).assertContentDescriptionEquals("${label(1)}, dentro del rango")
        cellOf(day(2)).assertContentDescriptionEquals("${label(2)}, dentro del rango")
        cellOf(day(3)).assertContentDescriptionEquals("${label(3)}, fin del rango")
        cellOf(day(4)).assertContentDescriptionEquals(label(4))
        previousMonth().performClick()
        cellOf(nov(27)).assertContentDescriptionEquals(labelOf(nov(27)))
        cellOf(nov(28)).assertContentDescriptionEquals("${labelOf(nov(28))}, inicio del rango")
        cellOf(nov(29)).assertContentDescriptionEquals("${labelOf(nov(29))}, dentro del rango")
        cellOf(nov(30)).assertContentDescriptionEquals("${labelOf(nov(30))}, dentro del rango")
    }

    @Test
    fun aShortcutWhileTheCalendarIsOpenMovesItToTheMonthOfTheNewDayButATapInTheCalendarDoesNot() {
        launch(arrayOf(*journal, dayHeading(LocalDate.of(2026, 11, 20)), "- [x] hecha noviembre"))
        openTheFilter()
        unfoldTheCalendar()
        previousMonth().performClick()
        assertEquals(1, countTag(monthTag(2026, 11)))

        rule.onNodeWithText("Hoy").performClick()

        assertEquals("the month of the new day", 1, countTag(monthTag(2026, 12)))
        assertEquals(0, countTag(monthTag(2026, 11)))
        previousMonth().performClick()
        cellOf(LocalDate.of(2026, 11, 20)).performClick()
        assertEquals("a tap in the calendar does not move it", 1, countTag(monthTag(2026, 11)))
    }

    @Test
    fun quitarDiaFromAnotherMonthOpensTheCalendarOnTodaysMonthAgain() {
        launch(arrayOf(*journal, dayHeading(LocalDate.of(2026, 11, 20)), "- [x] hecha noviembre"))
        openTheFilter()
        unfoldTheCalendar()
        previousMonth().performClick()
        cellOf(LocalDate.of(2026, 11, 20)).performClick()
        assertEquals(1, countTag(monthTag(2026, 11)))

        rule.onNodeWithText("Quitar día").performClick()

        assertEquals(1, countTag(monthTag(2026, 12)))
    }

    @Test
    fun aSavedMonthThatIsNotAMonthIsNoMonthSoTheCalendarOpensByItsRule() {
        // T-06.1-09: a restored state is data; text that is not a month never throws.
        assertEquals(YearMonth.of(2026, 12), parseMonth("2026-12"))
        for (broken in listOf("", "nonsense", "2026-13", "2026-12-15", "12/2026", "\u0000")) assertNull(broken, parseMonth(broken))
    }

    // ---- Long texts at the narrowest widths and the largest font ----

    private fun layoutOf(node: SemanticsNode): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        return results.first()
    }

    /**
     * No ellipsized line, no line cut at the bottom and a text allowed to wrap (Robolectric lays glyphs out about one pixel
     * wide, so the real wrap is checked on the device; what is fixed here is that nothing is told to cut, and stays in its box).
     */
    private fun assertNeverCut(text: String, inside: Rect, nth: Int = 0) {
        val node = rule.onAllNodesWithText(text, useUnmergedTree = true)[nth].fetchSemanticsNode()
        val layout = layoutOf(node)
        for (line in 0 until layout.lineCount) assertFalse("$text line $line is not ellipsized", layout.isLineEllipsized(line))
        assertFalse("$text has no line cut at the bottom", layout.didOverflowHeight)
        assertEquals("$text may wrap", Int.MAX_VALUE, layout.layoutInput.maxLines)
        assertTrue("$text wraps instead of being cut", layout.layoutInput.softWrap)
        assertTrue("$text stays inside: ${node.boundsInRoot} in $inside", node.boundsInRoot.left >= inside.left - 1f && node.boundsInRoot.right <= inside.right + 1f)
    }

    @Test
    fun atFontScaleOnePointThreeAnd178DpTheDayBlockWrapsAndNoTextIsCut() {
        RuntimeEnvironment.setFontScale(1.3f)
        val range = DayFilter.Range(LocalDate.of(2025, 12, 8), LocalDate.of(2026, 1, 12))
        rule.setContent {
            DotmarkTheme {
                var days by remember { mutableStateOf<DayFilter?>(range) }
                Box(Modifier.width(178.7.dp).testTag("narrow")) {
                    DayFilterBlock(
                        days = days,
                        onChange = { days = it },
                        onSet = { days = it },
                        today = today,
                        entryDays = emptyList<MonthGroup>(),
                        tagPrefix = "narrow:",
                    )
                }
            }
        }
        rule.onNodeWithTag("narrow:calendar").performClick()
        waitFor { countTag(DAY_RANGE_HINT_TAG) > 0 }
        val box = rule.onNodeWithTag("narrow").fetchSemanticsNode().boundsInRoot

        for (text in listOf("Día", "Quitar día", "Hoy", "Ayer", "Últimos 7 días", "Otro día o rango", dayFilterLabel(range, today))) {
            assertNeverCut(text, box)
        }
        rule.onNodeWithTag(DAY_RANGE_HINT_TAG).fetchSemanticsNode().let { node ->
            val layout = layoutOf(node)
            assertFalse(layout.didOverflowHeight)
            assertEquals(Int.MAX_VALUE, layout.layoutInput.maxLines)
            assertTrue(node.boundsInRoot.right <= box.right + 1f)
        }
        // The chips are in the row of the block and never wider than it.
        for (id in listOf("today", "yesterday", "last7")) {
            val chip = rule.onNodeWithTag("narrow:$id").fetchSemanticsNode().boundsInRoot
            assertTrue("$id inside the block", chip.left >= box.left - 1f && chip.right <= box.right + 1f)
        }
        // The value line is the text of the pick, under the label of the row, in one place and no more.
        assertEquals(listOf("Otro día o rango", dayFilterLabel(range, today)), rowTexts("narrow:calendar"))
    }

    private fun rowTexts(tag: String): List<String> =
        rule.onNodeWithTag(tag).fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text }

    @Test
    fun aTwoYearRangeIsOneChipThatMayWrapOnlyAfterTheEnDashAndNeverOverlapsQuitarFiltroInA246DpRow() {
        RuntimeEnvironment.setFontScale(1.3f)
        val range = DayFilter.Range(LocalDate.of(2025, 12, 8), LocalDate.of(2027, 1, 12))
        val text = dayFilterLabel(range, today)
        rule.setContent {
            DotmarkTheme {
                Box(Modifier.width(246.dp).testTag("row")) {
                    ActiveFilterRow(
                        filter = TagFilter(),
                        tagColor = { Color.Magenta },
                        onChange = {},
                        onClear = {},
                        dayLabel = text,
                        onRemoveDay = {},
                        daySpoken = dayFilterSpokenLabel(range, today),
                    )
                }
            }
        }
        val row = rule.onNodeWithTag("row").fetchSemanticsNode().boundsInRoot
        val chip = rule.onNodeWithTag(ACTIVE_DAY_CHIP_TAG).fetchSemanticsNode().boundsInRoot
        val clear = rule.onNodeWithTag(CLEAR_FILTER_TAG).fetchSemanticsNode().boundsInRoot

        assertTrue("the chip does not exceed the row: $chip in $row", chip.left >= row.left - 1f && chip.right <= row.right + 1f)
        assertFalse("it never overlaps «Quitar filtro»", chip.overlaps(clear))
        assertNeverCut(text, row)
        // One range is one chip, and the only plain space of its text is the one after the en dash: that is where it breaks.
        assertEquals(1, countTag(ACTIVE_DAY_CHIP_TAG))
        assertEquals(1, text.count { it == ' ' })
        assertTrue(text.contains("\u00A0\u2013 "))
    }

    // ---- The same day filter in the sidebar of the open Fold (06.1-07, ADR-224, D-04, D-15, D-17) -----------------------

    private fun navList() = rule.onNode(hasScrollAction() and hasAnyAncestor(hasTestTag(NAV_PANE_TAG)))

    /** Scrolls the panel to the node tagged [tag], as the panel is a lazy column. */
    private fun inPanel(tag: String): SemanticsNodeInteraction {
        navList().performScrollToNode(hasTestTag(tag))
        rule.waitForIdle()
        return rule.onNodeWithTag(tag)
    }

    private val inlineToggle = INLINE_DAY_TAG_PREFIX + DAY_CALENDAR_TOGGLE_TAG

    private fun unfoldTheSidebarFilter() {
        inPanel(NAV_FILTERS_TAG).performClick()
        waitFor { countTag(inlineToggle) > 0 }
    }

    private fun unfoldTheSidebarCalendar() {
        inPanel(inlineToggle).performClick()
        waitFor { countTag(DAY_RANGE_MONTH_TAG_PREFIX + YearMonth.of(2026, 12)) > 0 }
    }

    private fun sidebarCell(n: Int) = inPanel(DAY_RANGE_DAY_TAG_PREFIX + day(n))

    private fun tapInTheSidebar(vararg days: Int) = days.forEach {
        sidebarCell(it).performClick()
        rule.waitForIdle()
    }

    private fun viewOf(list: ListScreen) = viewModel.views.value.getValue(ViewKey.OfList(list))

    private fun showsOnly(vararg kept: Int) {
        for (n in listOf(7, 8, 10, 12, 13)) waitFor { count("hecha $n") == (if (n in kept) 1 else 0) }
    }

    @Test
    @Config(qualifiers = TWO_PANES)
    fun inTheSidebarTheFirstTapNarrowsTheListAtOnceTheSecondCompletesTheRangeAndTheThirdStartsAgain() {
        launch()
        val before = file.readBytes()
        unfoldTheSidebarFilter()
        unfoldTheSidebarCalendar()
        assertEquals("Toca un día; toca otro para elegir un rango.", hintOfTheSidebar())

        tapInTheSidebar(10)

        showsOnly(10)
        assertEquals(DayFilter.Range(day(10), day(10)), viewOf(ListScreen.TERMINADAS).days)
        assertEquals("the hint asks for another day", "Toca otro día para completar el rango.", hintOfTheSidebar())
        tapInTheSidebar(12)
        showsOnly(10, 12)
        assertEquals(DayFilter.Range(day(10), day(12)), viewOf(ListScreen.TERMINADAS).days)
        tapInTheSidebar(7)
        showsOnly(7)
        assertEquals("the third tap starts again", DayFilter.Range(day(7), day(7)), viewOf(ListScreen.TERMINADAS).days)

        inPanel(INLINE_DAY_TAG_PREFIX + DAY_REMOVE_TAG).performClick()
        showsOnly(7, 8, 10, 12, 13)
        assertNull(viewOf(ListScreen.TERMINADAS).days)
        assertEquals("no day left, no «Quitar día»", 0, countTag(INLINE_DAY_TAG_PREFIX + DAY_REMOVE_TAG))
        assertArrayEquals("nothing here writes to the file", before, file.readBytes())
    }

    private fun hintOfTheSidebar(): String =
        inPanel(DAY_RANGE_HINT_TAG).fetchSemanticsNode().config[SemanticsProperties.Text].joinToString("") { it.text }

    @Test
    @Config(qualifiers = TWO_PANES)
    fun aDayAloneLightsTheFiltrosRowAndEachListKeepsItsOwnDayWithNoTapWaitingOnTheOther() {
        launch()
        unfoldTheSidebarFilter()
        unfoldTheSidebarCalendar()
        assertFalse(stateOfTheRow().contains("Filtro activo"))

        tapInTheSidebar(10)
        showsOnly(10)
        assertTrue("a day alone lights the dot", stateOfTheRow().contains("Filtro activo"))
        assertEquals("the tags are not touched", TagFilter(), viewOf(ListScreen.TERMINADAS).filter)

        // Another list has its own day, and the tap that was waiting on this one does not complete a range there.
        rule.runOnUiThread { viewModel.navigate(Screen.Home) }
        waitFor { viewModel.screen.value == Screen.Home }
        assertNull("Pendientes has no day", viewOf(ListScreen.PENDIENTES).days)
        assertFalse(stateOfTheRow().contains("Filtro activo"))
        unfoldTheSidebarCalendar()
        tapInTheSidebar(12)
        assertEquals(DayFilter.Range(day(12), day(12)), viewOf(ListScreen.PENDIENTES).days)
        assertEquals("Terminadas kept its own", DayFilter.Range(day(10), day(10)), viewOf(ListScreen.TERMINADAS).days)

        // Back on Terminadas the tap that was waiting is gone: the next one is a first tap.
        rule.runOnUiThread { viewModel.navigate(Screen.Entries(ListScreen.TERMINADAS)) }
        waitFor { viewModel.screen.value == Screen.Entries(ListScreen.TERMINADAS) }
        unfoldTheSidebarCalendar()
        tapInTheSidebar(13)
        assertEquals(DayFilter.Range(day(13), day(13)), viewOf(ListScreen.TERMINADAS).days)
        assertEquals(DayFilter.Range(day(12), day(12)), viewOf(ListScreen.PENDIENTES).days)
    }

    /** Done tasks of Terminadas, some tagged CASA, to tell the tags of the sidebar apart from its day. */
    private val taggedJournal = arrayOf(
        heading(13), "- [x] hecha 13",
        heading(12), "- [x] \$CASA: hecha 12",
        heading(10), "- [x] \$CASA: hecha 10",
        heading(8), "- [x] hecha 8",
    )

    @Test
    @Config(qualifiers = TWO_PANES)
    fun aTapOnATagChipOfTheTagsBlockKeepsTheDayOfTheListAndTheSecondTapTakesOutOnlyTheTags() {
        launch(taggedJournal)
        val before = file.readBytes()
        unfoldTheSidebarFilter()
        unfoldTheSidebarCalendar()
        tapInTheSidebar(8, 12)
        showsOnly(8, 10, 12)
        val days = DayFilter.Range(day(8), day(12))
        assertEquals(days, viewOf(ListScreen.TERMINADAS).days)

        inPanel(NAV_TAG_TAG_PREFIX + "CASA").performClick()

        showsOnly(10, 12)
        assertEquals("the tag replaces only the tags", setOf("CASA"), viewOf(ListScreen.TERMINADAS).filter.included)
        assertEquals("DayFilter.Range is kept by the tap on the tag", days, viewOf(ListScreen.TERMINADAS).days)
        assertTrue("the Filtros row stays lit", stateOfTheRow().contains("Filtro activo"))

        inPanel(NAV_TAG_TAG_PREFIX + "CASA").performClick()

        showsOnly(8, 10, 12)
        assertFalse("the second tap on the only tag removes the tags", viewOf(ListScreen.TERMINADAS).filter.isActive)
        assertEquals("and leaves the day", days, viewOf(ListScreen.TERMINADAS).days)
        assertArrayEquals("nothing here writes to the file", before, file.readBytes())
    }

    private fun stateOfTheRow(): String =
        inPanel(NAV_FILTERS_TAG).fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription).orEmpty()

    @Test
    @Config(qualifiers = TWO_PANES)
    fun aTapInTheFiltersCalendarNeverOpensADayAndOneInFechasNeverChangesTheFilter() {
        launch()
        unfoldTheSidebarFilter()
        unfoldTheSidebarCalendar()

        tapInTheSidebar(8)
        assertEquals("still the list, not a day", Screen.Entries(ListScreen.TERMINADAS), viewModel.screen.value)

        inPanel(NAV_DAY_TAG_PREFIX + day(12)).performClick()
        waitFor { viewModel.screen.value == Screen.Day(day(12)) }
        assertEquals("the filter of the list was not changed by «Fechas»", DayFilter.Range(day(8), day(8)), viewOf(ListScreen.TERMINADAS).days)
        assertNull("and the day view holds no day", viewModel.views.value.getValue(ViewKey.OfDay).days)
    }

    @Test
    @Config(qualifiers = TWO_PANES)
    fun theCalendarOfTheFilterStartsAtTheSameEdgeAndIsAsWideAsTheOneOfFechas() {
        launch()
        unfoldTheSidebarFilter()
        unfoldTheSidebarCalendar()

        val own = sidebarCell(8).fetchSemanticsNode()
        val fechas = inPanel(NAV_DAY_TAG_PREFIX + day(8)).fetchSemanticsNode()
        val own2 = sidebarCell(8).fetchSemanticsNode()

        assertEquals("the same left edge", fechas.boundsInRoot.left, own2.boundsInRoot.left, 1f)
        assertEquals("the same width", fechas.boundsInRoot.width, own2.boundsInRoot.width, 1f)
        assertTrue("a cell has a width", own.boundsInRoot.width > 10f)
    }
}
