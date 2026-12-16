package dev.tonatiuham.dotmark.ui

import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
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
import dev.tonatiuham.dotmark.ui.filter.FILTER_APPLY_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.FILTER_INCLUDE_TAG_PREFIX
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
 * Spec 05 §7, «Cualquier lista se puede recortar por día y por tag a la vez» (phase 06.1, criteria 3 and 6), on the lists the
 * other tests do not drive end to end: Migradas, Canceladas and Notas. Through the real popover (a day shortcut, a tag chip,
 * «Aplicar filtro») over a real temp file, today fixed at 2026-12-15; the bytes of the file are the same before and after.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h1400dp-xhdpi")
class DayAndTagEveryListUiTest {
    @get:Rule val rule = createComposeRule()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 15)
    private val shown = mutableStateOf<AppViewModel?>(null)
    private lateinit var file: File
    private lateinit var viewModel: AppViewModel

    private fun count(text: String) = rule.onAllNodesWithText(text).fetchSemanticsNodes().size

    private fun countTag(tag: String) = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    private fun waitFor(condition: () -> Boolean) {
        val end = System.currentTimeMillis() + 10_000
        rule.waitForIdle()
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "condition not met" }
            Thread.sleep(10)
            rule.waitForIdle()
        }
    }

    /** [marker] is the bullet of the list under test: `[>]`, `[-]` or none for a note. */
    private fun dayAndTagNarrowTheList(list: ListScreen, marker: String) {
        val prefix = if (marker.isEmpty()) "- " else "- $marker "
        val lines = listOf(
            "# 2026", "",
            dayHeading(today), "${prefix}\$CASA: hoy casa", "${prefix}hoy suelta",
            dayHeading(today.minusDays(1)), "${prefix}\$CASA: ayer casa", "${prefix}\$PSICO: ayer psico", "${prefix}ayer suelta",
        )
        file = folder.newFile("bujo.md")
        file.writeBytes(lines.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8))
        val preferences = InMemoryPreferencesStore()
        val repository = testRepository(prefs = preferences, watcher = FakeFileWatcher(), debounceMillis = 50)
        runBlocking { repository.setActiveFile(file.absolutePath) }
        viewModel = AppViewModel(AppContainer(repository, preferences, PermissionChecker { true }, Clock { today }))
        shown.value = viewModel
        rule.setContent { shown.value?.let { current -> key(current) { DotmarkTheme { AppRoot(current) } } } }
        waitFor { countTag(SHELL_TITLE_TAG) > 0 }
        rule.runOnUiThread { viewModel.navigate(Screen.Entries(list)) }
        waitFor { count("ayer casa") > 0 }
        val all = listOf("hoy casa", "hoy suelta", "ayer casa", "ayer psico", "ayer suelta")
        assertEquals("the list starts with all five rows", all.map { 1 }, all.map { count(it) })
        val before = file.readBytes()

        rule.onNodeWithContentDescription("Filtros").performClick()
        waitFor { countTag(FILTER_APPLY_TAG) > 0 }
        rule.onNodeWithTag(FILTER_DAY_TAG_PREFIX + "yesterday").performClick()
        rule.onNodeWithTag(FILTER_INCLUDE_TAG_PREFIX + "CASA").performClick()
        rule.onNodeWithTag(FILTER_APPLY_TAG).performClick()
        waitFor { countTag(FILTER_APPLY_TAG) == 0 }
        waitFor { count("hoy casa") == 0 }

        val view = viewModel.views.value.getValue(ViewKey.OfList(list))
        assertEquals(DayFilter.Yesterday, view.days)
        assertEquals(setOf("CASA"), view.filter.included)
        assertEquals("only the row of yesterday with CASA is left", listOf(0, 0, 1, 0, 0), all.map { count(it) })
        assertArrayEquals("nothing here writes to the file", before, file.readBytes())
    }

    @Test
    fun yesterdayAndCasaTogetherNarrowMigradasAndLeaveTheFileAsItWas() = dayAndTagNarrowTheList(ListScreen.MIGRADAS, "[>]")

    @Test
    fun yesterdayAndCasaTogetherNarrowCanceladasAndLeaveTheFileAsItWas() = dayAndTagNarrowTheList(ListScreen.CANCELADAS, "[-]")

    @Test
    fun yesterdayAndCasaTogetherNarrowNotasAndLeaveTheFileAsItWas() = dayAndTagNarrowTheList(ListScreen.NOTAS, "")
}
