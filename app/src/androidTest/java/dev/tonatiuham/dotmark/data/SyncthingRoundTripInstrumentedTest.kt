package dev.tonatiuham.dotmark.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.tonatiuham.dotmark.core.action.Actions
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.nio.file.Paths
import java.time.LocalDate
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Opt-in Syncthing round trip (SYNC-03, SYNC-05, ADR-071), only on the probe file `dotmark-sync-probe.md` the user
 * created for plan 03-09 Task 3 (testing section 6). It is skipped unless `-e syncProbe <absolute path>` is given and
 * it refuses any other file name before any I/O (T-03-26). Nothing is logged.
 */
@RunWith(AndroidJUnit4::class)
class SyncthingRoundTripInstrumentedTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun phoneWriteReachesPcAndPcEditIsObserved() = runBlocking {
        val probe = InstrumentationRegistry.getArguments().getString("syncProbe")
        assumeTrue(probe != null)
        val path = Paths.get(probe!!)
        assertEquals("dotmark-sync-probe.md", path.fileName?.toString())

        val repo = InstrumentedFiles.repository(scope)
        val events = CopyOnWriteArrayList<RepositoryEvent>()
        scope.launch(start = CoroutineStart.UNDISPATCHED) { repo.events.collect { events.add(it) } }

        repo.setActiveFile(path.toString())
        assertTrue("state was ${repo.state.value}", repo.state.value is RepositoryState.Loaded)

        val line = "sonda dotmark " + System.currentTimeMillis() / 1_000
        val outcome = repo.write(Actions.createEntry(LocalDate.now(), NewEntryKind.TASK, line, emptyList()), path.toString())
        assertTrue("outcome was $outcome", outcome is WriteOutcome.Written)
        val linesAfterWrite = (repo.state.value as RepositoryState.Loaded).model.size

        repo.startObserving()
        try {
            // The user edits the probe on the PC; Syncthing brings the change back to the phone.
            withTimeout(180_000) { while (events.none { it is RepositoryEvent.ExternalChange }) delay(100) }
            val state = repo.state.value
            assertTrue("state was $state", state is RepositoryState.Loaded)
            assertTrue((state as RepositoryState.Loaded).model.size > linesAfterWrite)
            assertTrue(repo.conflictFiles.value.isEmpty())
        } finally {
            repo.stopObserving()
        }
    }
}
