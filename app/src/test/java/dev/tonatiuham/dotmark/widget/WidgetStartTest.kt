package dev.tonatiuham.dotmark.widget

import dev.tonatiuham.dotmark.data.GatedReadFileOps
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.file.Paths
import java.time.LocalDate

/**
 * The widget's cold start (research Pitfall 3): a process the launcher creates for the widget has a repository that was
 * never started, so [AppContainer.ensureStarted] starts it once, and only while it is still Loading. It only reads: the
 * journal's bytes are the same after every call. Synthetic journal in a temp folder only.
 */
class WidgetStartTest {
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 2)
    private val preferences = InMemoryPreferencesStore()
    private val ops = GatedReadFileOps()
    private lateinit var journal: File

    /** The app opened a journal in an earlier process: only the stored active file survives into this one. */
    private fun openedEarlier(): ByteArray {
        journal = File(folder.newFolder(), "bujo.md")
        journal.writeBytes("# 2026\n\n${dayHeading(today)}\n- [ ] a\n- [ ] b\n".toByteArray(Charsets.UTF_8))
        runBlocking { testRepository(prefs = preferences).setActiveFile(journal.absolutePath) }
        return journal.readBytes()
    }

    /** A fresh process: a new repository over the same stored preferences, never started. */
    private fun coldContainer() = AppContainer(
        testRepository(ops = ops, prefs = preferences),
        preferences,
        PermissionChecker { true },
        Clock { today },
    )

    private fun reads(): Int = ops.reads(Paths.get(journal.absolutePath))

    @Test
    fun aColdRepositoryIsLoadingAndEnsureStartedLoadsTheStoredFile() {
        val before = openedEarlier()
        val container = coldContainer()
        assertEquals(RepositoryState.Loading, container.repository.state.value)

        runBlocking { container.ensureStarted() }

        val state = container.repository.state.value
        assertTrue("expected Loaded, got $state", state is RepositoryState.Loaded)
        assertEquals(journal.absolutePath, (state as RepositoryState.Loaded).path)
        assertEquals(1, reads())
        assertArrayEquals(before, journal.readBytes())
    }

    @Test
    fun calledTwiceItStartsTheRepositoryOnce() {
        val before = openedEarlier()
        val container = coldContainer()

        runBlocking {
            container.ensureStarted()
            container.ensureStarted()
        }

        assertTrue(container.repository.state.value is RepositoryState.Loaded)
        assertEquals(1, reads())
        assertArrayEquals(before, journal.readBytes())
    }

    @Test
    fun concurrentCallsStartTheRepositoryOnce() {
        val before = openedEarlier()
        val container = coldContainer()

        runBlocking {
            coroutineScope {
                repeat(8) { launch(Dispatchers.Default) { container.ensureStarted() } }
            }
        }

        assertTrue(container.repository.state.value is RepositoryState.Loaded)
        assertEquals(1, reads())
        assertArrayEquals(before, journal.readBytes())
    }

    @Test
    fun onARepositoryTheAppAlreadyLoadedItChangesNothing() {
        val before = openedEarlier()
        val container = coldContainer()
        runBlocking { container.repository.start() }
        val loaded = container.repository.state.value
        assertTrue(loaded is RepositoryState.Loaded)
        val readsBefore = reads()

        runBlocking { container.ensureStarted() }

        assertSame(loaded, container.repository.state.value)
        assertEquals(readsBefore, reads())
        assertArrayEquals(before, journal.readBytes())
    }

    @Test
    fun withNoActiveFileTheStateEndsNoFile() {
        val container = coldContainer()

        runBlocking { container.ensureStarted() }

        assertEquals(RepositoryState.NoFile, container.repository.state.value)
    }
}
