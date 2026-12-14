package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.FileRepository
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_TEXT_TAG
import dev.tonatiuham.dotmark.ui.sheets.EDIT_TEXT_TAG
import dev.tonatiuham.dotmark.widget.WidgetRequest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

/**
 * What the app does with a request from the widget (spec 12 §3, §4 and §6; D-09, D-10): it waits for the file, then only
 * navigates. "+" opens the "Crear" panel on Tarea with its field focused, also on a cold start; without a file the request is
 * dropped. No request writes: the journal's bytes are the same after every case (T-06-11). Synthetic journal in a temp folder.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class WidgetRequestUiTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private val day = LocalDate.of(2026, 12, 1)
    private lateinit var file: File
    private lateinit var original: ByteArray
    private lateinit var repository: FileRepository
    private lateinit var preferences: InMemoryPreferencesStore
    private lateinit var viewModel: AppViewModel

    private fun journal(vararg lines: String) {
        file = folder.newFile("bujo.md")
        original = (listOf("# 2026", "", dayHeading(day)) + lines).joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)
        file.writeBytes(original)
    }

    /** The app's objects over [journal], with the repository not started yet (as at a cold start). */
    private fun app() {
        preferences = InMemoryPreferencesStore()
        repository = testRepository(prefs = preferences, watcher = FakeFileWatcher())
        val container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { day.plusDays(1) })
        viewModel = AppViewModel(container)
    }

    private fun show() = rule.setContent { AppRoot(viewModel, paneLayout = PaneLayout.ONE) }

    /** The app open on the loaded [journal]. */
    private fun loaded(vararg lines: String) {
        journal(*lines)
        app()
        runBlocking { repository.setActiveFile(file.absolutePath) }
        show()
        waitFor { count(SHELL_TITLE_TAG) == 1 && viewModel.current.value != null }
    }

    private fun request(request: WidgetRequest) = rule.runOnUiThread { viewModel.onWidgetRequest(request) }

    private fun count(tag: String) = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    /** Polls [condition] in real time: the file is read on another thread. */
    private fun waitFor(what: String = "condition", condition: () -> Boolean) {
        val end = System.currentTimeMillis() + 10_000
        rule.waitForIdle()
        while (!condition()) {
            if (System.currentTimeMillis() >= end) throw AssertionError("$what not met")
            Thread.sleep(10)
            rule.waitForIdle()
        }
    }

    /** The "Crear" panel is open on Tarea, with the text field focused (spec 07 §4.1, ADR-094). */
    private fun assertComposerOnTareaFocused() {
        waitFor("the composer is open") { count(COMPOSER_TEXT_TAG) == 1 }
        waitFor("its field is focused") {
            rule.onNodeWithTag(COMPOSER_TEXT_TAG).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) == true
        }
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).assertIsFocused()
        rule.onNode(hasText("Tarea") and isSelectable()).assertIsSelected()
    }

    private fun assertNothingWritten() = assertArrayEquals("the journal is unchanged", original, file.readBytes())

    @Test
    fun createOverALoadedJournalOpensTheComposerOnTareaWithTheFieldFocused() {
        loaded("- [ ] uno", "- [ ] dos")

        request(WidgetRequest.Create)

        assertComposerOnTareaFocused()
        assertEquals("planned on the loaded file", file.absolutePath, viewModel.composer.value?.path)
        assertEquals(Screen.Home, viewModel.screen.value)
        assertNothingWritten()
    }

    @Test
    fun createOnAColdStartOpensTheComposerOnceTheJournalIsLoaded() {
        journal("- [ ] uno")
        app()
        runBlocking { preferences.useFile(file.absolutePath) }
        assertEquals(RepositoryState.Loading, repository.state.value)

        request(WidgetRequest.Create)
        rule.waitForIdle()
        assertNull("nothing opens before the file is loaded", viewModel.composer.value)

        show()

        assertComposerOnTareaFocused()
        assertEquals("planned on the loaded file", file.absolutePath, viewModel.composer.value?.path)
        assertNothingWritten()
    }

    @Test
    fun createWithNoFileIsDroppedAlsoAfterAFileIsChosen() {
        journal("- [ ] uno")
        app()
        show()
        waitFor("no file") { repository.state.value == RepositoryState.NoFile }

        request(WidgetRequest.Create)
        rule.waitForIdle()
        assertNull(viewModel.composer.value)

        runBlocking { repository.setActiveFile(file.absolutePath) }
        waitFor("the file is loaded") { viewModel.current.value != null && count(SHELL_TITLE_TAG) == 1 }
        rule.waitForIdle()

        assertNull("the dropped request does not come back", viewModel.composer.value)
        assertEquals(0, count(COMPOSER_TEXT_TAG))
        assertNothingWritten()
    }

    @Test
    fun createWithTheEditPanelOfARowOpenClosesItFirst() {
        loaded("- [ ] uno", "- [ ] dos")
        rule.onAllNodesWithText("uno").onFirst().performClick()
        waitFor("the edit panel is open") { count(EDIT_TEXT_TAG) == 1 }

        request(WidgetRequest.Create)

        assertComposerOnTareaFocused()
        assertNull(viewModel.editTarget.value)
        waitFor("the edit panel is gone") { count(EDIT_TEXT_TAG) == 0 }
        assertNothingWritten()
    }
}
