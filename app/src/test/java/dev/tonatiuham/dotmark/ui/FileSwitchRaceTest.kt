package dev.tonatiuham.dotmark.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.FileRepository
import dev.tonatiuham.dotmark.data.GatedReadFileOps
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.domain.projection.ProjectedList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.file.Paths
import java.time.LocalDate

/**
 * Review CR-01: an action planned on the file that was active when the user acted is never written to another file. A
 * panel tap on a recent switches the file while the rows of the previous one are still on screen; here the read of the new
 * file is held (a slow disk), a row of the old file is tapped or its edit sheet is used in that window, and then the read
 * goes on. The new file is a copy of the old one with the same name in another folder (a backup or a sync copy, the case of
 * C-02 and ADR-209), so an action anchored on the old file would find its line in the new one too. Neither file may change
 * by a single byte. Real temp files; synthetic text only.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FileSwitchRaceTest {
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 4)
    private val d1 = LocalDate.of(2026, 12, 1)

    private lateinit var file: File
    private lateinit var copy: File
    private lateinit var ops: GatedReadFileOps
    private lateinit var repository: FileRepository
    private lateinit var container: AppContainer
    private lateinit var viewModel: AppViewModel

    private val store = ViewModelStore()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        ops.release()
        val scope = if (::viewModel.isInitialized) viewModel.viewModelScope.coroutineContext.job else null
        store.clear()
        // Its producers on Dispatchers.Default end after the cancel and resume on Main: wait for them while Main is set,
        // or their resume fails after resetMain and is reported in a later test of the same JVM.
        if (scope != null) runBlocking { withTimeout(5_000) { scope.join() } }
        Dispatchers.resetMain()
    }

    private val journal = listOf("# 2026", "", dayHeading(d1), "- [ ] uno", "- [ ] dos")

    private fun open() {
        val bytes = journal.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)
        file = File(folder.newFolder("trabajo"), "bujo.md").apply { writeBytes(bytes) }
        copy = File(folder.newFolder("respaldo"), "bujo.md").apply { writeBytes(bytes) }
        ops = GatedReadFileOps()
        val preferences = InMemoryPreferencesStore()
        repository = testRepository(ops = ops, prefs = preferences, watcher = FakeFileWatcher(), debounceMillis = 50)
        runBlocking {
            // The copy is opened first, so it is a recent when the first file becomes the active one.
            repository.setActiveFile(copy.absolutePath)
            repository.setActiveFile(file.absolutePath)
        }
        container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { today })
        viewModel = ViewModelProvider(store, AppViewModel.factory(container))[AppViewModel::class.java]
        waitFor { viewModel.current.value?.rows?.any { it.text == "uno" } == true }
    }

    private fun waitFor(timeoutMillis: Long = 5_000, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMillis
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "condition not met after $timeoutMillis ms" }
            Thread.sleep(10)
        }
    }

    private fun loadedPath() = (repository.state.value as? RepositoryState.Loaded)?.path

    /** The rows of the first file as the content pane shows them, and its row "uno". */
    private fun shownRow(): Pair<ProjectedList, EntryRow> {
        val list = viewModel.current.value!!
        return list to list.rows.first { it.text == "uno" }
    }

    /** Taps the copy in the panel and waits until its read has started and is held (the old rows are still on screen). */
    private fun startSwitchToTheCopy() {
        ops.hold(Paths.get(copy.absolutePath))
        viewModel.onPanelRecent(copy.absolutePath)
        assertTrue("the read of the copy started", ops.awaitHeld())
        assertEquals("the old file is still the one on screen", file.absolutePath, loadedPath())
    }

    @Test
    fun aRowOfTheOldFileTappedWhileThePanelSwitchLoadsTheNewOneWritesNeitherFile() {
        open()
        val fileBefore = file.readBytes()
        val copyBefore = copy.readBytes()
        val (list, row) = shownRow()
        startSwitchToTheCopy()

        viewModel.onCircleTap(list, row)
        ops.release()

        waitFor { loadedPath() == copy.absolutePath }
        // The tap's write, queued behind the switch, has had time to run.
        Thread.sleep(300)
        assertArrayEquals("the new file is byte-identical", copyBefore, copy.readBytes())
        assertArrayEquals("the old file is byte-identical", fileBefore, file.readBytes())
        waitFor { viewModel.discard.value != null }
        assertNotNull("the refusal is told like any other discarded write", viewModel.discard.value)
    }

    @Test
    fun anEditSheetOfTheOldFileOpenedWhileThePanelSwitchLoadsClosesAndItsSaveWritesNeitherFile() {
        open()
        val fileBefore = file.readBytes()
        val copyBefore = copy.readBytes()
        val (list, row) = shownRow()
        startSwitchToTheCopy()

        viewModel.openEdit(list, row)
        ops.release()

        waitFor { loadedPath() == copy.absolutePath }
        Thread.sleep(200)
        viewModel.onSaveEdit("cambiada", emptyList())
        Thread.sleep(300)
        assertArrayEquals("the new file is byte-identical", copyBefore, copy.readBytes())
        assertArrayEquals("the old file is byte-identical", fileBefore, file.readBytes())
        assertEquals("the sheet planned on the old file closed with the switch", null, viewModel.editTarget.value)
    }

    @Test
    fun theComposerOpenedOnTheOldFileClosesWithTheSwitchAndWritesNeitherFile() {
        open()
        val fileBefore = file.readBytes()
        val copyBefore = copy.readBytes()
        startSwitchToTheCopy()

        viewModel.openComposer()
        ops.release()

        waitFor { loadedPath() == copy.absolutePath }
        Thread.sleep(200)
        viewModel.onCompose(dev.tonatiuham.dotmark.core.insertion.NewEntryKind.TASK, "nueva", emptyList())
        Thread.sleep(300)
        assertArrayEquals("the new file is byte-identical", copyBefore, copy.readBytes())
        assertArrayEquals("the old file is byte-identical", fileBefore, file.readBytes())
        assertEquals("the composer opened on the old file closed with the switch", null, viewModel.composer.value)
    }
}
