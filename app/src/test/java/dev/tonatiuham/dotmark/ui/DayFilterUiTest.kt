package dev.tonatiuham.dotmark.ui

import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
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
import dev.tonatiuham.dotmark.domain.projection.originalDateLabel
import dev.tonatiuham.dotmark.ui.filter.ACTIVE_DAY_CHIP_TAG
import dev.tonatiuham.dotmark.ui.filter.ACTIVE_FILTER_ROW_TAG
import dev.tonatiuham.dotmark.ui.filter.DAY_RANGE_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.DAY_RANGE_HINT_TAG
import dev.tonatiuham.dotmark.ui.filter.DAY_RANGE_MONTH_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.FILTER_APPLY_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

/**
 * ADR-264 D-04, D-15, D-17 end to end over real temp files, one pane, today fixed at 2026-12-15: in the popover the user
 * unfolds «Otro día o rango», taps a day and another, and «Aplicar filtro» narrows the list to that range. The calendar is
 * drawn from the pure rule `pickDay`; nothing is applied before the button and nothing here writes to the file.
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

    private fun launch(vararg lines: String = journal) {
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
        waitFor { count("hecha 13") > 0 }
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
}
