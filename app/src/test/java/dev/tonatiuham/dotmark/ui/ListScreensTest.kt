package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.modelOf
import dev.tonatiuham.dotmark.domain.projection.ListOptions
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.projection.Projections
import dev.tonatiuham.dotmark.domain.projection.originalDateLabel
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasText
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
import java.io.File
import java.time.LocalDate

/**
 * VIEW-01..03, NOTE-01, TAG-01 and the list side of STATE-01 under Robolectric: the five entry lists, their empty
 * states, the recent-done block with "Ver todas", date labels and chips, the format banner, the loading indicator over
 * previous rows and the live reload of an external change.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ListScreensTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 2)
    private val day1 = LocalDate.of(2026, 12, 1)
    private val preferences = InMemoryPreferencesStore()
    private val watcher = FakeFileWatcher()
    private lateinit var file: File
    private lateinit var viewModel: AppViewModel

    private fun journal(vararg lines: String): ByteArray =
        (listOf("# 2026", "", dayHeading(day1)) + lines).joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)

    private fun container(): AppContainer {
        val repository = testRepository(prefs = preferences, watcher = watcher, debounceMillis = 50)
        file = folder.newFile("bujo.md")
        return AppContainer(repository, preferences, PermissionChecker { true }, Clock { today })
    }

    /** Opens the app on a file with [lines] under the heading of 2026-12-01 and waits for the title. */
    private fun launch(vararg lines: String) {
        val container = container()
        file.writeBytes(journal(*lines))
        runBlocking { container.repository.setActiveFile(file.absolutePath) }
        viewModel = AppViewModel(container)
        rule.setContent { AppRoot(viewModel) }
        rule.waitUntil(5_000) { tagCount(SHELL_TITLE_TAG) > 0 }
    }

    private fun tagCount(tag: String): Int = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    private fun title() = rule.onNodeWithTag(SHELL_TITLE_TAG)

    private fun show(list: ListScreen) {
        rule.runOnUiThread { viewModel.navigate(Screen.Entries(list)) }
        rule.waitForIdle()
        title().assertTextEquals(list.displayName())
    }

    private fun count(text: String): Int = rule.onAllNodesWithText(text).fetchSemanticsNodes().size

    private fun waitForText(text: String) = rule.waitUntil(5_000) { count(text) > 0 }

    private fun waitForNoText(text: String) = rule.waitUntil(5_000) { count(text) == 0 }

    private fun hasLineThrough(text: String): Boolean {
        val results = mutableListOf<TextLayoutResult>()
        rule.onAllNodesWithText(text)[0].fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action
            ?.invoke(results)
        return results.single().layoutInput.style.textDecoration == TextDecoration.LineThrough
    }

    @Test
    fun aFileWithOnlyDoneTasksShowsTheEmptyPendientesTheRecentBlockAndVerTodasOpensTerminadas() {
        launch("- [x] hecha uno", "- [x] hecha dos")

        title().assertTextEquals("Pendientes")
        rule.onNodeWithText("No tienes tareas pendientes").assertIsDisplayed()
        rule.onNodeWithText("Toca + para agregar una.").assertIsDisplayed()
        rule.onNodeWithContentDescription("Agregar").assertIsDisplayed()
        // The rows start under the circles' room (ADR-247): the recent block is scrolled to.
        rule.onNodeWithTag(SHELL_LIST_TAG).performScrollToNode(hasText("Ver todas"))
        rule.onNodeWithText("hecha uno").assertIsDisplayed()
        rule.onNodeWithText("hecha dos").assertIsDisplayed()
        assertTrue("the recent done rows are dimmed and struck through", hasLineThrough("hecha uno"))

        rule.onNodeWithText("Ver todas").performClick()
        rule.waitForIdle()

        title().assertTextEquals("Terminadas")
        assertEquals(2, rule.onAllNodesWithContentDescription("Marcar como pendiente").fetchSemanticsNodes().size)
    }

    @Test
    fun settingTheRecentDoneCountToZeroHidesTheBlockAndVerTodasWithoutARestart() {
        launch("- [x] hecha uno", "- [ ] pendiente")
        // The rows start under the circles' room (ADR-247) and the blocks have headers (ADR-248): the block is scrolled to.
        rule.onNodeWithTag(SHELL_LIST_TAG).performScrollToNode(hasText("Ver todas"))
        rule.onNodeWithText("Ver todas").assertIsDisplayed()
        rule.onNodeWithText("hecha uno").assertIsDisplayed()

        runBlocking { preferences.setRecentDoneCount(0) }

        waitForNoText("Ver todas")
        assertEquals(0, count("hecha uno"))
        rule.onNodeWithText("pendiente").assertIsDisplayed()
    }

    @Test
    fun theRecentBlockShowsOnlyAsManyDoneTasksAsTheSettingSays() {
        launch("- [x] hecha uno", "- [x] hecha dos", "- [x] hecha tres")
        runBlocking { preferences.setRecentDoneCount(2) }

        // The block is under the empty state and its header (ADR-248): it is scrolled to before it is counted.
        rule.onNodeWithTag(SHELL_LIST_TAG).performScrollToNode(hasText("Ver todas"))
        rule.waitUntil(5_000) { count("hecha tres") == 0 }
        // Same day, file order: the first two done tasks remain.
        assertEquals(1, count("hecha uno"))
        assertEquals(1, count("hecha dos"))
        rule.onNodeWithText("Ver todas").assertIsDisplayed()
    }

    @Test
    fun everyScreenShowsItsEmptyCopyWhenItHasNothingToList() {
        launch("- [ ] solo una pendiente")

        show(ListScreen.TERMINADAS)
        rule.onNodeWithText("Aún no hay tareas terminadas").assertIsDisplayed()
        show(ListScreen.MIGRADAS)
        rule.onNodeWithText("Aún no hay tareas migradas").assertIsDisplayed()
        show(ListScreen.CANCELADAS)
        rule.onNodeWithText("Aún no hay tareas canceladas").assertIsDisplayed()
        show(ListScreen.NOTAS)
        rule.onNodeWithText("Aún no hay notas").assertIsDisplayed()
        show(ListScreen.PENDIENTES)
        assertEquals(0, count("No tienes tareas pendientes"))
    }

    @Test
    fun aDoneParentWithAPendingChildShowsBothAndTheParentIsStruckThrough() {
        launch("- [x] padre hecho", "\t- [ ] hijo pendiente")
        runBlocking { preferences.setRecentDoneCount(0) }
        waitForNoText("Ver todas")

        rule.onNodeWithText("padre hecho").assertIsDisplayed()
        rule.onNodeWithText("hijo pendiente").assertIsDisplayed()
        assertTrue(hasLineThrough("padre hecho"))
        assertFalse(hasLineThrough("hijo pendiente"))
    }

    @Test
    fun anEmptyTextTaskKeepsATappableRowOfAtLeast48dp() {
        launch("- [ ] ", "- [ ] siguiente")

        val circles = rule.onAllNodesWithContentDescription("Marcar como hecha")
        assertEquals(2, circles.fetchSemanticsNodes().size)
        val first = circles[0].fetchSemanticsNode().boundsInRoot
        val second = circles[1].fetchSemanticsNode().boundsInRoot
        val density = rule.activity.resources.displayMetrics.density
        assertTrue("the empty row is at least 48 dp tall", second.top - first.top >= 48.dp.value * density)
    }

    @Test
    fun aMigratedOriginalWithoutACopyIsAbsentFromPendientesAndPresentInMigradas() {
        launch("- [>] migrada sin copia", "- [ ] otra")

        assertEquals(0, count("migrada sin copia"))
        rule.onNodeWithText("otra").assertIsDisplayed()
        show(ListScreen.MIGRADAS)
        rule.onNodeWithText("migrada sin copia").assertIsDisplayed()
    }

    @Test
    fun eachRowShowsItsOriginalDateAndATaggedRowShowsItsChip() {
        launch("- [ ] \$PSICO: con etiqueta", "- [ ] sin etiqueta")
        val label = originalDateLabel(day1, today)

        assertEquals("one date line under each entry", 2, count(label))
        rule.onNodeWithText("PSICO").assertIsDisplayed()
        rule.onNodeWithText("con etiqueta").assertIsDisplayed()
    }

    @Test
    fun theDateLabelAddsTheYearOnlyWhenItIsNotTheCurrentOne() {
        val container = container()
        file.writeBytes(
            listOf("# 2025", "", dayHeading(LocalDate.of(2025, 12, 31)), "- [ ] del año pasado")
                .joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8),
        )
        runBlocking { container.repository.setActiveFile(file.absolutePath) }
        viewModel = AppViewModel(container)
        rule.setContent { AppRoot(viewModel) }
        waitForText("del año pasado")

        assertEquals(1, count(originalDateLabel(LocalDate.of(2025, 12, 31), today)))
        assertTrue(originalDateLabel(LocalDate.of(2025, 12, 31), today).endsWith(" · 2025"))
    }

    @Test
    fun notesFollowTheShowNotesSettingLive() {
        // The note is under the heading of today: Pendientes only shows today's notes (ADR-264 D-01).
        launch("- [ ] tarea del día", "", dayHeading(today), "- nota del día")
        rule.onNodeWithText("nota del día").assertIsDisplayed()

        runBlocking { preferences.setShowNotes(false) }

        waitForNoText("nota del día")
        rule.onNodeWithText("tarea del día").assertIsDisplayed()
        // Notas itself is not affected by the setting (spec 08 section 3).
        show(ListScreen.NOTAS)
        rule.onNodeWithText("nota del día").assertIsDisplayed()
    }

    @Test
    fun aNoteOfTodayShowsInPendientesEvenWithNoTaskAndANoteOfYesterdayDoesNot() {
        launch("- nota de ayer", "", dayHeading(today), "- nota de hoy")

        rule.onNodeWithText("nota de hoy").assertIsDisplayed()
        assertEquals("yesterday's note is not in Pendientes", 0, count("nota de ayer"))
        show(ListScreen.NOTAS)
        rule.onNodeWithText("nota de hoy").assertIsDisplayed()
        rule.onNodeWithText("nota de ayer").assertIsDisplayed()
    }

    @Test
    fun theNotesSettingHidesTodaysNoteInPendientesAndChangesNothingInTerminadas() {
        launch("- [x] hecha", "", dayHeading(today), "- nota de hoy", "- [x] hecha de hoy")
        show(ListScreen.TERMINADAS)
        val before = listOf(count("hecha"), count("hecha de hoy"), count("nota de hoy"))
        assertEquals("Terminadas holds no loose note", 0, before[2])

        runBlocking { preferences.setShowNotes(false) }
        rule.waitForIdle()

        assertEquals(before, listOf(count("hecha"), count("hecha de hoy"), count("nota de hoy")))
        show(ListScreen.PENDIENTES)
        assertEquals(0, count("nota de hoy"))
        runBlocking { preferences.setShowNotes(true) }
        waitForText("nota de hoy")
    }

    @Test
    fun oneMalformedEntryShowsTheSingularFormatBannerAndRevisarOpensTheList() {
        launch("  - [ ] mal sangrada", "- [ ] bien")

        rule.onNodeWithText("Hay 1 problema de formato").assertIsDisplayed()
        assertFalse(viewModel.formatListOpen.value)
        rule.onNodeWithText("Revisar").performClick()
        rule.waitForIdle()
        assertTrue(viewModel.formatListOpen.value)
    }

    @Test
    fun threeMalformedEntriesShowThePluralFormatBanner() {
        launch("  - [ ] uno", "  - [ ] dos", "  - [ ] tres")

        rule.onNodeWithText("Hay 3 problemas de formato").assertIsDisplayed()
    }

    @Test
    fun aCleanFileShowsNoFormatBanner() {
        launch("- [ ] bien", "- bien también")

        assertEquals(0, count("Revisar"))
        assertEquals(0, rule.onAllNodesWithText("Hay 1 problema de formato").fetchSemanticsNodes().size)
    }

    @Test
    fun theLoadingIndicatorShowsOverThePreviousRows() {
        // The repository publishes Loading only before its first read, so a Loading that follows a Loaded cannot be
        // staged through it; the screen the root renders in that case is composed directly with the previous projection.
        val container = container()
        viewModel = AppViewModel(container)
        val previous = Projections.pendientes(modelOf(String(journal("- [ ] fila previa"), Charsets.UTF_8)), ListOptions(today = LocalDate.now()))
        rule.mainClock.autoAdvance = false
        rule.setContent { EntriesScreen(viewModel, Screen.Home, previous, recentDone = null, menuOpen = false, loading = true) }
        rule.mainClock.advanceTimeBy(100)

        rule.onNodeWithContentDescription("Cargando").assertIsDisplayed()
        rule.onNodeWithText("fila previa").assertIsDisplayed()
    }

    @Test
    fun aNoteRewrittenOutsideTheAppUpdatesTheNotasListAfterTheDebounce() {
        launch("- nota original")
        show(ListScreen.NOTAS)
        rule.onNodeWithText("nota original").assertIsDisplayed()
        rule.waitUntil(5_000) { watcher.isStarted }

        file.writeBytes(journal("- nota cambiada fuera"))
        watcher.emit(null)

        waitForText("nota cambiada fuera")
        assertEquals(0, count("nota original"))
    }
}
