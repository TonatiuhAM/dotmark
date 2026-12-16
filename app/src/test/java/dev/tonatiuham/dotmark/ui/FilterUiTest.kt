package dev.tonatiuham.dotmark.ui

import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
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
import dev.tonatiuham.dotmark.domain.settings.AppSettings
import dev.tonatiuham.dotmark.domain.tags.Combiner
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.ui.filter.ACTIVE_DAY_CHIP_TAG
import dev.tonatiuham.dotmark.ui.filter.ACTIVE_FILTER_ROW_TAG
import dev.tonatiuham.dotmark.ui.filter.CLEAR_FILTER_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_APPLY_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_EXCLUDE_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.FILTER_GROUP_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_INCLUDE_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.lists.FILTER_EMPTY_CLEAR_TAG
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
 * TAG-01..03, NOTE-03 and the empty-by-filter state of STATE-01 end to end over real temp files (spec 09): the filter
 * sheet and the chip row on Pendientes and Notas, one filter per screen, nothing kept across a restart, group-by-tag
 * with its order and its entries in every group, the empty-by-filter state and a tag that leaves the file.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h1000dp")
class FilterUiTest {
    @get:Rule val rule = createComposeRule()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 2)
    private val day1 = LocalDate.of(2026, 12, 1)
    private val preferences = InMemoryPreferencesStore()
    private var watcher = FakeFileWatcher()
    private lateinit var file: File
    private lateinit var viewModel: AppViewModel
    private val shown = mutableStateOf<AppViewModel?>(null)

    private fun journal(vararg lines: String): ByteArray =
        (listOf("# 2026", "", dayHeading(day1)) + lines).joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)

    private fun newViewModel(): AppViewModel {
        val repository = testRepository(prefs = preferences, watcher = watcher, debounceMillis = 50)
        runBlocking { repository.setActiveFile(file.absolutePath) }
        return AppViewModel(AppContainer(repository, preferences, PermissionChecker { true }, Clock { today }))
    }

    /** Opens the app on a file with [lines] under the heading of 2026-12-01 and waits for the title. */
    private fun launch(vararg lines: String) = launchOver(journal(*lines))

    /** [launch] over the whole [bytes] of the file, for a journal with more than one day. */
    private fun launchOver(bytes: ByteArray) {
        file = folder.newFile("bujo.md")
        file.writeBytes(bytes)
        viewModel = newViewModel()
        shown.value = viewModel
        rule.setContent {
            shown.value?.let { current -> key(current) { DotmarkTheme { AppRoot(current) } } }
        }
        waitFor { countTag(SHELL_TITLE_TAG) > 0 }
    }

    /** Simulates an app restart: a new repository, container and ViewModel over the same file and preferences. */
    private fun restart() {
        watcher = FakeFileWatcher()
        viewModel = newViewModel()
        rule.runOnUiThread { shown.value = viewModel }
        rule.waitForIdle()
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

    private fun waitForText(text: String) = waitFor { count(text) > 0 }

    private fun waitForNoText(text: String) = waitFor { count(text) == 0 }

    private fun showScreen(screen: ListScreen) {
        rule.runOnUiThread { viewModel.navigate(Screen.Entries(screen)) }
        waitFor { viewModel.screen.value == Screen.Entries(screen) }
        rule.onNodeWithTag(SHELL_TITLE_TAG).assert(hasText(screen.displayName()))
    }

    private fun openFilterSheet() {
        rule.onNodeWithContentDescription("Filtros").performClick()
        waitFor { countTag(FILTER_APPLY_TAG) > 0 }
    }

    private fun applyFromSheet() {
        rule.onNodeWithTag(FILTER_APPLY_TAG).performClick()
        waitFor { countTag(FILTER_APPLY_TAG) == 0 }
    }

    /** Filters the current screen by the tags the user taps under Incluir and Excluir, through the Filtros circle and the sheet. */
    private fun filterBy(include: List<String> = emptyList(), exclude: List<String> = emptyList(), group: Boolean = false) {
        openFilterSheet()
        include.forEach { rule.onNodeWithTag(FILTER_INCLUDE_TAG_PREFIX + it).performClick() }
        exclude.forEach { rule.onNodeWithTag(FILTER_EXCLUDE_TAG_PREFIX + it).performClick() }
        if (group) rule.onNodeWithTag(FILTER_GROUP_TAG).performClick()
        applyFromSheet()
    }

    private fun chipsInRow(text: String) =
        rule.onAllNodes(hasText(text) and hasAnyAncestor(hasTestTag(ACTIVE_FILTER_ROW_TAG)))

    private fun chipCount(text: String): Int = chipsInRow(text).fetchSemanticsNodes().size

    private fun filtrosCircleIsMarkedActive(): Boolean =
        rule.onNodeWithContentDescription("Filtros").fetchSemanticsNode().config
            .getOrNull(SemanticsProperties.StateDescription) == "Filtro activo"

    private fun headingTop(text: String): Float =
        rule.onNode(hasText(text) and isHeading()).fetchSemanticsNode().boundsInRoot.top

    private fun fileLines(): List<String> = file.readText().removeSuffix("\n").split("\n")

    @Test
    fun filteringPendientesByATagShowsItsRowsAndAChildInheritingItAndMarksTheFiltrosCircle() {
        launch("- [ ] \$CASA: comprar pan", "\t- [ ] hijo sin tags propios", "- [ ] \$PSICO: llamar al doctor", "- [ ] sin etiqueta")
        waitForText("llamar al doctor")
        assertFalse("no filter before choosing one", filtrosCircleIsMarkedActive())
        assertEquals(0, countTag(ACTIVE_FILTER_ROW_TAG))

        filterBy(include = listOf("CASA"))

        waitForNoText("llamar al doctor")
        assertEquals(1, count("comprar pan"))
        assertEquals("a child without own tags inherits its parent's", 1, count("hijo sin tags propios"))
        assertEquals(0, count("sin etiqueta"))
        assertEquals(1, countTag(ACTIVE_FILTER_ROW_TAG))
        assertEquals(1, chipCount("CASA"))
        assertTrue("the Filtros circle says the filter is active", filtrosCircleIsMarkedActive())
    }

    @Test
    fun theFilterBelongsToItsScreenAndComesBackWhenReturning() {
        launch("- [ ] \$CASA: comprar pan", "- [ ] sin etiqueta", "- [x] \$CASA: hecha casa")
        filterBy(include = listOf("CASA"))
        waitForNoText("sin etiqueta")

        showScreen(ListScreen.TERMINADAS)

        assertEquals("no chip row on another screen", 0, countTag(ACTIVE_FILTER_ROW_TAG))
        assertFalse(filtrosCircleIsMarkedActive())
        waitForText("hecha casa")
        assertTrue(viewModel.views.value.getValue(ViewKey.OfList(ListScreen.TERMINADAS)).filter.isActive.not())

        showScreen(ListScreen.PENDIENTES)

        assertEquals(1, countTag(ACTIVE_FILTER_ROW_TAG))
        assertEquals(1, chipCount("CASA"))
        assertEquals(0, count("sin etiqueta"))
        assertTrue(filtrosCircleIsMarkedActive())
    }

    @Test
    fun aNewViewModelStartsWithNoFilterAndTheGroupModeOffAndNothingWasStored() {
        launch("- [ ] \$CASA: comprar pan", "- [ ] sin etiqueta")
        val settingsBefore = runBlocking { preferences.settings().first() }
        filterBy(include = listOf("CASA"), group = true)
        waitForNoText("sin etiqueta")
        assertTrue(viewModel.views.value.getValue(ViewKey.OfList(ListScreen.PENDIENTES)).grouped)

        restart()

        waitForText("sin etiqueta")
        assertEquals(1, count("comprar pan"))
        assertEquals(0, countTag(ACTIVE_FILTER_ROW_TAG))
        assertFalse(filtrosCircleIsMarkedActive())
        assertTrue(viewModel.views.value.values.all { !it.filter.isActive && !it.grouped })
        assertEquals("the filter and the group mode are not persisted", settingsBefore, runBlocking { preferences.settings().first() })
        assertEquals(AppSettings(), settingsBefore)
    }

    @Test
    fun applyingTheSameFilterTwiceGivesTheSameRowsAndASingleChipRow() {
        launch("- [ ] \$CASA: comprar pan", "- [ ] \$PSICO: llamar al doctor", "- [ ] sin etiqueta")
        filterBy(include = listOf("CASA"))
        waitForNoText("sin etiqueta")
        val rowsBefore = viewModel.current.value!!.rows.map { it.key }

        // The sheet opens on the current filter: confirming it untouched applies the same condition again.
        openFilterSheet()
        applyFromSheet()
        rule.waitForIdle()

        assertEquals(rowsBefore, viewModel.current.value!!.rows.map { it.key })
        assertEquals(1, count("comprar pan"))
        assertEquals(0, count("llamar al doctor"))
        assertEquals(1, countTag(ACTIVE_FILTER_ROW_TAG))
        assertEquals(1, chipCount("CASA"))
        assertEquals(1, viewModel.views.value.getValue(ViewKey.OfList(ListScreen.PENDIENTES)).filter.included.size)
    }

    @Test
    fun groupByTagOnNotasListsTheSectionsInOrderWithSinTagLastAndAMultiTagNoteInEachOfItsGroups() {
        launch("- \$CASA: nota casa", "- \$PSICO: \$CASA: nota doble", "- nota suelta")
        showScreen(ListScreen.NOTAS)
        waitForText("nota doble")
        val flatOrder = viewModel.current.value!!.rows.map { it.text }

        filterBy(group = true)

        waitFor { viewModel.content.value?.sections != null }
        val sections = viewModel.content.value!!.sections!!
        assertEquals(listOf<String?>("CASA", "PSICO", null), sections.map { it.tag })
        assertEquals(
            "inside a section the Notas order is kept",
            flatOrder.filter { it == "nota casa" || it == "nota doble" },
            sections[0].rows.map { it.text },
        )
        assertEquals(listOf("nota doble"), sections[1].rows.map { it.text })
        assertEquals(listOf("nota suelta"), sections[2].rows.map { it.text })
        waitFor { count("sin tag") > 0 }
        assertEquals("the note with two tags is in both groups", 2, count("nota doble"))
        assertTrue(headingTop("CASA") < headingTop("PSICO"))
        assertTrue(headingTop("PSICO") < headingTop("sin tag"))
        assertEquals("no filter is shown for the group mode alone", 0, countTag(ACTIVE_FILTER_ROW_TAG))
    }

    @Test
    fun filteringNotasByATagNoNoteHasShowsTheEmptyByFilterStateAndQuitarFiltroRestoresTheNotes() {
        launch("- [ ] \$URGENTE: tarea urgente", "- nota uno", "- nota dos")
        showScreen(ListScreen.NOTAS)
        waitForText("nota uno")

        filterBy(include = listOf("URGENTE"))

        waitForText("Ninguna entrada cumple el filtro")
        assertEquals("not the empty-file copy", 0, count("Aún no hay notas"))
        assertEquals(0, count("nota uno"))
        assertEquals(1, countTag(ACTIVE_FILTER_ROW_TAG))

        rule.onNodeWithTag(FILTER_EMPTY_CLEAR_TAG).performClick()

        waitForText("nota uno")
        assertEquals(1, count("nota dos"))
        assertEquals(0, count("Ninguna entrada cumple el filtro"))
        assertEquals(0, countTag(ACTIVE_FILTER_ROW_TAG))
        assertFalse(filtrosCircleIsMarkedActive())
    }

    @Test
    fun aTagThatLeavesTheFileDisappearsFromTheChipRowAndTheFilterBecomesInactive() {
        launch("- [ ] \$CASA: única con tag", "- [ ] otra")
        filterBy(include = listOf("CASA"))
        waitForNoText("otra")
        assertEquals(1, chipCount("CASA"))
        rule.waitUntil(5_000) { watcher.isStarted }

        file.writeBytes(journal("- [ ] única con tag", "- [ ] otra"))
        watcher.emit(null)

        waitFor { countTag(ACTIVE_FILTER_ROW_TAG) == 0 }
        waitForText("otra")
        assertEquals(1, count("única con tag"))
        assertFalse(filtrosCircleIsMarkedActive())
        assertFalse(viewModel.views.value.getValue(ViewKey.OfList(ListScreen.PENDIENTES)).filter.isActive)
        // The sheet no longer offers the vanished tag.
        openFilterSheet()
        assertEquals(0, countTag(FILTER_INCLUDE_TAG_PREFIX + "CASA"))
    }

    @Test
    fun pendientesWithNoMatchKeepsThePlusAndTheFilteredRecentDoneBlockBesideTheEmptyByFilterState() {
        launch("- [ ] \$PSICO: solo psico", "- [x] \$CASA: hecha casa", "- [x] hecha suelta")
        waitForText("hecha suelta")

        filterBy(include = listOf("CASA"))

        waitForText("Ninguna entrada cumple el filtro")
        assertEquals(0, count("solo psico"))
        assertEquals("recent done gets the same condition", 1, count("hecha casa"))
        assertEquals(0, count("hecha suelta"))
        assertEquals(1, count("Ver todas"))
        rule.onNodeWithContentDescription("Agregar").assertExists()
    }

    @Test
    fun excludingATagHidesItsRowsAndShowsANoChip() {
        launch("- [ ] \$CASA: comprar pan", "- [ ] \$URGENTE: pagar luz", "- [ ] sin etiqueta")

        filterBy(exclude = listOf("URGENTE"))

        waitForNoText("pagar luz")
        assertEquals(1, count("comprar pan"))
        assertEquals(1, count("sin etiqueta"))
        assertEquals(1, chipCount("NO URGENTE"))
    }

    @Test
    fun removingTheChipsClearsTheFilterAndTheRowsComeBack() {
        launch("- [ ] \$CASA: comprar pan", "- [ ] \$PSICO: llamar al doctor")
        filterBy(include = listOf("CASA", "PSICO"), exclude = emptyList())
        // CASA and PSICO with Y: no task has both.
        waitForText("Ninguna entrada cumple el filtro")

        chipsInRow("PSICO").onFirst().performClick()
        waitForText("comprar pan")
        assertEquals(1, chipCount("CASA"))
        assertEquals(0, chipCount("PSICO"))

        chipsInRow("CASA").onFirst().performClick()

        waitForText("llamar al doctor")
        assertEquals(0, countTag(ACTIVE_FILTER_ROW_TAG))
        assertFalse(filtrosCircleIsMarkedActive())
    }

    @Test
    fun groupByTagOnPendientesShowsHeadersAndACircleTapWritesTheTask() {
        launch("- [ ] \$CASA: comprar pan", "- [ ] sin etiqueta")
        val original = file.readBytes()

        filterBy(group = true)

        waitFor { count("sin tag") > 0 }
        assertEquals(1, count("comprar pan"))
        assertEquals(1, count("sin etiqueta"))
        assertTrue(headingTop("CASA") < headingTop("sin tag"))

        rule.onAllNodesWithContentDescription("Marcar como hecha").onFirst().performClick()
        waitFor { !file.readBytes().contentEquals(original) }

        assertTrue(fileLines().contains("- [x] \$CASA: comprar pan"))
        assertTrue(fileLines().contains("- [ ] sin etiqueta"))
    }

    @Test
    fun backClosesTheFilterSheetFirstAndStaysOnTheScreen() {
        launch("- [ ] \$CASA: comprar pan")
        openFilterSheet()
        assertTrue(viewModel.filterSheetOpen.value)

        var consumed = false
        rule.runOnUiThread { consumed = viewModel.onBack() }
        waitFor { countTag(FILTER_APPLY_TAG) == 0 }

        assertTrue(consumed)
        assertFalse(viewModel.filterSheetOpen.value)
        assertEquals(Screen.Home, viewModel.screen.value)
        assertNotNull(viewModel.content.value)
        rule.onNodeWithText("comprar pan").assertExists()
    }

    // ---- The day filter (ADR-264 D-05, D-16, D-17, D-21) ----

    /** Two days: today (the 2nd) and yesterday (the 1st), with tasks, done tasks and notes in each. */
    private fun twoDays(withCasa: Boolean = true): ByteArray {
        val casa = if (withCasa) "\$CASA: " else ""
        return listOf(
            "# 2026", "",
            dayHeading(today), "- [ ] ${casa}hoy casa", "- [ ] \$PSICO: hoy psico", "- [x] hecha hoy",
            dayHeading(day1), "- [ ] ${casa}ayer casa", "- [ ] ayer suelta", "- [x] hecha ayer", "- nota ayer",
        ).joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)
    }

    private fun viewOf(list: ListScreen): ScreenView = viewModel.views.value.getValue(ViewKey.OfList(list))

    private fun applyDay(days: DayFilter?, filter: TagFilter = TagFilter(), grouped: Boolean = false) {
        rule.runOnUiThread { viewModel.applyView(filter, days, grouped) }
        rule.waitForIdle()
    }

    @Test
    fun aDayOnTerminadasDoesNotReachNotasAndIsThereOnReturn() {
        launchOver(twoDays())
        showScreen(ListScreen.TERMINADAS)
        waitForText("hecha ayer")

        applyDay(DayFilter.Today)

        waitForNoText("hecha ayer")
        assertEquals("only the day of today is left", 1, count("hecha hoy"))
        assertEquals(DayFilter.Today, viewOf(ListScreen.TERMINADAS).days)

        showScreen(ListScreen.NOTAS)

        waitForText("nota ayer")
        assertEquals("no chip row on another list", 0, countTag(ACTIVE_FILTER_ROW_TAG))
        assertEquals(0, countTag(ACTIVE_DAY_CHIP_TAG))
        assertFalse(filtrosCircleIsMarkedActive())
        assertNull("Notas has no day", viewOf(ListScreen.NOTAS).days)
        assertNull("Pendientes has no day", viewOf(ListScreen.PENDIENTES).days)

        showScreen(ListScreen.TERMINADAS)

        waitForNoText("hecha ayer")
        assertEquals(1, countTag(ACTIVE_DAY_CHIP_TAG))
        rule.onNodeWithTag(ACTIVE_DAY_CHIP_TAG).assert(hasText("Hoy"))
        assertEquals(DayFilter.Today, viewOf(ListScreen.TERMINADAS).days)
    }

    @Test
    fun aNewViewModelStartsWithNoDayAndNothingWasStored() {
        launchOver(twoDays())
        val settingsBefore = runBlocking { preferences.settings().first() }
        applyDay(DayFilter.Yesterday)
        waitForNoText("hoy casa")
        assertEquals(DayFilter.Yesterday, viewOf(ListScreen.PENDIENTES).days)

        restart()

        waitForText("hoy casa")
        assertEquals(1, count("ayer casa"))
        assertEquals(0, countTag(ACTIVE_DAY_CHIP_TAG))
        assertEquals(0, countTag(ACTIVE_FILTER_ROW_TAG))
        assertFalse(filtrosCircleIsMarkedActive())
        assertTrue("no list starts with a day", viewModel.views.value.values.all { it.days == null })
        assertEquals("the day is not persisted", settingsBefore, runBlocking { preferences.settings().first() })
        assertEquals(AppSettings(), settingsBefore)
    }

    @Test
    fun withADayAndTwoTagsTheRowShowsTheDayFirstThenTheTagsWithTheirCombinerAndQuitarFiltro() {
        launchOver(twoDays())
        applyDay(DayFilter.Today, TagFilter(included = linkedSetOf("CASA", "PSICO"), combiner = Combiner.OR))
        waitForNoText("ayer casa")

        assertEquals(1, countTag(ACTIVE_DAY_CHIP_TAG))
        assertEquals(1, chipCount("CASA"))
        assertEquals(1, chipCount("PSICO"))
        assertEquals("the combiner between the two tags", 1, chipCount("O"))
        assertEquals(1, countTag(CLEAR_FILTER_TAG))
        val day = rule.onNodeWithTag(ACTIVE_DAY_CHIP_TAG).fetchSemanticsNode().boundsInRoot
        val casa = chipsInRow("CASA").onFirst().fetchSemanticsNode().boundsInRoot
        val psico = chipsInRow("PSICO").onFirst().fetchSemanticsNode().boundsInRoot
        fun before(first: androidx.compose.ui.geometry.Rect, second: androidx.compose.ui.geometry.Rect) =
            first.top < second.top || (first.top == second.top && first.left < second.left)
        assertTrue("the day chip is first, before the tags", before(day, casa) && before(day, psico))
        assertTrue("the tags keep their order", before(casa, psico))
        assertTrue(filtrosCircleIsMarkedActive())
    }

    @Test
    fun aTapOnTheDayChipKeepsTheTagsAndQuitarFiltroTakesBothAndLeavesTheGroupMode() {
        launchOver(twoDays())
        val tags = TagFilter(included = linkedSetOf("CASA"))
        applyDay(DayFilter.Today, tags, grouped = true)
        waitForNoText("ayer casa")

        rule.onNodeWithTag(ACTIVE_DAY_CHIP_TAG).performClick()

        waitFor { countTag(ACTIVE_DAY_CHIP_TAG) == 0 }
        assertNull("only the day goes", viewOf(ListScreen.PENDIENTES).days)
        assertEquals("the tags stay", tags, viewOf(ListScreen.PENDIENTES).filter)
        assertTrue("the group mode stays", viewOf(ListScreen.PENDIENTES).grouped)
        assertEquals(1, chipCount("CASA"))
        waitForText("ayer casa")

        applyDay(DayFilter.Today, tags, grouped = true)
        waitForNoText("ayer casa")
        rule.onNodeWithTag(CLEAR_FILTER_TAG).performClick()

        waitFor { countTag(ACTIVE_FILTER_ROW_TAG) == 0 }
        assertNull(viewOf(ListScreen.PENDIENTES).days)
        assertFalse(viewOf(ListScreen.PENDIENTES).filter.isActive)
        assertTrue("the group mode is left as it was", viewOf(ListScreen.PENDIENTES).grouped)
        assertFalse(filtrosCircleIsMarkedActive())
        waitForText("hoy psico")
        assertEquals(1, count("ayer casa"))
    }

    @Test
    fun aDayAloneMarksTheFiltrosCircleAndShowsOnlyTheDayChip() {
        launchOver(twoDays())
        assertFalse(filtrosCircleIsMarkedActive())

        applyDay(DayFilter.Yesterday)

        waitForNoText("hoy casa")
        assertTrue("a day alone lights the circle", filtrosCircleIsMarkedActive())
        assertEquals(1, countTag(ACTIVE_FILTER_ROW_TAG))
        assertEquals(1, countTag(ACTIVE_DAY_CHIP_TAG))
        assertFalse("no tag chip", viewOf(ListScreen.PENDIENTES).filter.isActive)
        assertEquals(0, chipCount("CASA"))
    }

    @Test
    fun theDayChipIsReadAsFiltroPorDiaAyerWithTheClickLabelQuitar() {
        launchOver(twoDays())
        applyDay(DayFilter.Yesterday)
        waitForNoText("hoy casa")

        val chip = rule.onNodeWithTag(ACTIVE_DAY_CHIP_TAG)
        chip.assertContentDescriptionEquals("Filtro por día: Ayer")
        chip.assert(hasText("Ayer"))
        assertEquals("Quitar", chip.fetchSemanticsNode().config[SemanticsActions.OnClick].label)
    }

    @Test
    fun aTagThatLeavesTheFileGoesFromTheRowAndTheDayStays() {
        launchOver(twoDays())
        applyDay(DayFilter.Today, TagFilter(included = linkedSetOf("CASA")))
        waitForNoText("hoy psico")
        assertEquals(1, chipCount("CASA"))
        rule.waitUntil(5_000) { watcher.isStarted }

        file.writeBytes(twoDays(withCasa = false))
        watcher.emit(null)

        waitFor { chipCount("CASA") == 0 }
        assertEquals("the day chip stays", 1, countTag(ACTIVE_DAY_CHIP_TAG))
        assertEquals(DayFilter.Today, viewOf(ListScreen.PENDIENTES).days)
        assertFalse(viewOf(ListScreen.PENDIENTES).filter.isActive)
        waitForText("hoy psico")
        assertEquals("the day still narrows the list", 0, count("ayer suelta"))
        assertTrue(filtrosCircleIsMarkedActive())
    }
}
