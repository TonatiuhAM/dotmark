package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.DayFilter
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.ui.filter.ACTIVE_DAY_CHIP_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_APPLY_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.lists.FILTER_EMPTY_TAG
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
 * ADR-264 R-3, D-12, D-17: "today" follows the date. A return to the app on another day, and a midnight with the app open,
 * name the days again («Hoy», «Ayer», «Últimos 7 días») in the headings and in the filter, with no tap from the user and
 * no write to the file. The clock of the container is one the test can move.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h1400dp-xhdpi")
class TodayRefreshTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private class MovableClock(var date: LocalDate) : Clock {
        override fun today(): LocalDate = date
    }

    private val clock = MovableClock(LocalDate.of(2026, 12, 15))
    private val preferences = InMemoryPreferencesStore()
    private val watcher = FakeFileWatcher()
    private lateinit var file: File
    private lateinit var viewModel: AppViewModel
    private val shown = mutableStateOf<AppViewModel?>(null)

    private fun d(day: Int): String = dayHeading(LocalDate.of(2026, 12, day))

    private fun launch(vararg lines: String) {
        file = folder.newFile("bujo.md")
        file.writeBytes((listOf("# 2026", "") + lines).joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8))
        val repository = testRepository(prefs = preferences, watcher = watcher, debounceMillis = 50)
        runBlocking { repository.setActiveFile(file.absolutePath) }
        viewModel = AppViewModel(AppContainer(repository, preferences, PermissionChecker { true }, clock))
        shown.value = viewModel
        rule.setContent {
            shown.value?.let { current -> key(current) { DotmarkTheme { AppRoot(current) } } }
        }
        waitFor { countTag(SHELL_TITLE_TAG) > 0 }
        rule.runOnUiThread { viewModel.navigate(Screen.Entries(ListScreen.TERMINADAS)) }
        waitFor { viewModel.screen.value == Screen.Entries(ListScreen.TERMINADAS) }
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

    private fun headingTop(text: String): Float = rule.onNode(isHeading() and hasText(text)).fetchSemanticsNode().boundsInRoot.top

    @Test
    fun aHeadingChangesItsWordsWhenTheDayChangesKeepsItsPlaceAndGrowsNoDateLine() {
        launch(d(15), "- [x] hecha de hoy")
        waitFor { count("hecha de hoy") > 0 }
        rule.onAllNodes(isHeading() and hasText("Hoy · 15.Dic.Mar")).assertCountEquals(1)
        val top = headingTop("Hoy · 15.Dic.Mar")
        val before = file.readBytes()

        clock.date = LocalDate.of(2026, 12, 16)
        rule.runOnUiThread { viewModel.refreshToday() }

        waitFor { count("Hoy · 15.Dic.Mar") == 0 }
        rule.onAllNodes(isHeading() and hasText("Ayer · 15.Dic.Mar")).assertCountEquals(1)
        assertEquals(top, headingTop("Ayer · 15.Dic.Mar"), 0.5f)
        assertEquals("no row grows a date line", 0, rule.onAllNodes(hasText("15.Dic.Mar") and isHeading().not()).fetchSemanticsNodes().size)
        assertEquals(1, count("hecha de hoy"))
        assertEquals(LocalDate.of(2026, 12, 16), viewModel.today.value)
        assertArrayEquals("a change of day writes nothing", before, file.readBytes())
    }

    @Test
    fun theFilterHoyKeepsItsChipAndListsTheNewDayAfterMidnight() {
        launch(d(15), "- [x] hecha de hoy", d(14), "- [x] hecha de ayer")
        waitFor { count("hecha de hoy") > 0 }
        rule.onNodeWithContentDescription("Filtros").performClick()
        waitFor { countTag(FILTER_APPLY_TAG) > 0 }
        rule.onNodeWithTag(FILTER_DAY_TAG_PREFIX + "today").performClick()
        rule.onNodeWithTag(FILTER_APPLY_TAG).performClick()
        waitFor { countTag(FILTER_APPLY_TAG) == 0 && count("hecha de ayer") == 0 }
        assertEquals(1, count("hecha de hoy"))

        clock.date = LocalDate.of(2026, 12, 16)
        rule.runOnUiThread { viewModel.refreshToday() }

        waitFor { countTag(FILTER_EMPTY_TAG) > 0 }
        assertEquals(0, count("hecha de hoy"))
        assertEquals(0, count("hecha de ayer"))
        assertEquals(DayFilter.Today, viewModel.views.value.getValue(ViewKey.OfList(ListScreen.TERMINADAS)).days)
        rule.onAllNodes(hasText("Hoy") and androidx.compose.ui.test.hasTestTag(ACTIVE_DAY_CHIP_TAG)).assertCountEquals(1)
    }

    @Test
    fun goingToTheBackgroundAndBackAfterTheClockMovedRefreshesTheHeadingsWithNoOtherAction() {
        launch(d(15), "- [x] hecha de hoy")
        waitFor { count("hecha de hoy") > 0 }
        rule.onAllNodes(isHeading() and hasText("Hoy · 15.Dic.Mar")).assertCountEquals(1)

        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        rule.waitForIdle()
        clock.date = LocalDate.of(2026, 12, 16)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()

        waitFor { count("Hoy · 15.Dic.Mar") == 0 }
        rule.onAllNodes(isHeading() and hasText("Ayer · 15.Dic.Mar")).assertCountEquals(1)
        assertTrue(viewModel.today.value == LocalDate.of(2026, 12, 16))
    }
}
