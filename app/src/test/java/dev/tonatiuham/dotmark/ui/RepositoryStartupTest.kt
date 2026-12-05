package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.FaultyFileOps
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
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
 * Startup ordering (review WR-03): the observer's first refresh never runs before the stored active file is loaded,
 * and the repository is started once per ViewModel, not once per composition. The main looper is never blocked here:
 * the ViewModel's scope runs on it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RepositoryStartupTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 2)
    private val preferences = InMemoryPreferencesStore()
    private val ops = FaultyFileOps()

    private fun journal() = folder.newFile("bujo.md").also {
        it.writeText("# 2026\n\n${dayHeading(LocalDate.of(2026, 12, 1))}\n- [ ] a\n")
        runBlocking { preferences.useFile(it.absolutePath) }
    }

    private fun container() = AppContainer(
        testRepository(ops = ops, prefs = preferences, watcher = FakeFileWatcher(), debounceMillis = 50),
        preferences,
        PermissionChecker { true },
        Clock { today },
    )

    @Test
    fun theObserverDoesNotRefreshBeforeStartHasLoadedTheStoredFile() {
        journal()
        val c = container()
        val gate = CompletableDeferred<Unit>()

        rule.setContent {
            RepositoryLifecycleEffect(c.repository) {
                gate.await()
                c.repository.start()
            }
        }
        rule.waitForIdle()
        Thread.sleep(300)
        rule.waitForIdle()

        // start() has not run; a refresh that raced ahead of it would have published NoFile for a user with a file.
        assertEquals(RepositoryState.Loading, c.repository.state.value)

        gate.complete(Unit)
        rule.waitUntil(5_000) { c.repository.state.value is RepositoryState.Loaded }
        assertTrue(c.repository.state.value is RepositoryState.Loaded)
    }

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
    fun ensureRepositoryStartedStartsTheRepositoryOnlyOnce() {
        journal()
        val viewModel = AppViewModel(container())
        val scope = CoroutineScope(Dispatchers.Default)

        val first = scope.launch { viewModel.ensureRepositoryStarted() }
        waitFor { first.isCompleted }
        val readsAfterFirst = ops.reads
        assertTrue(viewModel.repositoryState.value is RepositoryState.Loaded)

        val again = scope.launch {
            viewModel.ensureRepositoryStarted()
            viewModel.ensureRepositoryStarted()
        }
        waitFor { again.isCompleted }

        assertTrue("start() read the file once", readsAfterFirst > 0)
        assertEquals("a second call must not re-run start()", readsAfterFirst, ops.reads)
    }
}
