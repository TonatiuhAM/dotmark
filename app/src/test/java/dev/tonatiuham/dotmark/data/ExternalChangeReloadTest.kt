package dev.tonatiuham.dotmark.data

import dev.tonatiuham.dotmark.core.action.Actions
import dev.tonatiuham.dotmark.core.dates.SpanishDates
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.FileTime
import java.time.LocalDate

/** SYNC-05 and the directory-event half of SYNC-06 through the repository, in virtual time (spec 04 3.7, 3.8). */
@OptIn(ExperimentalCoroutinesApi::class)
class ExternalChangeReloadTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val day = LocalDate.of(2026, 12, 1)
    private val heading = SpanishDates.formatDayHeading(day)
    private val original = "# 2026\n\n$heading\n- [ ] a\n"
    private val replaced = "# 2026\n\n$heading\n- [ ] a\n- [ ] de syncthing\n"

    private fun utf8(text: String) = text.toByteArray(Charsets.UTF_8)

    private inner class Fixture(
        val repo: FileRepository,
        val fake: FakeFileWatcher,
        val spy: SpyFileOps,
        val dir: Path,
        val file: Path,
        val events: EventLog,
        private val scope: CoroutineScope,
    ) {
        fun loaded() = repo.state.value as RepositoryState.Loaded

        fun externalChanges() = events.events.filterIsInstance<RepositoryEvent.ExternalChange>()

        fun close() {
            events.stop()
            scope.cancel()
        }
    }

    /** A repository over `bujo.md` already loaded; [observing] starts the watcher; counters start from zero. */
    private suspend fun TestScope.fixture(observing: Boolean = true): Fixture {
        val dir = folder.root.toPath()
        val file = dir.resolve("bujo.md")
        Files.write(file, utf8(original))
        val dispatcher = StandardTestDispatcher(testScheduler)
        val scope = CoroutineScope(SupervisorJob() + dispatcher)
        val fake = FakeFileWatcher()
        val spy = SpyFileOps()
        val repo = testRepository(ops = spy, watcher = fake, dispatcher = dispatcher, scope = scope)
        val events = backgroundScope.collectEvents(repo)
        repo.setActiveFile(file.toString())
        if (observing) repo.startObserving()
        spy.reads = 0
        return Fixture(repo, fake, spy, dir, file, events, scope)
    }

    /** Syncthing's way: the new content goes to a temp name in the directory and is renamed over the target. */
    private fun replaceLikeSyncthing(f: Fixture, text: String) {
        val tmp = f.dir.resolve(".syncthing.bujo.md.tmp")
        Files.write(tmp, utf8(text))
        Files.move(tmp, f.file, StandardCopyOption.ATOMIC_MOVE)
    }

    private suspend fun TestScope.settle(millis: Long = 250) {
        advanceTimeBy(millis)
        runCurrent()
    }

    @Test
    fun externalReplacementReloads() = runTest {
        val f = fixture()
        val before = f.loaded().fingerprint

        replaceLikeSyncthing(f, replaced)
        f.fake.emit(".syncthing.bujo.md.tmp")
        f.fake.emit("bujo.md")

        advanceTimeBy(249)
        runCurrent()
        assertEquals("nothing is read before the debounce ends", 0, f.spy.reads)
        assertEquals(before, f.loaded().fingerprint)

        advanceTimeBy(1)
        runCurrent()
        val state = f.loaded()
        assertEquals(Fingerprint.of(utf8(replaced)), state.fingerprint)
        assertEquals(1, f.externalChanges().size)
        assertEquals(Fingerprint.of(utf8(replaced)), f.externalChanges().single().fingerprint)
        assertEquals(1, f.spy.reads)
        f.close()
    }

    @Test
    fun burstCoalesced() = runTest {
        val f = fixture()
        replaceLikeSyncthing(f, replaced)

        repeat(5) {
            f.fake.emit("bujo.md")
            advanceTimeBy(50)
            runCurrent()
        }
        settle()

        assertEquals("five events inside the window are one read", 1, f.spy.reads)
        assertEquals(1, f.externalChanges().size)
        f.close()
    }

    @Test
    fun ownWriteNoReload() = runTest {
        val f = fixture()

        val outcome = f.repo.write(Actions.createEntry(day, NewEntryKind.TASK, "propia", emptyList()), f.file.toString())
        assertTrue(outcome is WriteOutcome.Written)
        val afterWrite = f.repo.state.value
        f.fake.emit(".bujo.md.dotmark-tmp")
        f.fake.emit("bujo.md")
        settle()

        assertTrue("the repository's own write is not an external change", f.externalChanges().isEmpty())
        assertSame("no new state is published for an own write", afterWrite, f.repo.state.value)
        f.close()
    }

    @Test
    fun ignoredNames() = runTest {
        val f = fixture()
        val before = f.repo.state.value

        f.fake.emit(".bujo.md.dotmark-tmp")
        f.fake.emit(".syncthing.bujo.md.tmp")
        f.fake.emit("otro.md")
        settle(1_000)

        assertEquals(0, f.spy.reads)
        assertEquals("an ignored batch does not re-arm the watcher", 1, f.fake.starts.size)
        assertSame(before, f.repo.state.value)
        f.close()
    }

    @Test
    fun nullNameIsActiveFile() = runTest {
        val f = fixture()
        Files.write(f.file, utf8(replaced))

        f.fake.emit(null)
        settle()

        assertEquals(Fingerprint.of(utf8(replaced)), f.loaded().fingerprint)
        assertEquals(1, f.externalChanges().size)
        f.close()
    }

    @Test
    fun rearmAfterActiveFileEvent() = runTest {
        val f = fixture()
        assertEquals(listOf(FakeFileWatcher.Start(f.dir, "bujo.md")), f.fake.starts.toList())
        assertEquals(0, f.fake.stops)

        f.fake.emit("bujo.md")
        settle()

        assertEquals(1, f.fake.stops)
        assertEquals(
            listOf(FakeFileWatcher.Start(f.dir, "bujo.md"), FakeFileWatcher.Start(f.dir, "bujo.md")),
            f.fake.starts.toList(),
        )
        assertTrue(f.fake.isStarted)
        f.close()
    }

    @Test
    fun secondReplacementAlsoObserved() = runTest {
        val f = fixture()
        replaceLikeSyncthing(f, replaced)
        f.fake.emit("bujo.md")
        settle()
        val second = "$replaced- [ ] otra\n"

        replaceLikeSyncthing(f, second)
        f.fake.emit("bujo.md")
        settle()

        assertEquals(Fingerprint.of(utf8(second)), f.loaded().fingerprint)
        assertEquals(2, f.externalChanges().size)
        f.close()
    }

    /** Nothing tells of a change that comes while the watch is dropped and set again, so what is read then must have it. */
    @Test
    fun aChangeWhileTheWatchIsSetAgainIsNotLost() = runTest {
        val f = fixture()
        val second = "$replaced- [ ] otra\n"
        f.fake.whileBeingSet = {
            replaceLikeSyncthing(f, second)
            f.fake.emit("bujo.md")
        }

        replaceLikeSyncthing(f, replaced)
        f.fake.emit("bujo.md")
        settle(1_000)

        assertEquals(Fingerprint.of(utf8(second)), f.loaded().fingerprint)
        f.close()
    }

    @Test
    fun aFileDeletedWhileTheWatchIsSetAgainIsNotFound() = runTest {
        val f = fixture()
        f.fake.whileBeingSet = {
            Files.delete(f.file)
            f.fake.emit("bujo.md")
        }

        replaceLikeSyncthing(f, replaced)
        f.fake.emit("bujo.md")
        settle(1_000)

        assertEquals(RepositoryState.NotFound(f.file.toString()), f.repo.state.value)
        f.close()
    }

    @Test
    fun aChangeWhileAStartSetsTheWatchAgainIsNotLost() = runTest {
        val f = fixture()
        f.fake.whileBeingSet = {
            replaceLikeSyncthing(f, replaced)
            f.fake.emit("bujo.md")
        }

        f.repo.start()
        settle(1_000)

        assertEquals(Fingerprint.of(utf8(replaced)), f.loaded().fingerprint)
        f.close()
    }

    @Test
    fun aChangeOfTheNewActiveFileWhileItsWatchIsSetIsNotLost() = runTest {
        val f = fixture()
        val other = f.dir.resolve("otro.md")
        Files.write(other, utf8(original))
        f.fake.whileBeingSet = {
            Files.write(other, utf8(replaced))
            f.fake.emit("otro.md")
        }

        f.repo.setActiveFile(other.toString())
        settle(1_000)

        assertEquals(Fingerprint.of(utf8(replaced)), f.loaded().fingerprint)
        f.close()
    }

    @Test
    fun conflictAppearsOnDirectoryEvent() = runTest {
        val f = fixture()
        assertTrue(f.repo.conflictFiles.value.isEmpty())
        val name = "bujo.sync-conflict-20261201-120000-ABCDEFG.md"
        val conflict = f.dir.resolve(name)
        Files.write(conflict, utf8("# 2026\n\notra versión\n"))
        val stamp = FileTime.fromMillis(1_700_000_000_000L)
        Files.setLastModifiedTime(conflict, stamp)
        val bytes = Files.readAllBytes(conflict)

        f.fake.emit(name)
        settle()

        assertEquals(listOf(name), f.repo.conflictFiles.value)
        assertArrayEquals("the conflict file is only listed", bytes, Files.readAllBytes(conflict))
        assertEquals(stamp, Files.getLastModifiedTime(conflict))
        f.close()
    }

    @Test
    fun conflictRemovedOnDirectoryEvent() = runTest {
        val f = fixture(observing = false)
        val name = "bujo.sync-conflict-20261201-120000-ABCDEFG.md"
        val conflict = f.dir.resolve(name)
        Files.write(conflict, utf8("# 2026\n\notra versión\n"))
        f.repo.refresh()
        assertEquals(listOf(name), f.repo.conflictFiles.value)
        f.repo.startObserving()
        val bytes = Files.readAllBytes(conflict)
        val stamp = Files.getLastModifiedTime(conflict)

        // The user resolves it with another tool; the repository only follows the directory.
        Files.delete(conflict)
        f.fake.emit(name)
        settle()

        assertTrue(f.repo.conflictFiles.value.isEmpty())
        assertTrue(bytes.isNotEmpty() && stamp != null)
        f.close()
    }

    @Test
    fun stopObservingStopsWatcher() = runTest {
        val f = fixture()

        f.repo.stopObserving()
        assertEquals(1, f.fake.stops)
        assertTrue(!f.fake.isStarted)
        Files.write(f.file, utf8(replaced))
        f.fake.emit("bujo.md")
        settle(1_000)

        assertEquals(0, f.spy.reads)
        assertTrue(f.externalChanges().isEmpty())
        f.close()
    }

    @Test
    fun setActiveFileRestartsWatcher() = runTest {
        val f = fixture()
        val other = f.dir.resolve("otro.md")
        Files.write(other, utf8(original))

        f.repo.setActiveFile(other.toString())

        assertEquals(1, f.fake.stops)
        assertEquals(FakeFileWatcher.Start(f.dir, "otro.md"), f.fake.starts.last())
        assertEquals(2, f.fake.starts.size)
        f.close()
    }

    @Test
    fun resumeRefreshWithoutObserver() = runTest {
        val f = fixture(observing = false)
        replaceLikeSyncthing(f, replaced)

        f.repo.refresh()

        assertEquals(Fingerprint.of(utf8(replaced)), f.loaded().fingerprint)
        assertEquals(1, f.externalChanges().size)
        assertTrue("nothing is watched unless observing", f.fake.starts.isEmpty())
        f.close()
    }
}
