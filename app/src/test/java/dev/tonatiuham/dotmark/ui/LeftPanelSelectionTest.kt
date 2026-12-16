package dev.tonatiuham.dotmark.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.FileRepository
import dev.tonatiuham.dotmark.data.GatedReadFileOps
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.DayFilter
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.projection.Projections
import dev.tonatiuham.dotmark.domain.projection.daysWithEntries
import dev.tonatiuham.dotmark.domain.tags.Combiner
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.ui.settings.SettingsViewModel
import dev.tonatiuham.dotmark.ui.settings.activePathOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.file.Paths
import java.time.LocalDate

/**
 * LAY-04, day view in the ViewModel (D-01, D-04, Q3, ADR-207 reading c): the content of a Screen.Day is the day
 * projection, the Fechas index follows the file, one filter slot serves every day, and a day that vanishes from the
 * file (an external edit) returns the app to Pendientes without a filter and writes nothing. Real temp files, a fake
 * watcher and a small debounce stand for the editor outside the app. Synthetic text only.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LeftPanelSelectionTest {
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 4)
    private val d1 = LocalDate.of(2026, 12, 1)
    private val d2 = LocalDate.of(2026, 12, 2)
    private val d3 = LocalDate.of(2026, 12, 3)

    private lateinit var file: File
    private lateinit var repository: FileRepository
    private lateinit var watcher: FakeFileWatcher
    private lateinit var viewModel: AppViewModel
    private lateinit var container: AppContainer
    private lateinit var second: File

    /** Reads go straight to disk until a test holds the read of one file (a slow disk). */
    private lateinit var ops: GatedReadFileOps

    /** Holds the ViewModel so the test can clear it: its scope must not outlive the Main dispatcher set for the test. */
    private val store = ViewModelStore()

    /** The one of the settings a test made, if any. */
    private var settingsModel: SettingsViewModel? = null

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        if (::ops.isInitialized) ops.release()
        settingsModel?.endAndWait()
        val scope = if (::viewModel.isInitialized) viewModel.viewModelScope.coroutineContext.job else null
        store.clear()
        // Its producers on Dispatchers.Default end after the cancel and resume on Main: wait for them while Main is set,
        // or their resume fails after resetMain and is reported in a later test of the same JVM.
        if (scope != null) runBlocking { withTimeout(5_000) { scope.join() } }
        Dispatchers.resetMain()
    }

    private fun bytesOf(lines: List<String>): ByteArray = lines.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)

    /** Three days: "uno" (tagged CASA) on 12-01, "dos" and a child on 12-02, "tres" on 12-03. */
    private val journal = listOf(
        "# 2026", "",
        dayHeading(d1), "- [ ] \$CASA: uno", "",
        dayHeading(d2), "- [ ] dos", "\t- [x] hijo de dos", "",
        dayHeading(d3), "- [ ] tres",
    )

    /** The same journal without the 12-02 day. */
    private val withoutD2 = listOf(
        "# 2026", "",
        dayHeading(d1), "- [ ] \$CASA: uno", "",
        dayHeading(d3), "- [ ] tres",
    )

    private fun open(bytes: ByteArray = bytesOf(journal), withSecondFile: Boolean = false) {
        file = folder.newFile("bujo.md")
        file.writeBytes(bytes)
        second = folder.newFile("otro.md")
        second.writeBytes(bytesOf(listOf("# 2026", "", dayHeading(d3), "- [ ] otro")))
        val preferences = InMemoryPreferencesStore()
        watcher = FakeFileWatcher()
        ops = GatedReadFileOps()
        repository = testRepository(ops = ops, prefs = preferences, watcher = watcher, debounceMillis = 50)
        runBlocking {
            // The second file is opened first, so it is in the recents when the first one becomes the active file.
            if (withSecondFile) repository.setActiveFile(second.absolutePath)
            repository.setActiveFile(file.absolutePath)
            repository.startObserving()
        }
        container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { today })
        viewModel = ViewModelProvider(store, AppViewModel.factory(container))[AppViewModel::class.java]
        waitFor { viewModel.repositoryState.value is RepositoryState.Loaded || viewModel.repositoryState.value is RepositoryState.ReadOnly }
    }

    private fun waitFor(timeoutMillis: Long = 5_000, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMillis
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "condition not met after $timeoutMillis ms" }
            Thread.sleep(10)
        }
    }

    private fun model() = (repository.state.value as RepositoryState.Loaded).model

    /** An editor outside the app rewrites the file; the watcher reports it and the repository reloads after its debounce. */
    private fun externalRewrite(bytes: ByteArray) {
        file.writeBytes(bytes)
        watcher.emit(null)
    }

    /** Waits until the content is the projection of [date]: the content before the navigation is another screen's. */
    private fun waitForDayContent(date: LocalDate) =
        waitFor { viewModel.content.value?.list?.rows?.let { rows -> rows.isNotEmpty() && rows.all { it.date == date } } == true }

    private fun listedDays() = viewModel.daysIndex.value.months.flatMap { it.days }

    private fun pendientesView() = viewModel.views.value.getValue(ViewKey.OfList(ListScreen.PENDIENTES))

    private fun filterPendientesByCasa(grouped: Boolean = false) {
        viewModel.applyView(TagFilter(included = setOf("CASA")), grouped)
        assertTrue(pendientesView().filter.isActive)
    }

    @Test
    fun navigatingToADayShowsTheRowsOfTheDayProjectionInFileOrder() {
        open()

        viewModel.navigate(Screen.Day(d2))

        waitForDayContent(d2)
        val expected = Projections.day(model(), d2).rows
        assertEquals(listOf("dos", "hijo de dos"), expected.map { it.text })
        assertEquals(expected, viewModel.content.value!!.list.rows)
        assertFalse("the day view does not filter the rows", viewModel.content.value!!.filteredEmpty)
    }

    @Test
    fun theDaysIndexIsTheDaysWithEntriesOfTheLoadedFileAndFollowsAnExternalEdit() {
        open()

        waitFor { viewModel.daysIndex.value.months.isNotEmpty() }
        assertEquals(DatesIndex(file.absolutePath, daysWithEntries(model())), viewModel.daysIndex.value)
        assertEquals(listOf(d3, d2, d1), listedDays())

        externalRewrite(bytesOf(withoutD2))

        waitFor { listedDays() == listOf(d3, d1) }
        assertEquals(DatesIndex(file.absolutePath, daysWithEntries(model())), viewModel.daysIndex.value)
    }

    @Test
    fun afterAFileSwitchTheDaysIndexCarriesTheNewFileWithItsDays() {
        open(withSecondFile = true)
        waitFor { viewModel.daysIndex.value.path == file.absolutePath }

        viewModel.onPanelRecent(second.absolutePath)

        // Review WR-01: the index and the file it belongs to are one value, so the calendar never pairs one file's days with
        // another file's path.
        waitFor { viewModel.daysIndex.value.path == second.absolutePath }
        assertEquals(DatesIndex(second.absolutePath, daysWithEntries(model())), viewModel.daysIndex.value)
    }

    @Test
    fun theDaysIndexIsEmptyWhenTheFileBecomesReadOnly() {
        open()
        waitFor { viewModel.daysIndex.value.months.isNotEmpty() }

        externalRewrite(byteArrayOf(0xC3.toByte(), 0x28, 0x0A))

        waitFor { viewModel.repositoryState.value is RepositoryState.ReadOnly }
        waitFor { viewModel.daysIndex.value.months.isEmpty() }
    }

    @Test
    fun aDayThatVanishesFromTheFileReturnsToPendientesWithoutAFilterAndWritesNothing() {
        open()
        filterPendientesByCasa(grouped = true)
        viewModel.navigate(Screen.Day(d2))
        waitForDayContent(d2)
        val written = bytesOf(withoutD2)

        externalRewrite(written)

        waitFor { viewModel.screen.value == Screen.Home }
        assertFalse("the Pendientes filter is cleared", pendientesView().filter.isActive)
        assertTrue("the group mode is kept", pendientesView().grouped)
        assertArrayEquals("the vanish rule writes nothing", written, file.readBytes())
    }

    @Test
    fun aTapOnADayThatIsNoLongerInTheFileDoesNothing() {
        open()
        filterPendientesByCasa()
        val written = bytesOf(withoutD2)
        externalRewrite(written)
        waitFor { listedDays() == listOf(d3, d1) }
        Thread.sleep(200)

        // Review IN-03: the calendar has not recomposed yet and still shows the 2nd highlighted; its tap must not open an empty
        // day view that nothing would leave (the vanish rule already ran for this file). A day without entries cannot be
        // tapped (ADR-208), so the tap does nothing.
        viewModel.onDay(d2)
        Thread.sleep(200)

        assertEquals(Screen.Home, viewModel.screen.value)
        assertTrue("the Pendientes filter stays", pendientesView().filter.isActive)
        assertArrayEquals(written, file.readBytes())
    }

    @Test
    fun aTapOnADayOfTheFileOpensItsDayView() {
        open()

        viewModel.onDay(d2)

        assertEquals(Screen.Day(d2), viewModel.screen.value)
        waitForDayContent(d2)
    }

    @Test
    fun aDayThatStaysInTheFileKeepsShowingWhenAnotherDayVanishes() {
        open()
        filterPendientesByCasa()
        viewModel.navigate(Screen.Day(d1))
        waitForDayContent(d1)

        externalRewrite(bytesOf(withoutD2))

        waitFor { listedDays() == listOf(d3, d1) }
        Thread.sleep(200)
        assertEquals(Screen.Day(d1), viewModel.screen.value)
        assertTrue("the Pendientes filter stays", pendientesView().filter.isActive)
    }

    @Test
    fun aVanishedDayRememberedAsTheReturnScreenOfTheSettingsIsReplacedByPendientesWithoutAFilter() {
        open()
        filterPendientesByCasa()
        viewModel.navigate(Screen.Day(d2))
        viewModel.navigate(Screen.Settings)
        assertEquals(Screen.Day(d2), viewModel.previousScreen)
        val written = bytesOf(withoutD2)

        externalRewrite(written)

        waitFor { viewModel.previousScreen == Screen.Home }
        assertEquals("the settings stay open", Screen.Settings, viewModel.screen.value)
        assertFalse(pendientesView().filter.isActive)
        assertTrue(viewModel.onBack())
        assertEquals(Screen.Home, viewModel.screen.value)
        assertArrayEquals(written, file.readBytes())
    }

    @Test
    fun oneFilterSlotServesEveryDay() {
        open()
        viewModel.navigate(Screen.Day(d1))
        viewModel.applyView(TagFilter(included = setOf("CASA")), grouped = false)
        assertEquals(setOf("CASA"), viewModel.views.value.getValue(ViewKey.OfDay).filter.included)
        assertFalse("the day filter is not the filter of Pendientes", pendientesView().filter.isActive)

        viewModel.navigate(Screen.Day(d2))

        assertEquals(setOf("CASA"), viewModel.views.value.getValue(ViewKey.OfDay).filter.included)
        waitFor { viewModel.content.value?.filteredEmpty == true }
        assertNotNull(viewModel.content.value)
        assertTrue("the shared filter applies to the other day", viewModel.content.value!!.list.rows.isEmpty())

        viewModel.clearFilter()

        assertFalse(viewModel.views.value.getValue(ViewKey.OfDay).filter.isActive)
    }

    @Test
    fun backFromADayGoesToPendientes() {
        open()
        viewModel.navigate(Screen.Day(d3))

        assertTrue(viewModel.onBack())

        assertEquals(Screen.Home, viewModel.screen.value)
    }

    @Test
    fun theFilterSheetOpenedOverADayFiltersTheDaySlot() {
        open()
        viewModel.navigate(Screen.Day(d1))

        viewModel.openFilter()

        assertEquals(ViewKey.OfDay, viewModel.filterSheet.value?.key)
    }

    /** Tags out of file order, so the alphabetical order of the panel is visible: B, then C, then A (and AB with both). */
    private val tagged = listOf(
        "# 2026", "",
        dayHeading(d1), "- [ ] \$B: b1", "- [x] \$C: c1", "- [x] \$A: \$B: ab", "",
        dayHeading(d2), "- [ ] sin tag", "- [x] \$A: a2",
    )

    /** The same journal after an external edit removed every entry tagged C. */
    private val withoutC = listOf(
        "# 2026", "",
        dayHeading(d1), "- [ ] \$B: b1", "- [x] \$A: \$B: ab", "",
        dayHeading(d2), "- [ ] sin tag", "- [x] \$A: a2",
    )

    private fun viewOf(key: ViewKey) = viewModel.views.value.getValue(key)

    private fun terminadas() = ViewKey.OfList(ListScreen.TERMINADAS)

    /** Shows Terminadas with the filter of the sheet: A or B included, C excluded, grouping on. */
    private fun terminadasWithAComplexFilter() {
        viewModel.navigate(Screen.Entries(ListScreen.TERMINADAS))
        viewModel.applyView(TagFilter(included = setOf("A", "B"), combiner = Combiner.OR, excluded = setOf("C")), grouped = true)
        assertEquals(setOf("A", "B"), viewOf(terminadas()).filter.included)
    }

    @Test
    fun aTagTapReplacesTheWholeFilterOfTheShownListAndKeepsTheGroupMode() {
        open(bytesOf(tagged))
        terminadasWithAComplexFilter()

        viewModel.onTagTap("b")

        val view = viewOf(terminadas())
        assertEquals(TagFilter(included = setOf("B")), view.filter)
        assertEquals(Combiner.AND, view.filter.combiner)
        assertTrue(view.filter.excluded.isEmpty())
        assertTrue("the group mode is not changed by a tag tap", view.grouped)
        assertFalse("another list keeps its own filter", pendientesView().filter.isActive)
        assertEquals(Screen.Entries(ListScreen.TERMINADAS), viewModel.screen.value)
    }

    @Test
    fun tappingTheOnlyIncludedTagClearsTheFilterAndAnotherTagReplacesIt() {
        open(bytesOf(tagged))
        viewModel.navigate(Screen.Entries(ListScreen.TERMINADAS))
        viewModel.onTagTap("A")
        assertEquals(setOf("A"), viewOf(terminadas()).filter.included)

        viewModel.onTagTap("C")
        assertEquals("another tag replaces the filter", TagFilter(included = setOf("C")), viewOf(terminadas()).filter)

        viewModel.onTagTap("C")
        assertFalse("the only included tag clears the filter", viewOf(terminadas()).filter.isActive)
    }

    @Test
    fun tappingAnIncludedTagOfSeveralReplacesTheFilterByThatTagOnly() {
        open(bytesOf(tagged))
        terminadasWithAComplexFilter()

        viewModel.onTagTap("A")

        assertEquals("not a toggle off: two tags were included", TagFilter(included = setOf("A")), viewOf(terminadas()).filter)
    }

    @Test
    fun onADayViewATagTapChangesTheSharedDaySlot() {
        open(bytesOf(tagged))
        viewModel.navigate(Screen.Day(d1))

        viewModel.onTagTap("B")

        assertEquals(TagFilter(included = setOf("B")), viewOf(ViewKey.OfDay).filter)
        assertFalse(pendientesView().filter.isActive)
        assertEquals(Screen.Day(d1), viewModel.screen.value)
        viewModel.navigate(Screen.Day(d2))
        assertEquals("the slot follows the user to the next day", setOf("B"), viewOf(ViewKey.OfDay).filter.included)
    }

    @Test
    fun aTagTapFromTheSettingsOpensPendientesFilteredByItAndWritesNothing() {
        open(bytesOf(tagged))
        val before = file.readBytes()
        viewModel.navigate(Screen.Entries(ListScreen.MIGRADAS))
        viewModel.navigate(Screen.Settings)

        viewModel.onTagTap("a")

        assertEquals(Screen.Home, viewModel.screen.value)
        assertEquals(TagFilter(included = setOf("A")), pendientesView().filter)
        assertArrayEquals(before, file.readBytes())
    }

    @Test
    fun aTagTapFromTheRitualOpensPendientesFilteredByItKeepingTheGroupModeAndWritesNothing() {
        open(bytesOf(tagged))
        val before = file.readBytes()
        viewModel.applyView(TagFilter(included = setOf("C"), excluded = setOf("B")), grouped = true)
        viewModel.openRitual()
        assertEquals(Screen.Ritual, viewModel.screen.value)

        viewModel.onTagTap("B")

        assertEquals(Screen.Home, viewModel.screen.value)
        assertEquals("the filter is replaced, not combined", TagFilter(included = setOf("B")), pendientesView().filter)
        assertTrue(pendientesView().grouped)
        assertFalse(viewModel.menuOpen.value)
        assertArrayEquals(before, file.readBytes())
    }

    @Test
    fun aTagSetByAPanelTapThatVanishesReturnsToPendientesWithoutAFilter() {
        open(bytesOf(tagged))
        viewModel.applyView(TagFilter(included = setOf("A")), grouped = true)
        viewModel.navigate(Screen.Entries(ListScreen.TERMINADAS))
        viewModel.onTagTap("C")
        val written = bytesOf(withoutC)

        externalRewrite(written)

        waitFor { viewModel.screen.value == Screen.Home }
        assertFalse("the Pendientes filter is cleared", pendientesView().filter.isActive)
        assertTrue("the group mode is kept", pendientesView().grouped)
        // The spec 09 prune of the Terminadas filter runs in its own collector, so it may land just after the screen change.
        waitFor { !viewOf(terminadas()).filter.isActive }
        assertArrayEquals("the rule writes nothing", written, file.readBytes())
    }

    @Test
    fun aTagSetByAPanelTapThatVanishesWhileAnotherScreenIsShownLeavesThatScreenAlone() {
        open(bytesOf(tagged))
        viewModel.navigate(Screen.Entries(ListScreen.TERMINADAS))
        viewModel.onTagTap("C")
        viewModel.navigate(Screen.Entries(ListScreen.MIGRADAS))

        externalRewrite(bytesOf(withoutC))

        waitFor { !viewOf(terminadas()).filter.isActive }
        Thread.sleep(200)
        assertEquals(Screen.Entries(ListScreen.MIGRADAS), viewModel.screen.value)
    }

    @Test
    fun aTagSetThroughTheFilterSheetThatVanishesIsPrunedAndTheScreenStays() {
        open(bytesOf(tagged))
        viewModel.navigate(Screen.Entries(ListScreen.TERMINADAS))
        viewModel.applyView(TagFilter(included = setOf("C")), grouped = false)
        assertEquals(setOf("C"), viewOf(terminadas()).filter.included)

        externalRewrite(bytesOf(withoutC))

        waitFor { !viewOf(terminadas()).filter.isActive }
        Thread.sleep(200)
        assertEquals("a sheet filter keeps the spec 09 prune only", Screen.Entries(ListScreen.TERMINADAS), viewModel.screen.value)
    }

    // ---- The day filter of the list, under the tags of the sidebar (ADR-264 D-21, ADR-264 reading 9) ----

    @Test
    fun aTagTapOnAListWithADayKeepsTheDayAndReplacesOnlyTheTags() {
        open(bytesOf(tagged))
        viewModel.navigate(Screen.Entries(ListScreen.TERMINADAS))
        viewModel.applyView(TagFilter(included = setOf("A", "B"), combiner = Combiner.OR, excluded = setOf("C")), DayFilter.Yesterday, grouped = true)

        viewModel.onTagTap("b")

        val view = viewOf(terminadas())
        assertEquals("the tags are replaced", TagFilter(included = setOf("B")), view.filter)
        assertEquals("DayFilter.Yesterday is kept by a tag tap", DayFilter.Yesterday, view.days)
        assertTrue("the group mode is kept", view.grouped)
        assertEquals(Screen.Entries(ListScreen.TERMINADAS), viewModel.screen.value)
    }

    @Test
    fun theSecondTapOnTheOnlyTagRemovesOnlyTheTagsAndTheDayStays() {
        open(bytesOf(tagged))
        viewModel.navigate(Screen.Entries(ListScreen.TERMINADAS))
        viewModel.applyView(TagFilter(), DayFilter.Range(d1, d2), grouped = false)

        viewModel.onTagTap("A")
        assertEquals(setOf("A"), viewOf(terminadas()).filter.included)
        assertEquals(DayFilter.Range(d1, d2), viewOf(terminadas()).days)

        viewModel.onTagTap("A")

        assertFalse("the only tag goes", viewOf(terminadas()).filter.isActive)
        assertEquals("DayFilter.Range stays after the second tap", DayFilter.Range(d1, d2), viewOf(terminadas()).days)
    }

    @Test
    fun aTagTapOnAListNeverTouchesTheDayOfAnotherList() {
        open(bytesOf(tagged))
        viewModel.applyView(TagFilter(), DayFilter.Today, grouped = false)
        viewModel.navigate(Screen.Entries(ListScreen.TERMINADAS))
        viewModel.applyView(TagFilter(), DayFilter.Yesterday, grouped = false)

        viewModel.onTagTap("A")

        assertEquals(DayFilter.Yesterday, viewOf(terminadas()).days)
        assertEquals("Pendientes keeps its own day and no tags", DayFilter.Today, pendientesView().days)
        assertFalse(pendientesView().filter.isActive)
    }

    @Test
    fun aTagTapFromTheRitualOpensPendientesWithTheTagAndTheDayItHad() {
        open(bytesOf(tagged))
        val before = file.readBytes()
        viewModel.applyView(TagFilter(included = setOf("C")), DayFilter.LastSevenDays, grouped = true)
        viewModel.openRitual()

        viewModel.onTagTap("B")

        assertEquals(Screen.Home, viewModel.screen.value)
        assertEquals(TagFilter(included = setOf("B")), pendientesView().filter)
        assertEquals("the day of Pendientes survives the ritual", DayFilter.LastSevenDays, pendientesView().days)
        assertTrue(pendientesView().grouped)
        assertArrayEquals(before, file.readBytes())
    }

    @Test
    fun aTagTapFromTheSettingsOpensPendientesWithTheTagAndTheDayItHad() {
        open(bytesOf(tagged))
        val before = file.readBytes()
        viewModel.applyView(TagFilter(), DayFilter.Yesterday, grouped = false)
        viewModel.navigate(Screen.Entries(ListScreen.MIGRADAS))
        viewModel.navigate(Screen.Settings)

        viewModel.onTagTap("a")

        assertEquals(Screen.Home, viewModel.screen.value)
        assertEquals(TagFilter(included = setOf("A")), pendientesView().filter)
        assertEquals("the day of Pendientes survives the settings", DayFilter.Yesterday, pendientesView().days)
        assertArrayEquals(before, file.readBytes())
    }

    @Test
    fun aPanelTagThatVanishesReturnsToPendientesWithNoTagsAndWithItsDay() {
        open(bytesOf(tagged))
        viewModel.applyView(TagFilter(included = setOf("A")), DayFilter.Range(d1, d2), grouped = true)
        viewModel.navigate(Screen.Entries(ListScreen.TERMINADAS))
        viewModel.onTagTap("C")
        val written = bytesOf(withoutC)

        externalRewrite(written)

        waitFor { viewModel.screen.value == Screen.Home }
        assertFalse("the tags of Pendientes are cleared", pendientesView().filter.isActive)
        assertEquals("the day of Pendientes stays", DayFilter.Range(d1, d2), pendientesView().days)
        assertTrue("the group mode is kept", pendientesView().grouped)
        assertArrayEquals(written, file.readBytes())
    }

    @Test
    fun aShownDayThatVanishesReturnsToPendientesWithNoTagsAndWithItsDay() {
        open()
        viewModel.applyView(TagFilter(included = setOf("CASA")), DayFilter.Range(d1, d3), grouped = true)
        viewModel.navigate(Screen.Day(d2))
        waitForDayContent(d2)
        val written = bytesOf(withoutD2)

        externalRewrite(written)

        waitFor { viewModel.screen.value == Screen.Home }
        assertFalse("the tags of Pendientes are cleared", pendientesView().filter.isActive)
        assertEquals("the day filter of Pendientes stays", DayFilter.Range(d1, d3), pendientesView().days)
        assertTrue(pendientesView().grouped)
        assertArrayEquals(written, file.readBytes())
    }

    @Test
    fun aVanishedDayRememberedAsTheReturnOfTheSettingsKeepsTheDayOfPendientes() {
        open()
        viewModel.applyView(TagFilter(included = setOf("CASA")), DayFilter.Range(d1, d3), grouped = false)
        viewModel.navigate(Screen.Day(d2))
        viewModel.navigate(Screen.Settings)
        val written = bytesOf(withoutD2)

        externalRewrite(written)

        waitFor { viewModel.previousScreen == Screen.Home }
        assertFalse(pendientesView().filter.isActive)
        assertEquals(DayFilter.Range(d1, d3), pendientesView().days)
        assertArrayEquals(written, file.readBytes())
    }

    @Test
    fun aPanelTagReplacedBySheetFilterIsForgotten() {
        open(bytesOf(tagged))
        viewModel.navigate(Screen.Entries(ListScreen.TERMINADAS))
        viewModel.onTagTap("C")
        viewModel.applyView(TagFilter(included = setOf("C")), grouped = false)

        externalRewrite(bytesOf(withoutC))

        waitFor { !viewOf(terminadas()).filter.isActive }
        Thread.sleep(200)
        assertEquals("the filter is now the sheet's", Screen.Entries(ListScreen.TERMINADAS), viewModel.screen.value)
    }

    @Test
    fun panelTagsListsTheAvailableTagsAlphabeticallyAndFollowsAnExternalEdit() {
        open(bytesOf(tagged))

        waitFor { viewModel.panelTags.value.isNotEmpty() }
        assertEquals(listOf("A", "B", "C"), viewModel.panelTags.value)

        externalRewrite(bytesOf(withoutC))

        waitFor { viewModel.panelTags.value == listOf("A", "B") }
    }

    @Test
    fun panelTagsIsEmptyWhenTheFileBecomesReadOnly() {
        open(bytesOf(tagged))
        waitFor { viewModel.panelTags.value.isNotEmpty() }

        externalRewrite(byteArrayOf(0xC3.toByte(), 0x28, 0x0A))

        waitFor { viewModel.repositoryState.value is RepositoryState.ReadOnly }
        waitFor { viewModel.panelTags.value.isEmpty() }
    }

    // ---- Archivos recientes of the panel (D-16, Q7, ADR-196, ADR-207 a and d) ----------------------------------

    private fun loadedPath() = (repository.state.value as? RepositoryState.Loaded)?.path

    /** Completes the open task "dos" so the undo stack holds an entry of the active file. */
    private fun completeATask() {
        val index = model().document.lines.indexOfFirst { it.text == "- [ ] dos" }
        runBlocking { container.taskUseCases.toggleDone(model(), index) }
        assertEquals(1, container.undoStack.size)
    }

    private fun settingsViewModel() =
        SettingsViewModel(container.preferences, container.repository, container.entryUseCases, container.permission).also { settingsModel = it }

    @Test
    fun activePathOfIsThePathOfEveryStateThatHasOneAndNullForTheOthers() {
        assertEquals("/a.md", activePathOf(RepositoryState.NotFound("/a.md")))
        assertEquals("/a.md", activePathOf(RepositoryState.ReadOnly("/a.md")))
        assertEquals("/a.md", activePathOf(RepositoryState.ReadFailed("/a.md")))
        assertEquals(null, activePathOf(RepositoryState.Loading))
        assertEquals(null, activePathOf(RepositoryState.NoFile))
        assertEquals(null, activePathOf(RepositoryState.NoPermission))
    }

    @Test
    fun theActivePathOfTheAppAndTheSettingsViewModelsAgreeThroughLoadedReadOnlyAndNotFound() {
        open()
        val settingsModel = settingsViewModel()
        waitFor { viewModel.activePath.value == file.absolutePath }
        waitFor { settingsModel.activePath.value == file.absolutePath }

        externalRewrite(byteArrayOf(0xC3.toByte(), 0x28, 0x0A))
        waitFor { viewModel.repositoryState.value is RepositoryState.ReadOnly }
        assertEquals(file.absolutePath, viewModel.activePath.value)
        assertEquals(settingsModel.activePath.value, viewModel.activePath.value)

        assertTrue(file.delete())
        watcher.emit(null)
        waitFor { viewModel.repositoryState.value is RepositoryState.NotFound }
        assertEquals("the path of a missing file is kept", file.absolutePath, viewModel.activePath.value)
        assertEquals(settingsModel.activePath.value, viewModel.activePath.value)
    }

    @Test
    fun aPanelTapOnTheActiveFileChangesNothing() {
        open(withSecondFile = true)
        completeATask()
        val before = file.readBytes()

        viewModel.onPanelRecent(file.absolutePath)
        Thread.sleep(150)

        assertEquals(file.absolutePath, loadedPath())
        assertEquals("the undo stack stays", 1, container.undoStack.size)
        assertEquals(Screen.Home, viewModel.screen.value)
        assertArrayEquals(before, file.readBytes())
    }

    @Test
    fun aPanelTapOnAnotherFileSwitchesAtOnceAndClearsTheUndoStack() {
        open(withSecondFile = true)
        completeATask()

        viewModel.onPanelRecent(second.absolutePath)

        waitFor { loadedPath() == second.absolutePath }
        assertEquals("a file switch clears the undo stack (ADR-141)", 0, container.undoStack.size)
        waitFor { viewModel.activePath.value == second.absolutePath }
        assertEquals(Screen.Home, viewModel.screen.value)
    }

    @Test
    fun aPanelTapOnAnotherFilePrunesTheFiltersToTheTagsOfTheNewFile() {
        open(withSecondFile = true)
        filterPendientesByCasa()

        viewModel.onPanelRecent(second.absolutePath)

        waitFor { loadedPath() == second.absolutePath }
        waitFor { !pendientesView().filter.isActive }
    }

    /**
     * Taps the second file in the panel with its read held, and checks that the switch was accepted and is loading it: the
     * read of the second file started while the first one is still the loaded file (review IN-04). A switch that never
     * happens fails here, whatever the screen shows.
     */
    private fun tapTheSecondFileAndHoldItsRead() {
        ops.hold(Paths.get(second.absolutePath))
        viewModel.onPanelRecent(second.absolutePath)
        assertTrue("the switch reads the second file", ops.awaitHeld())
        assertEquals("the first file is still loaded", file.absolutePath, loadedPath())
    }

    @Test
    fun aPanelTapOnAnotherFileFromADayViewShowsPendientesOnceTheSwitchIsAccepted() {
        open(withSecondFile = true)
        viewModel.navigate(Screen.Day(d2))
        assertEquals(Screen.Day(d2), viewModel.screen.value)

        tapTheSecondFileAndHoldItsRead()

        // The day view was left once the switch was accepted and before the new file is read (ADR-207 a): a refused switch
        // keeps it (aPanelTapOnARecentThatNoLongerExistsLeavesTheDayViewShownAndMarksTheRecentUnavailable).
        assertEquals(Screen.Home, viewModel.screen.value)
        ops.release()
        waitFor { loadedPath() == second.absolutePath }
        assertEquals(Screen.Home, viewModel.screen.value)
    }

    @Test
    fun aPanelTapOnAnotherFileFromTheRitualLeavesItAndShowsPendientesOnceTheSwitchIsAccepted() {
        open(withSecondFile = true)
        val before = file.readBytes()
        viewModel.openRitual()
        assertEquals(Screen.Ritual, viewModel.screen.value)

        tapTheSecondFileAndHoldItsRead()

        // "Salir", then the switch (ADR-207 d): the ritual is left before the new file is read.
        assertEquals(Screen.Home, viewModel.screen.value)
        ops.release()
        waitFor { loadedPath() == second.absolutePath }
        assertEquals(Screen.Home, viewModel.screen.value)
        assertArrayEquals("leaving the ritual this way writes nothing", before, file.readBytes())
    }

    /** Deletes the second file behind the app's back: the recents still list it as available until they are read again. */
    private fun deleteTheSecondFile() {
        assertTrue(second.delete())
        assertTrue(
            "the recent still shows as available",
            viewModel.recentFiles.value.single { it.path == second.absolutePath }.available,
        )
    }

    private fun secondIsListedUnavailable() =
        viewModel.recentFiles.value.any { it.path == second.absolutePath && !it.available }

    @Test
    fun aPanelTapOnARecentThatNoLongerExistsLeavesTheDayViewShownAndMarksTheRecentUnavailable() {
        open(withSecondFile = true)
        viewModel.navigate(Screen.Day(d2))
        deleteTheSecondFile()
        val before = file.readBytes()

        viewModel.onPanelRecent(second.absolutePath)

        // Review WR-05: the tap is answered as spec 04 section 3.2 and spec 15 section 6 say, the recent is marked unavailable
        // (dimmed with "Quitar", no message text, ADR-196), and the app does not leave the day view for a switch that did not
        // happen.
        waitFor { secondIsListedUnavailable() }
        assertEquals("the day view stays", Screen.Day(d2), viewModel.screen.value)
        assertEquals(file.absolutePath, loadedPath())
        assertNull("no message text", viewModel.notice.value)
        assertArrayEquals(before, file.readBytes())
    }

    @Test
    fun aPanelTapOnARecentThatNoLongerExistsDuringTheRitualKeepsTheRitualShown() {
        open(withSecondFile = true)
        viewModel.openRitual()
        deleteTheSecondFile()

        viewModel.onPanelRecent(second.absolutePath)

        waitFor { secondIsListedUnavailable() }
        assertEquals("the ritual stays", Screen.Ritual, viewModel.screen.value)
        assertEquals(file.absolutePath, loadedPath())
    }

    @Test
    fun tappingTheFileThatIsLoadingAgainDoesNotLoadItTwice() {
        open(withSecondFile = true)
        val secondPath = Paths.get(second.absolutePath)
        val readsBefore = ops.reads(secondPath)
        tapTheSecondFileAndHoldItsRead()

        // Review IN-02: the second tap comes while the first one is still loading the file, so the active path is still the
        // old one; it must not start a second switch (another undo clear and another read of the same file).
        viewModel.onPanelRecent(second.absolutePath)
        Thread.sleep(100)
        ops.release()

        waitFor { loadedPath() == second.absolutePath }
        Thread.sleep(300)
        assertEquals("the file is read once", 1, ops.reads(secondPath) - readsBefore)
        assertEquals(second.absolutePath, loadedPath())
    }

    @Test
    fun twoQuickPanelTapsOnDifferentFilesEndOnTheFileTappedLast() {
        open(withSecondFile = true)
        val third = folder.newFile("tercero.md").apply { writeBytes(bytesOf(listOf("# 2026", "", dayHeading(d3), "- [ ] tercero"))) }
        tapTheSecondFileAndHoldItsRead()

        viewModel.onPanelRecent(third.absolutePath)
        Thread.sleep(100)
        ops.release()

        waitFor { loadedPath() == third.absolutePath }
        Thread.sleep(300)
        assertEquals("the last tap wins", third.absolutePath, loadedPath())
    }

    @Test
    fun aPanelTapOnAnotherFileFromTheSettingsKeepsTheSettingsShown() {
        open(withSecondFile = true)
        viewModel.navigate(Screen.Settings)

        viewModel.onPanelRecent(second.absolutePath)

        waitFor { loadedPath() == second.absolutePath }
        assertEquals(Screen.Settings, viewModel.screen.value)
    }

    @Test
    fun removingARecentForgetsItAndLeavesEveryFileOnDiskUntouched() {
        open(withSecondFile = true)
        val activeBytes = file.readBytes()
        val secondPath = second.absolutePath
        assertTrue(second.delete())
        runBlocking { repository.refresh() }
        assertTrue(viewModel.recentFiles.value.any { it.path == secondPath && !it.available })

        viewModel.removeRecent(secondPath)

        waitFor { viewModel.recentFiles.value.none { it.path == secondPath } }
        assertEquals(listOf(file.absolutePath), viewModel.recentFiles.value.map { it.path })
        assertArrayEquals("the active file is byte-identical", activeBytes, file.readBytes())
        assertFalse("the removed file is not created again", File(secondPath).exists())
        assertEquals(file.absolutePath, loadedPath())
    }
}
