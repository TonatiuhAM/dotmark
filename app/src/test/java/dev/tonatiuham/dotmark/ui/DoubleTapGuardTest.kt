package dev.tonatiuham.dotmark.ui

import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.time.LocalDate

/**
 * Review WR-04: a second gesture on a row that already shows the outcome of the first is ignored. It would be built from
 * the model the screen still holds, find the line already changed and report a discard that never happened. Driven on the
 * ViewModel with both gestures arriving before the first write finishes.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DoubleTapGuardTest {
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 2)
    private val preferences = InMemoryPreferencesStore()

    /** The ViewModel's scope runs on the main looper, which Robolectric only runs when told to. */
    private fun waitFor(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 5_000
        while (!condition()) {
            check(System.currentTimeMillis() < deadline) { "timed out" }
            ShadowLooper.idleMainLooper()
            Thread.sleep(10)
        }
    }

    @Test
    fun aSecondTapOnTheSameCircleBeforeTheNewModelArrivesDoesNotReportADiscard() {
        val file = folder.newFile("bujo.md")
        file.writeText("# 2026\n\n${dayHeading(LocalDate.of(2026, 12, 1))}\n- [ ] a\n- [ ] b\n")
        runBlocking { preferences.useFile(file.absolutePath) }
        val container = AppContainer(
            testRepository(prefs = preferences, watcher = FakeFileWatcher(), debounceMillis = 50),
            preferences,
            PermissionChecker { true },
            Clock { today },
        )
        val viewModel = AppViewModel(container)
        val started = CoroutineScope(Dispatchers.Default).launch { viewModel.ensureRepositoryStarted() }
        waitFor { started.isCompleted }
        viewModel.navigate(Screen.Entries(ListScreen.PENDIENTES))
        waitFor { viewModel.current.value != null }
        val list = viewModel.current.value!!
        val row = list.rows.first { it.text == "a" }

        viewModel.onCircleTap(list, row)
        viewModel.onCircleTap(list, row)
        waitFor { viewModel.notice.value != null }
        // Let anything the second tap would have started finish before looking.
        repeat(20) {
            ShadowLooper.idleMainLooper()
            Thread.sleep(10)
        }

        assertNull("no false discard banner", viewModel.discard.value)
        assertTrue(viewModel.notice.value is Notice.Undo)
        assertEquals(listOf("- [x] a", "- [ ] b"), file.readLines().drop(3))
    }
}
