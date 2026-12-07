package dev.tonatiuham.dotmark.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.FileRepository
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.projection.Projections
import dev.tonatiuham.dotmark.domain.projection.daysWithEntries
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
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

    /** Holds the ViewModel so the test can clear it: its scope must not outlive the Main dispatcher set for the test. */
    private val store = ViewModelStore()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        store.clear()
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

    private fun open(bytes: ByteArray = bytesOf(journal)) {
        file = folder.newFile("bujo.md")
        file.writeBytes(bytes)
        val preferences = InMemoryPreferencesStore()
        watcher = FakeFileWatcher()
        repository = testRepository(prefs = preferences, watcher = watcher, debounceMillis = 50)
        runBlocking {
            repository.setActiveFile(file.absolutePath)
            repository.startObserving()
        }
        val container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { today })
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

    private fun listedDays() = viewModel.daysIndex.value.flatMap { it.days }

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

        waitFor { viewModel.daysIndex.value.isNotEmpty() }
        assertEquals(daysWithEntries(model()), viewModel.daysIndex.value)
        assertEquals(listOf(d3, d2, d1), listedDays())

        externalRewrite(bytesOf(withoutD2))

        waitFor { listedDays() == listOf(d3, d1) }
        assertEquals(daysWithEntries(model()), viewModel.daysIndex.value)
    }

    @Test
    fun theDaysIndexIsEmptyWhenTheFileBecomesReadOnly() {
        open()
        waitFor { viewModel.daysIndex.value.isNotEmpty() }

        externalRewrite(byteArrayOf(0xC3.toByte(), 0x28, 0x0A))

        waitFor { viewModel.repositoryState.value is RepositoryState.ReadOnly }
        waitFor { viewModel.daysIndex.value.isEmpty() }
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
}
