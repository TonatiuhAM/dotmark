package dev.tonatiuham.dotmark.ui

import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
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
import dev.tonatiuham.dotmark.ui.filter.ACTIVE_DAY_CHIP_TAG
import dev.tonatiuham.dotmark.ui.filter.ACTIVE_FILTER_ROW_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_APPLY_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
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

    private fun d(day: Int): String = dayHeading(LocalDate.of(2026, 12, day))

    /** Opens the app on a file with [lines] under the heading `# 2026` and waits for the title. */
    private fun launch(vararg lines: String) {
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
}
