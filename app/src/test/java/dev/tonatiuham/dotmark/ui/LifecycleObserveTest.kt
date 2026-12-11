package dev.tonatiuham.dotmark.ui

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import dev.tonatiuham.dotmark.core.dates.SpanishDates
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.Fingerprint
import dev.tonatiuham.dotmark.data.FileRepository
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.data.testRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDate

/**
 * SC-03 in virtual time: the active file is observed only while the lifecycle is STARTED, an external change reloads
 * the list after the debounce, STOP (or cancellation) stops the watcher, and the next START re-reads the file. The
 * files are synthetic text in a TemporaryFolder; no real journal is touched.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LifecycleObserveTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val day = LocalDate.of(2026, 12, 1)
    private val heading = SpanishDates.formatDayHeading(day)
    private val original = "# 2026\n\n$heading\n- [ ] a\n"
    private val replaced = "# 2026\n\n$heading\n- [ ] a\n- [ ] de syncthing\n"
    private val rewrittenWhileStopped = "# 2026\n\n$heading\n- [ ] a\n- [ ] mientras estaba detenida\n"

    // `runTest` picks up the scheduler of the Main dispatcher set here, so Main and the repository share virtual time.
    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun utf8(text: String) = text.toByteArray(Charsets.UTF_8)

    private class Owner : LifecycleOwner {
        val registry = LifecycleRegistry.createUnsafe(this)
        override val lifecycle: Lifecycle get() = registry
    }

    private class Fixture(
        val repo: FileRepository,
        val fake: FakeFileWatcher,
        val file: Path,
        val owner: Owner,
        val job: Job,
        private val scope: CoroutineScope,
    ) {
        fun loaded() = repo.state.value as RepositoryState.Loaded

        fun close() {
            job.cancel()
            scope.cancel()
        }
    }

    /** A repository loaded from `bujo.md`, with [observeWhileStarted] launched against a lifecycle at INITIALIZED. */
    private suspend fun TestScope.fixture(): Fixture {
        val file = folder.root.toPath().resolve("bujo.md")
        Files.write(file, utf8(original))
        val dispatcher = StandardTestDispatcher(testScheduler)
        val scope = CoroutineScope(SupervisorJob() + dispatcher)
        val fake = FakeFileWatcher()
        val repo = testRepository(watcher = fake, dispatcher = dispatcher, scope = scope)
        repo.setActiveFile(file.toString())
        val owner = Owner()
        val job = backgroundScope.launch { observeWhileStarted(owner.lifecycle, repo) }
        runCurrent()
        return Fixture(repo, fake, file, owner, job, scope)
    }

    private fun TestScope.moveTo(f: Fixture, state: Lifecycle.State) {
        f.owner.registry.currentState = state
        runCurrent()
    }

    @Test
    fun startedRefreshesAndStartsObserving() = runTest {
        val f = fixture()
        moveTo(f, Lifecycle.State.CREATED)
        assertTrue("nothing is observed before STARTED", f.fake.starts.isEmpty())
        assertFalse(f.fake.isStarted)

        moveTo(f, Lifecycle.State.STARTED)

        assertTrue(f.fake.isStarted)
        assertEquals(1, f.fake.starts.size)
        assertEquals(0, f.fake.stops)
        f.close()
    }

    /** Nothing tells of a change that comes before the file is watched, so what START reads must have it. */
    @Test
    fun aChangeWhileTheObservationStartsIsNotLost() = runTest {
        val f = fixture()
        f.fake.whileBeingSet = {
            Files.write(f.file, utf8(replaced))
            f.fake.emit(null)
        }

        moveTo(f, Lifecycle.State.STARTED)
        advanceTimeBy(1_000)
        runCurrent()

        assertEquals(Fingerprint.of(utf8(replaced)), f.loaded().fingerprint)
        f.close()
    }

    @Test
    fun externalChangeWhileStartedReloadsAfterDebounce() = runTest {
        val f = fixture()
        moveTo(f, Lifecycle.State.STARTED)
        val before = f.loaded().fingerprint

        Files.write(f.file, utf8(replaced))
        f.fake.emit(null)
        advanceTimeBy(249)
        runCurrent()
        assertEquals("nothing is re-read before the debounce ends", before, f.loaded().fingerprint)

        advanceTimeBy(1)
        runCurrent()
        assertEquals(Fingerprint.of(utf8(replaced)), f.loaded().fingerprint)
        f.close()
    }

    @Test
    fun stopStopsObserving() = runTest {
        val f = fixture()
        moveTo(f, Lifecycle.State.STARTED)

        moveTo(f, Lifecycle.State.CREATED)

        assertEquals(1, f.fake.stops)
        assertFalse(f.fake.isStarted)
        val before = f.loaded().fingerprint
        Files.write(f.file, utf8(replaced))
        f.fake.emit(null)
        advanceTimeBy(1_000)
        runCurrent()
        assertEquals("a change while stopped is not observed", before, f.loaded().fingerprint)
        f.close()
    }

    @Test
    fun cancellationStillStopsObserving() = runTest {
        val f = fixture()
        moveTo(f, Lifecycle.State.STARTED)
        assertTrue(f.fake.isStarted)

        f.job.cancel()
        runCurrent()

        assertEquals(1, f.fake.stops)
        assertFalse("a cancelled collector must not leave the watcher running", f.fake.isStarted)
        f.close()
    }

    @Test
    fun startingAgainRereadsTheFile() = runTest {
        val f = fixture()
        moveTo(f, Lifecycle.State.STARTED)
        moveTo(f, Lifecycle.State.CREATED)
        val before = f.loaded().fingerprint

        Files.write(f.file, utf8(rewrittenWhileStopped))
        moveTo(f, Lifecycle.State.STARTED)

        assertEquals(Fingerprint.of(utf8(rewrittenWhileStopped)), f.loaded().fingerprint)
        assertTrue(before != f.loaded().fingerprint)
        assertEquals(2, f.fake.starts.size)
        assertTrue(f.fake.isStarted)
        f.close()
    }
}
