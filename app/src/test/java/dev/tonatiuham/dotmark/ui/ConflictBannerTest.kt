package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

/** SC-04 under Robolectric: the `.sync-conflict` banner follows the files next to the active file, live. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ConflictBannerTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private val watcher = FakeFileWatcher()
    private lateinit var file: File

    private val first = "bujo.sync-conflict-20261204-120000-ABC.md"
    private val second = "bujo.sync-conflict-20261204-130000-DEF.md"

    private fun launch() {
        file = folder.newFile("bujo.md")
        file.writeBytes(
            listOf("# 2026", "", dayHeading(LocalDate.of(2026, 12, 1)), "- [ ] tarea")
                .joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8),
        )
        val preferences = InMemoryPreferencesStore()
        val repository = testRepository(prefs = preferences, watcher = watcher, debounceMillis = 50)
        runBlocking { repository.setActiveFile(file.absolutePath) }
        val container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { LocalDate.of(2026, 12, 2) })
        val viewModel = AppViewModel(container)
        rule.setContent { AppRoot(viewModel) }
        rule.waitUntil(5_000) { rule.onAllNodesWithText("tarea").fetchSemanticsNodes().isNotEmpty() }
        rule.waitUntil(5_000) { watcher.isStarted }
    }

    private fun create(name: String) {
        File(folder.root, name).writeText("conflicto")
        watcher.emit(name)
    }

    private fun remove(name: String) {
        assertTrue(File(folder.root, name).delete())
        watcher.emit(name)
    }

    private fun waitForText(text: String) =
        rule.waitUntil(5_000) { rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private fun waitForNoBanner() = rule.waitUntil(5_000) {
        rule.onAllNodesWithText("Hay un archivo de conflicto", substring = true).fetchSemanticsNodes().isEmpty() &&
            rule.onAllNodesWithText("Hay archivos de conflicto", substring = true).fetchSemanticsNodes().isEmpty()
    }

    @Test
    fun aConflictFileAppearingShowsTheSingularBannerWithItsName() {
        launch()
        waitForNoBanner()

        create(first)

        waitForText("Hay un archivo de conflicto de Syncthing: $first")
        rule.onNodeWithText("Hay un archivo de conflicto de Syncthing: $first").assertIsDisplayed()
    }

    @Test
    fun aSecondConflictFileSwitchesToThePluralBannerWithBothNames() {
        launch()
        create(first)
        waitForText("Hay un archivo de conflicto de Syncthing: $first")

        create(second)

        waitForText("Hay archivos de conflicto de Syncthing: $first, $second")
        assertEquals(
            0,
            rule.onAllNodesWithText("Hay un archivo de conflicto", substring = true).fetchSemanticsNodes().size,
        )
    }

    @Test
    fun deletingTheConflictFilesRemovesTheBanner() {
        launch()
        create(first)
        create(second)
        waitForText("Hay archivos de conflicto de Syncthing: $first, $second")

        remove(first)
        remove(second)

        waitForNoBanner()
    }

    @Test
    fun aConflictFileOfAnotherFileShowsNoBanner() {
        launch()

        create("otro.sync-conflict-20261204-120000-ABC.md")
        // The event is relevant only for the active file's own conflicts; give the debounce time to run and settle.
        rule.waitForIdle()
        Thread.sleep(300)
        rule.waitForIdle()

        waitForNoBanner()
    }

    @Test
    fun theBannerStaysAboveTheTitleSoItNeverCoversTheFirstRow() {
        launch()

        create(first)
        waitForText("Hay un archivo de conflicto de Syncthing: $first")
        rule.waitForIdle()

        val banner = rule.onNodeWithText("Hay un archivo de conflicto de Syncthing: $first").fetchSemanticsNode().boundsInRoot
        val title = rule.onNodeWithTag(SHELL_TITLE_TAG).fetchSemanticsNode().boundsInRoot
        assertTrue("title top ${title.top} must not be above the banner bottom ${banner.bottom}", title.top >= banner.bottom)
    }
}
