package dev.tonatiuham.dotmark.widget

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.FileRepository
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.data.hasStarted
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.EntryUseCases
import dev.tonatiuham.dotmark.domain.TaskUseCases
import dev.tonatiuham.dotmark.domain.UndoStack
import dev.tonatiuham.dotmark.domain.UseCaseResult
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.settings.Accent
import dev.tonatiuham.dotmark.domain.settings.ThemeMode
import dev.tonatiuham.dotmark.ui.AllFilesAccessEnvironment
import dev.tonatiuham.dotmark.ui.AppRoot
import dev.tonatiuham.dotmark.ui.AppViewModel
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import org.junit.After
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
import java.util.concurrent.atomic.AtomicInteger

/**
 * WID-03 (spec 12 §3 "Actualización", spec 04 §3.7, ADR-062): one collector on the repository's state and the settings
 * pushes one widget update for each change of what the widget shows (its content, theme, accent and "mostrar notas"), and
 * none for a change it does not show (research Pattern 4, Pitfall 8). A real [FileRepository] over a synthetic journal in a
 * temp folder; the refresher runs on a test dispatcher the test drives, so "no update" is checked after the collector has
 * seen the change, never by waiting. Opening or returning to the app pushes one more update even when nothing changed
 * (spec 04 §3.7 and §7), through [AppViewModel.refreshWidget], which the root calls on every resume.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp", shadows = [AllFilesAccessEnvironment::class])
class WidgetRefresherTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private val yesterday = LocalDate.of(2026, 12, 1)
    private val today = LocalDate.of(2026, 12, 2)

    private val scheduler = TestCoroutineScheduler()
    private val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(scheduler))

    private val preferences = InMemoryPreferencesStore()
    private val watcher = FakeFileWatcher()

    @Volatile private var granted = true
    private lateinit var repository: FileRepository
    private lateinit var tasks: TaskUseCases
    private lateinit var entries: EntryUseCases
    private lateinit var journal: File

    /** Counts the updates; [failNext] makes the next one throw, as a launcher that is not there yet would. */
    private inner class CountingUpdater : WidgetUpdater {
        val count = AtomicInteger()

        @Volatile var failNext = false

        override suspend fun refresh() {
            count.incrementAndGet()
            if (failNext) {
                failNext = false
                throw IllegalStateException("no widget host")
            }
        }
    }

    private val updater = CountingUpdater()

    @After
    fun stop() {
        scope.cancel()
    }

    private fun write(file: File, vararg lines: String) {
        file.writeBytes((listOf("# 2026", "") + lines).joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8))
    }

    /** A note yesterday, two open tasks today: the widget shows "uno" and "dos". */
    private val firstJournal = arrayOf(dayHeading(yesterday), "- una nota de ayer", dayHeading(today), "- [ ] uno", "- [ ] dos")

    /** The repository loaded on the first journal and the refresher started on it, settled: one update so far. */
    private fun started(ticking: StateFlow<Set<String>> = MutableStateFlow(emptySet())): Job {
        journal = File(folder.newFolder(), "bujo.md")
        write(journal, *firstJournal)
        repository = testRepository(prefs = preferences, permission = PermissionChecker { granted }, watcher = watcher, debounceMillis = 10)
        val undo = UndoStack()
        tasks = TaskUseCases(repository, undo, Clock { today })
        entries = EntryUseCases(repository, undo, Clock { today })
        runBlocking { repository.setActiveFile(journal.absolutePath) }
        val job = WidgetRefresher(repository.state, preferences.settings(), updater, { today }, ticking).start(scope)
        settle()
        return job
    }

    /** Lets the refresher handle everything published so far. */
    private fun settle() = scheduler.advanceUntilIdle()

    private fun model() = (repository.state.value as RepositoryState.Loaded).model

    private fun index(text: String) = model().document.lines.indexOfFirst { it.text == text }.also { check(it >= 0) { "no line $text" } }

    /** How many updates [change] pushed, once the refresher has seen it. */
    private fun updatesBy(change: () -> Unit): Int {
        val before = updater.count.get()
        change()
        settle()
        return updater.count.get() - before
    }

    @Test
    fun onceStartedItPushesOneUpdate() {
        started()

        assertEquals(1, updater.count.get())
    }

    @Test
    fun tickingAFirstLevelTaskPushesOneUpdate() {
        started()

        val pushed = updatesBy {
            val result = runBlocking { tasks.toggleDone(model(), index("- [ ] uno")) }
            assertTrue("the tick was written: $result", result is UseCaseResult.Done)
        }

        assertEquals(1, pushed)
    }

    /**
     * While a widget row is being ticked, its own write must not take the done glyph off the screen before the tick's final
     * render (UI-SPEC P-7): the change is left to that render, which always runs and draws the file as it is then. Once no
     * row is ticking, a write pushes again.
     */
    @Test
    fun aWriteWhileAWidgetRowIsTickingIsLeftToTheTicksFinalRender() {
        val ticks = WidgetTicks()
        started(ticks.keys)

        ticks.add("uno")
        val whileTicking = updatesBy {
            val result = runBlocking { tasks.toggleDone(model(), index("- [ ] uno")) }
            assertTrue("the tick was written: $result", result is UseCaseResult.Done)
        }
        ticks.remove("uno")

        assertEquals(0, whileTicking)
        assertEquals(1, updatesBy { runBlocking { tasks.toggleDone(model(), index("- [ ] dos")) } })
    }

    @Test
    fun editingANoteOfAPastDayPushesNothing() {
        started()
        val before = model()

        val pushed = updatesBy {
            val result = runBlocking { entries.editEntry(model(), index("- una nota de ayer"), "otra nota de ayer", emptyList()) }
            assertTrue("the edit was written: $result", result is UseCaseResult.Done)
        }

        assertTrue("the file was written", model() !== before && journal.readText().contains("- otra nota de ayer"))
        assertEquals(0, pushed)
    }

    @Test
    fun anExternalChangeTheOpenAppPicksUpPushesOneUpdate() {
        started()
        runBlocking { repository.startObserving() }
        check(repository.hasStarted(watcher))
        settle()
        val before = model()

        val pushed = updatesBy {
            write(journal, *firstJournal, "- [ ] de syncthing")
            watcher.emit(null)
            val end = System.currentTimeMillis() + 10_000
            while (model() === before) {
                check(System.currentTimeMillis() < end) { "the repository did not reload" }
                Thread.sleep(5)
            }
        }

        assertEquals(1, pushed)
    }

    @Test
    fun switchingTheActiveFilePushesOneUpdate() {
        started()
        val second = File(folder.newFolder(), "otro.md")
        write(second, dayHeading(today), "- [ ] del otro archivo")

        val pushed = updatesBy { runBlocking { repository.setActiveFile(second.absolutePath) } }

        assertEquals(1, pushed)
    }

    @Test
    fun losingTheAccessPushesOneUpdate() {
        started()
        granted = false

        val pushed = updatesBy { runBlocking { repository.refresh() } }

        assertEquals(RepositoryState.NoPermission, repository.state.value)
        assertEquals(1, pushed)
    }

    @Test
    fun theThemeTheAccentAndShowNotesPushOneUpdateEach() {
        started()

        assertEquals("theme", 1, updatesBy { runBlocking { preferences.setThemeMode(ThemeMode.DARK) } })
        assertEquals("accent", 1, updatesBy { runBlocking { preferences.setAccent(Accent.PINK) } })
        assertEquals("show notes", 1, updatesBy { runBlocking { preferences.setShowNotes(false) } })
    }

    @Test
    fun leftHandedAndTheRecentDoneCountPushNothing() {
        started()

        assertEquals("left-handed", 0, updatesBy { runBlocking { preferences.setLeftHanded(true) } })
        assertEquals("recent done", 0, updatesBy { runBlocking { preferences.setRecentDoneCount(12) } })
    }

    @Test
    fun anUpdateThatFailsDoesNotStopTheNextOnes() {
        started()
        updater.failNext = true

        assertEquals("the failing update was tried", 1, updatesBy { runBlocking { preferences.setThemeMode(ThemeMode.DARK) } })
        assertEquals("the next change still pushes", 1, updatesBy { runBlocking { preferences.setThemeMode(ThemeMode.LIGHT) } })
    }

    @Test
    fun cancellingTheScopeStopsTheCollector() {
        val job = started()
        val bytes = journal.readBytes()

        scope.cancel()
        settle()

        assertTrue("the collector ended", job.isCancelled)
        assertEquals(0, updatesBy { runBlocking { preferences.setThemeMode(ThemeMode.DARK) } })
        assertArrayEquals("the refresher never writes", bytes, journal.readBytes())
    }

    @Test
    fun theAppOpenedRefreshesTheWidgetAndEachRefreshWidgetRefreshesItAgain() {
        val repository = testRepository(prefs = preferences, watcher = watcher)
        val viewModel = AppViewModel(AppContainer(repository, preferences, PermissionChecker { true }, Clock { today }, updater))

        rule.setContent { AppRoot(viewModel, paneLayout = PaneLayout.ONE) }
        rule.waitForIdle()

        assertEquals("the activity resumed", 1, updater.count.get())

        rule.runOnUiThread { viewModel.refreshWidget() }
        rule.waitForIdle()

        assertEquals("nothing changed, and it still refreshes", 2, updater.count.get())
    }
}
