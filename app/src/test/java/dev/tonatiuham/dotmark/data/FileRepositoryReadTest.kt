package dev.tonatiuham.dotmark.data

import dev.tonatiuham.dotmark.core.action.Actions
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.FileTime
import java.time.LocalDate
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors

/** Spy over a real [FileOps]: counts reads, records the thread of each read and can make reads fail. */
internal class SpyFileOps(private val real: FileOps = NioFileOps()) : FileOps by real {
    @Volatile
    var reads = 0

    val readThreads = CopyOnWriteArrayList<String>()

    @Volatile
    var readFailure: IOException? = null

    override fun read(path: Path): ByteArray {
        reads++
        // The coroutine debug agent appends " @coroutine#N" to the thread name while a coroutine runs.
        readThreads += Thread.currentThread().name.substringBefore(" @coroutine")
        readFailure?.let { throw it }
        return real.read(path)
    }
}

/** Events collected so far; the collector is unconfined so an event is recorded before the emitter returns. */
internal class EventLog(val events: CopyOnWriteArrayList<RepositoryEvent>, private val job: Job) {
    fun stop() = job.cancel()
}

internal fun CoroutineScope.collectEvents(repo: FileRepository): EventLog {
    val events = CopyOnWriteArrayList<RepositoryEvent>()
    val job = launch(Dispatchers.Unconfined, start = CoroutineStart.UNDISPATCHED) {
        repo.events.collect { events += it }
    }
    return EventLog(events, job)
}

class FileRepositoryReadTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val text = "# 2026\n\n- [ ] a\n- b\n"

    private fun journal(name: String = "bujo.md", content: ByteArray = text.toByteArray(Charsets.UTF_8)): Path =
        folder.root.toPath().resolve(name).also { Files.write(it, content) }

    @Test
    fun noActiveFileIsNoFile() = runBlocking {
        val repo = testRepository()

        repo.start()

        assertEquals(RepositoryState.NoFile, repo.state.value)
        assertEquals(emptyList<RecentFile>(), repo.recentFiles.value)
    }

    @Test
    fun loadPublishesFingerprintAndModel() = runBlocking {
        val file = journal()
        val repo = testRepository()

        repo.setActiveFile(file.toString())

        val state = repo.state.value as RepositoryState.Loaded
        assertEquals(file.toString(), state.path)
        assertEquals(Fingerprint.of(Files.readAllBytes(file)), state.fingerprint)
        assertEquals(4, state.model.size)
    }

    @Test
    fun readRunsOffCallerThread() {
        val executor = Executors.newSingleThreadExecutor { Thread(it, "dotmark-io-test") }
        try {
            val file = journal()
            val spy = SpyFileOps()
            val repo = testRepository(ops = spy, dispatcher = executor.asCoroutineDispatcher())
            val callerThread = Thread.currentThread().name

            runBlocking { repo.setActiveFile(file.toString()) }

            assertTrue(repo.state.value is RepositoryState.Loaded)
            assertEquals(listOf("dotmark-io-test"), spy.readThreads.toList())
            assertNotEquals(callerThread, spy.readThreads.first())
        } finally {
            executor.shutdownNow()
        }
    }

    @Test
    fun nonUtf8IsReadOnly() = runBlocking {
        val invalid = byteArrayOf(0xC3.toByte(), 0x28)
        val file = journal(content = invalid)
        val faulty = FaultyFileOps()
        var writeAttempted = false
        faulty.beforeWriteNew = { writeAttempted = true }
        val repo = testRepository(ops = faulty)

        repo.setActiveFile(file.toString())
        val outcome = repo.write(
            Actions.createEntry(LocalDate.of(2026, 12, 1), NewEntryKind.TASK, "b", emptyList()),
            file.toString(),
        )

        assertEquals(RepositoryState.ReadOnly(file.toString()), repo.state.value)
        assertEquals(WriteOutcome.NotWritable(NotWritableReason.READ_ONLY), outcome)
        assertArrayEquals(invalid, Files.readAllBytes(file))
        assertEquals(false, writeAttempted)
    }

    @Test
    fun missingFileIsNotFound() = runBlocking {
        val missing = folder.root.toPath().resolve("gone.md")
        val repo = testRepository()

        repo.setActiveFile(missing.toString())
        val outcome = repo.write(
            Actions.createEntry(LocalDate.of(2026, 12, 1), NewEntryKind.TASK, "b", emptyList()),
            missing.toString(),
        )

        assertEquals(RepositoryState.NotFound(missing.toString()), repo.state.value)
        assertEquals(WriteOutcome.NotWritable(NotWritableReason.NOT_FOUND), outcome)
        assertTrue(!Files.exists(missing))
    }

    @Test
    fun readErrorIsReadFailed() = runBlocking {
        val file = journal()
        val spy = SpyFileOps()
        spy.readFailure = IOException("injected: read")
        val repo = testRepository(ops = spy)

        repo.setActiveFile(file.toString())

        assertEquals(RepositoryState.ReadFailed(file.toString()), repo.state.value)
    }

    @Test
    fun refreshUnchangedPublishesNothing() = runBlocking {
        val file = journal()
        val repo = testRepository()
        repo.setActiveFile(file.toString())
        val before = repo.state.value
        val log = collectEvents(repo)

        repo.refresh()
        log.stop()

        assertSame(before, repo.state.value)
        assertEquals(emptyList<RepositoryEvent>(), log.events.toList())
    }

    @Test
    fun refreshAfterExternalChangePublishes() = runBlocking {
        val file = journal()
        val repo = testRepository()
        repo.setActiveFile(file.toString())
        val log = collectEvents(repo)

        val changed = "# 2026\n\n- [x] a\n- b\n- c\n".toByteArray(Charsets.UTF_8)
        Files.write(file, changed)
        repo.refresh()
        log.stop()

        val state = repo.state.value as RepositoryState.Loaded
        assertEquals(Fingerprint.of(changed), state.fingerprint)
        assertEquals(5, state.model.size)
        assertEquals(
            listOf<RepositoryEvent>(RepositoryEvent.ExternalChange(file.toString(), Fingerprint.of(changed))),
            log.events.toList(),
        )
    }

    @Test
    fun recentsAvailability() = runBlocking {
        val a = journal("a.md")
        val b = journal("b.md")
        val repo = testRepository()
        repo.setActiveFile(a.toString())
        repo.setActiveFile(b.toString())
        assertEquals(
            listOf(RecentFile(b.toString(), true), RecentFile(a.toString(), true)),
            repo.recentFiles.value,
        )

        Files.delete(a)
        repo.refresh()
        assertEquals(
            listOf(RecentFile(b.toString(), true), RecentFile(a.toString(), false)),
            repo.recentFiles.value,
        )

        repo.removeRecent(a.toString())
        assertEquals(listOf(RecentFile(b.toString(), true)), repo.recentFiles.value)
    }

    @Test
    fun setActiveFileMovesToTop() = runBlocking {
        val a = journal("a.md")
        val b = journal("b.md")
        val repo = testRepository()

        repo.setActiveFile(a.toString())
        repo.setActiveFile(b.toString())
        repo.setActiveFile(a.toString())

        assertEquals(listOf(a.toString(), b.toString()), repo.recentFiles.value.map { it.path })
        assertEquals(a.toString(), (repo.state.value as RepositoryState.Loaded).path)
    }

    @Test
    fun conflictNamesListedAndUntouched() = runBlocking {
        val file = journal()
        val conflictName = "bujo.sync-conflict-20261204-101530-ABCDEFG.md"
        val conflictBytes = "# conflicto\n".toByteArray(Charsets.UTF_8)
        val conflict = journal(conflictName, conflictBytes)
        journal("otro.sync-conflict-20261204-101530-ABCDEFG.md")
        val modified = FileTime.fromMillis(1_700_000_000_000L)
        Files.setLastModifiedTime(conflict, modified)
        val repo = testRepository()

        repo.setActiveFile(file.toString())
        repo.refresh()

        assertEquals(listOf(conflictName), repo.conflictFiles.value)
        assertArrayEquals(conflictBytes, Files.readAllBytes(conflict))
        assertEquals(modified, Files.getLastModifiedTime(conflict))
    }
}
