package dev.tonatiuham.dotmark.ui

import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.FileRepository
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.EntryUseCases
import dev.tonatiuham.dotmark.domain.UndoStack
import dev.tonatiuham.dotmark.domain.UseCaseResult
import dev.tonatiuham.dotmark.domain.settings.Accent
import dev.tonatiuham.dotmark.domain.settings.AppSettings
import dev.tonatiuham.dotmark.domain.settings.NotificationKind
import dev.tonatiuham.dotmark.domain.settings.ThemeMode
import dev.tonatiuham.dotmark.ui.settings.SettingsViewModel
import dev.tonatiuham.dotmark.ui.settings.applyPickedFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate
import java.time.LocalTime

/**
 * SET-01 and SET-02 logic over real temp files: every setter changes only its own setting, the stepper stays in 0..20,
 * a picked document switches the file through `EntryUseCases.switchFile` only when it resolves to a local `.md` path,
 * a rejected or cancelled pick keeps the current file, recents are capped and removable, and the storage permission is
 * re-read on demand. Nothing in settings ever reaches the markdown file (SET-02). Synthetic text only.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 4)
    private val externalStorage = "com.android.externalstorage.documents"
    private val notLocalMessage = "No se pudo usar ese archivo. Elige uno del almacenamiento del teléfono."
    private val notMarkdownMessage = "Elige un archivo .md."

    private lateinit var preferences: InMemoryPreferencesStore
    private lateinit var repository: FileRepository
    private lateinit var viewModel: SettingsViewModel
    private lateinit var first: File
    private var granted = true

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        if (::viewModel.isInitialized) viewModel.endAndWait()
        Dispatchers.resetMain()
    }

    private fun journal(text: String): ByteArray =
        listOf("# 2026", "", "## 04.Dic.Vie", "- [ ] $text").joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)

    private fun newMarkdown(name: String, text: String = name): File =
        folder.newFile(name).also { it.writeBytes(journal(text)) }

    private fun open() {
        first = newMarkdown("primero.md", "uno")
        preferences = InMemoryPreferencesStore()
        repository = testRepository(prefs = preferences, watcher = FakeFileWatcher(), debounceMillis = 50)
        runBlocking { repository.setActiveFile(first.absolutePath) }
        val undo = UndoStack()
        val entries = EntryUseCases(repository, undo, Clock { today })
        viewModel = SettingsViewModel(preferences, repository, entries) { granted }
    }

    private fun waitFor(timeoutMillis: Long = 10_000, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMillis
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "condition not met after $timeoutMillis ms" }
            Thread.sleep(10)
        }
    }

    private fun stored(): AppSettings = runBlocking { preferences.settings().first() }

    private fun loadedPath(): String? = (repository.state.value as? RepositoryState.Loaded)?.path

    private fun picked(file: File) = viewModel.onPicked(externalStorage, "raw:" + file.absolutePath)

    @Test
    fun changingTheThemeStoresItAndLeavesEveryOtherSettingUnchanged() {
        open()
        viewModel.setAccent(Accent.TEAL)
        viewModel.setShowNotes(false)
        viewModel.setLeftHanded(true)
        viewModel.setNotificationEnabled(NotificationKind.AFTERNOON, false)
        viewModel.setNotificationTime(NotificationKind.NIGHT, LocalTime.of(20, 30))
        viewModel.stepRecent(+1)
        val before = stored()

        viewModel.setTheme(ThemeMode.DARK)

        assertEquals(before.copy(themeMode = ThemeMode.DARK), stored())
        assertEquals(ThemeMode.DARK, viewModel.settings.value.themeMode)
        assertEquals(Accent.TEAL, stored().accent)
        assertEquals(6, stored().recentDoneCount)
        assertFalse(stored().showNotes)
        assertFalse(stored().notification(NotificationKind.AFTERNOON).enabled)
        assertEquals(LocalTime.of(20, 30), stored().notification(NotificationKind.NIGHT).time)
    }

    @Test
    fun everyOtherSetterChangesOnlyItsOwnSetting() {
        open()
        val defaults = AppSettings()
        viewModel.setAccent(Accent.PEACH)
        assertEquals(defaults.copy(accent = Accent.PEACH), stored())
        viewModel.setLeftHanded(true)
        assertEquals(defaults.copy(accent = Accent.PEACH, leftHanded = true), stored())
        viewModel.setShowNotes(false)
        assertEquals(defaults.copy(accent = Accent.PEACH, leftHanded = true, showNotes = false), stored())
        viewModel.setNotificationEnabled(NotificationKind.RITUAL, false)
        viewModel.setNotificationTime(NotificationKind.RITUAL, LocalTime.of(8, 15))
        val ritual = stored().notification(NotificationKind.RITUAL)
        assertFalse(ritual.enabled)
        assertEquals(LocalTime.of(8, 15), ritual.time)
        assertEquals(defaults.notification(NotificationKind.AFTERNOON), stored().notification(NotificationKind.AFTERNOON))
        assertEquals(defaults.notification(NotificationKind.NIGHT), stored().notification(NotificationKind.NIGHT))
        assertEquals(defaults.recentDoneCount, stored().recentDoneCount)
    }

    @Test
    fun theStepperMovesOneAtATimeAndStaysBetweenZeroAndTwenty() {
        open()
        viewModel.stepRecent(+1)
        assertEquals(6, stored().recentDoneCount)
        viewModel.stepRecent(-1)
        assertEquals(5, stored().recentDoneCount)

        repeat(30) { viewModel.stepRecent(+1) }
        assertEquals(20, stored().recentDoneCount)
        viewModel.stepRecent(+1)
        assertEquals(20, stored().recentDoneCount)

        repeat(30) { viewModel.stepRecent(-1) }
        assertEquals(0, stored().recentDoneCount)
        viewModel.stepRecent(-1)
        assertEquals(0, stored().recentDoneCount)
    }

    @Test
    fun settingsNeverTouchTheMarkdownFile() {
        open()
        val bytes = first.readBytes()

        viewModel.setTheme(ThemeMode.LIGHT)
        viewModel.setAccent(Accent.RED)
        viewModel.setLeftHanded(true)
        viewModel.setShowNotes(false)
        viewModel.setNotificationEnabled(NotificationKind.NIGHT, false)
        viewModel.setNotificationTime(NotificationKind.NIGHT, LocalTime.of(21, 0))
        viewModel.stepRecent(-1)

        assertArrayEquals(bytes, first.readBytes())
    }

    @Test
    fun pickingALocalMarkdownFileSwitchesToItAndPutsItFirstInTheRecents() {
        open()
        val second = newMarkdown("segundo.md", "dos")

        picked(second)

        waitFor { loadedPath() == second.absolutePath }
        waitFor { viewModel.activePath.value == second.absolutePath }
        assertEquals(listOf(second.absolutePath, first.absolutePath), viewModel.recentFiles.value.map { it.path })
        assertNull(viewModel.message.value)
    }

    @Test
    fun aResolvedPrimaryDocumentIdMapsToTheStorageRoot() = runBlocking {
        val switched = mutableListOf<String>()

        val message = applyPickedFile(externalStorage, "primary:Sync/bujo.md") {
            switched += it
            UseCaseResult.Done()
        }

        assertNull(message)
        assertEquals(listOf("/storage/emulated/0/Sync/bujo.md"), switched)
    }

    @Test
    fun aPickedPathThatDoesNotExistIsToldAsNotLocalAndTheActiveFileStays() {
        open()
        val missing = File(first.parentFile, "no-existe.md")

        picked(missing)

        waitFor { viewModel.message.value != null }
        assertEquals(notLocalMessage, viewModel.message.value)
        assertEquals(first.absolutePath, loadedPath())
        assertEquals(first.absolutePath, runBlocking { preferences.activeFile() })
        assertEquals(listOf(first.absolutePath), viewModel.recentFiles.value.map { it.path })
    }

    @Test
    fun aNonMarkdownFileIsRefusedWithTheShortMessageAndTheActiveFileStays() {
        open()
        val text = newMarkdown("notas.txt")

        picked(text)

        assertEquals(notMarkdownMessage, viewModel.message.value)
        assertEquals(first.absolutePath, loadedPath())
        assertEquals(listOf(first.absolutePath), viewModel.recentFiles.value.map { it.path })
    }

    @Test
    fun aProviderThatIsNotLocalStorageIsRefusedWithTheOtherMessageAndTheActiveFileStays() {
        open()

        viewModel.onPicked("com.google.android.apps.docs.storage", "document:123")

        assertEquals(notLocalMessage, viewModel.message.value)
        assertEquals(first.absolutePath, loadedPath())
    }

    @Test
    fun aUriWithoutADocumentIdIsNotALocalFile() = runBlocking {
        var switches = 0

        val message = applyPickedFile(externalStorage, null) {
            switches++
            UseCaseResult.Done()
        }

        assertEquals(notLocalMessage, message)
        assertEquals(0, switches)
    }

    @Test
    fun cancellingThePickerChangesNothingAndShowsNoMessage() {
        open()
        val recentsBefore = viewModel.recentFiles.value

        viewModel.onPicked(null, null)

        assertNull(viewModel.message.value)
        assertEquals(first.absolutePath, loadedPath())
        assertEquals(recentsBefore, viewModel.recentFiles.value)
    }

    @Test
    fun theMessageStaysUntilItIsClearedOrTheNextPickReplacesIt() {
        open()
        viewModel.onPicked(externalStorage, "raw:" + newMarkdown("x.txt").absolutePath)
        assertEquals(notMarkdownMessage, viewModel.message.value)

        viewModel.clearMessage()

        assertNull(viewModel.message.value)
    }

    @Test
    fun pickingAValidEmptyMarkdownSwitchesToItAndLoadsAnEmptyModel() {
        open()
        val empty = folder.newFile("vacio.md")

        picked(empty)

        waitFor { loadedPath() == empty.absolutePath }
        val loaded = repository.state.value as RepositoryState.Loaded
        assertEquals(0, loaded.model.size)
        assertNull(viewModel.message.value)
    }

    @Test
    fun tappingARecentSwitchesToThatFile() {
        open()
        val second = newMarkdown("segundo.md", "dos")
        picked(second)
        waitFor { loadedPath() == second.absolutePath }

        viewModel.onRecent(first.absolutePath)

        waitFor { loadedPath() == first.absolutePath }
        waitFor { viewModel.activePath.value == first.absolutePath }
    }

    @Test
    fun anUnavailableRecentIsMarkedAndRemovingItDropsItFromTheRecents() {
        open()
        val second = newMarkdown("segundo.md", "dos")
        picked(second)
        waitFor { loadedPath() == second.absolutePath }
        assertTrue(first.delete())
        runBlocking { repository.refresh() }

        val firstEntry = viewModel.recentFiles.value.single { it.path == first.absolutePath }
        assertFalse(firstEntry.available)

        viewModel.removeRecent(first.absolutePath)

        waitFor { viewModel.recentFiles.value.none { it.path == first.absolutePath } }
        assertEquals(listOf(second.absolutePath), viewModel.recentFiles.value.map { it.path })
        assertEquals(second.absolutePath, loadedPath())
    }

    @Test
    fun theRecentsNeverExceedFive() {
        open()
        repeat(7) { index ->
            val file = newMarkdown("otro$index.md", "n$index")
            picked(file)
            waitFor { loadedPath() == file.absolutePath }
        }

        assertEquals(5, viewModel.recentFiles.value.size)
    }

    @Test
    fun theStoragePermissionIsReadAgainOnDemand() {
        granted = true
        open()
        assertTrue(viewModel.storageGranted.value)

        granted = false
        assertTrue("it is not read on its own", viewModel.storageGranted.value)
        viewModel.refreshPermission()

        assertFalse(viewModel.storageGranted.value)
    }
}
