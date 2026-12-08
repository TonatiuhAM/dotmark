package dev.tonatiuham.dotmark.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tonatiuham.dotmark.core.action.Actions
import dev.tonatiuham.dotmark.core.dates.SpanishDates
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
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.LocalDate
import java.util.concurrent.CopyOnWriteArrayList

/**
 * SYNC-05 on the Z Fold with the real [AndroidFileWatcher] (RESEARCH A1, Pitfall 3): replacement by rename made
 * outside the repository (as Syncthing does), a second replacement (re-arm), an in-place rewrite, the repository's
 * own write, the conflict list and stopping.
 */
@RunWith(AndroidJUnit4::class)
class FileObserverInstrumentedTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var dir: Path
    private lateinit var file: Path
    private val day = LocalDate.of(2026, 12, 1)
    private val base = "# 2026\n\n${SpanishDates.formatDayHeading(day)}\n- [ ] a\n"

    @Before
    fun setUp() {
        dir = InstrumentedFiles.newDir()
        file = dir.resolve("bujo.md")
        Files.write(file, base.toByteArray(Charsets.UTF_8))
    }

    @After
    fun tearDown() {
        scope.cancel()
        InstrumentedFiles.deleteDir(dir)
    }

    private val events = CopyOnWriteArrayList<RepositoryEvent>()

    private fun externalChanges(): Int = events.count { it is RepositoryEvent.ExternalChange }

    /** Loads [file], subscribes to the events (before anything changes the file) and starts observing. */
    private suspend fun observed(): FileRepository {
        val repo = InstrumentedFiles.repository(scope)
        scope.launch(start = CoroutineStart.UNDISPATCHED) { repo.events.collect { events.add(it) } }
        repo.setActiveFile(file.toString())
        assertTrue("state was ${repo.state.value}", repo.state.value is RepositoryState.Loaded)
        repo.startObserving()
        return repo
    }

    private suspend fun awaitExternalChanges(count: Int) {
        withTimeout(5_000) { while (externalChanges() < count) delay(50) }
    }

    /** What Syncthing does: write a hidden temp next to the file, then replace the file with one atomic move. */
    private fun replaceByRename(text: String) {
        val temp = dir.resolve(".syncthing.bujo.md.tmp")
        Files.write(temp, text.toByteArray(Charsets.UTF_8))
        Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE)
    }

    @Test
    fun renameReplacementObserved() = runBlocking {
        val repo = observed()
        val before = (repo.state.value as RepositoryState.Loaded).fingerprint

        replaceByRename(base + "- [ ] desde el PC\n")

        awaitExternalChanges(1)
        delay(1_000)
        assertEquals(1, externalChanges())
        val state = repo.state.value
        assertTrue("state was $state", state is RepositoryState.Loaded)
        state as RepositoryState.Loaded
        assertEquals(Fingerprint.of(Files.readAllBytes(file)), state.fingerprint)
        assertTrue(state.fingerprint != before)
    }

    @Test
    fun secondReplacementObserved() = runBlocking {
        observed()

        replaceByRename(base + "- [ ] primera\n")
        awaitExternalChanges(1)
        delay(1_000)
        replaceByRename(base + "- [ ] primera\n- [ ] segunda\n")

        awaitExternalChanges(2)
        assertEquals(2, externalChanges())
    }

    @Test
    fun inPlaceRewriteObserved() = runBlocking {
        observed()

        Files.write(file, (base + "- [ ] reescrito\n").toByteArray(Charsets.UTF_8))

        awaitExternalChanges(1)
        assertTrue(externalChanges() >= 1)
    }

    @Test
    fun ownWriteNotReloaded() = runBlocking {
        val repo = observed()

        val outcome = repo.write(Actions.createEntry(day, NewEntryKind.TASK, "propia", emptyList()), file.toString())

        assertTrue("outcome was $outcome", outcome is WriteOutcome.Written)
        delay(2_000)
        assertEquals(0, externalChanges())
        assertEquals(1, events.count { it is RepositoryEvent.Written })
    }

    @Test
    fun conflictFileReported() = runBlocking {
        val repo = observed()
        val conflict = "bujo.sync-conflict-20261204-101530-ABCDEFG.md"
        val conflictBytes = "# 2026\n\nconflicto\n".toByteArray(Charsets.UTF_8)

        Files.write(dir.resolve(conflict), conflictBytes)

        withTimeout(5_000) { while (conflict !in repo.conflictFiles.value) delay(50) }
        assertTrue(conflict in repo.conflictFiles.value)
        assertArrayEquals(conflictBytes, Files.readAllBytes(dir.resolve(conflict)))
    }

    @Test
    fun stopObservingStops() = runBlocking {
        val repo = observed()
        repo.stopObserving()

        replaceByRename(base + "- [ ] tras parar\n")

        delay(2_000)
        assertEquals(0, externalChanges())
    }
}
