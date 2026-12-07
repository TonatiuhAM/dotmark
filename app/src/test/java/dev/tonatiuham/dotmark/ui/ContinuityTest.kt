package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.ui.layout.NAV_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.layout.SCREENS_MENU_ENTRY_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_TEXT_TAG
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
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

/**
 * LAY-05 and SC-06, the Wave 0 proof of the fixed content slot (UI-SPEC "Continuity on fold and unfold"): a fold or an unfold
 * recreates the Activity, and the screen, the list scroll position, an open composer with its text and the open menu must
 * be the same afterwards. The ViewModel lives outside the composition as an Activity recreation keeps it; the saved state of
 * the composition goes through `StateRestorationTester`, with the navigation pane appearing and disappearing around the
 * content. Plan 05-08 extends these tests to every row of the continuity table.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w933dp-h704dp")
class ContinuityTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private lateinit var viewModel: AppViewModel
    private lateinit var file: File
    private lateinit var restoration: StateRestorationTester
    private var layout by mutableStateOf(PaneLayout.ONE)

    private fun launch(rows: Int) {
        file = folder.newFile("bujo.md")
        val lines = listOf("# 2026", "", dayHeading(LocalDate.of(2026, 12, 1))) + (1..rows).map { "- [ ] tarea $it" }
        file.writeBytes(lines.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8))
        val preferences = InMemoryPreferencesStore()
        val repository = testRepository(prefs = preferences, watcher = FakeFileWatcher())
        runBlocking { repository.setActiveFile(file.absolutePath) }
        val container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { LocalDate.of(2026, 12, 2) })
        viewModel = AppViewModel(container)
        restoration = StateRestorationTester(rule)
        restoration.setContent { AppRoot(viewModel, paneLayout = layout) }
        rule.waitUntil(5_000) { rule.onAllNodesWithTag(SHELL_TITLE_TAG).fetchSemanticsNodes().isNotEmpty() }
    }

    /** After the Activity recreation of a fold or an unfold, the navigation pane follows the layout that was set. */
    private fun assertPanes(next: PaneLayout) {
        rule.waitForIdle()
        val panes = rule.onAllNodesWithTag(NAV_PANE_TAG).fetchSemanticsNodes().size
        assertEquals("the navigation pane follows the layout", if (next == PaneLayout.TWO) 1 else 0, panes)
    }

    /**
     * Saves the composition's `rememberSaveable` state, disposes it and composes again with that state restored. The
     * rule-based tester of ui-test-junit4 names this `emulateSavedInstanceStateRestore`; the name of the new common API.
     */
    private fun emulateSaveAndRestore() = restoration.emulateSavedInstanceStateRestore()

    private fun count(tag: String) = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    private fun assertScrolledToRow30() {
        rule.onNodeWithText("tarea 30").assertIsDisplayed()
        assertEquals("the top of the list is no longer composed", 0, rule.onAllNodesWithText("tarea 1").fetchSemanticsNodes().size)
    }

    @Test
    fun theListScrollPositionSurvivesOneToTwoPanesAndBack() {
        launch(rows = 40)
        // The title is item 0, so index 30 is "tarea 30".
        rule.onNodeWithTag(SHELL_LIST_TAG).performScrollToIndex(30)
        rule.waitForIdle()
        assertScrolledToRow30()

        layout = PaneLayout.TWO
        emulateSaveAndRestore()
        assertPanes(PaneLayout.TWO)
        assertScrolledToRow30()

        layout = PaneLayout.ONE
        emulateSaveAndRestore()
        assertPanes(PaneLayout.ONE)
        assertScrolledToRow30()
    }

    @Test
    fun anOpenComposerKeepsItsTextAcrossTheFlipAndNothingIsWritten() {
        launch(rows = 3)
        val before = file.readBytes()
        rule.onNodeWithContentDescription("Agregar").performClick()
        rule.waitUntil(5_000) { count(COMPOSER_TEXT_TAG) > 0 }
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar al banco")

        layout = PaneLayout.TWO
        emulateSaveAndRestore()
        assertPanes(PaneLayout.TWO)
        assertEquals("the composer is still open", 1, count(COMPOSER_TEXT_TAG))
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).assertTextContains("llamar al banco")

        layout = PaneLayout.ONE
        emulateSaveAndRestore()
        assertPanes(PaneLayout.ONE)
        assertEquals("the composer is still open", 1, count(COMPOSER_TEXT_TAG))
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).assertTextContains("llamar al banco")
        assertArrayEquals("a layout change writes nothing", before, file.readBytes())
    }

    @Test
    fun theScreenAndTheOpenMenuAreUnchangedAcrossTheFlip() {
        launch(rows = 3)
        rule.runOnUiThread {
            viewModel.navigate(Screen.Entries(ListScreen.TERMINADAS))
            viewModel.openMenu()
        }
        rule.waitForIdle()
        assertEquals(6, count(SCREENS_MENU_ENTRY_TAG))

        layout = PaneLayout.TWO
        emulateSaveAndRestore()
        assertPanes(PaneLayout.TWO)
        assertEquals(Screen.Entries(ListScreen.TERMINADAS), viewModel.screen.value)
        assertTrue("the menu is still open", viewModel.menuOpen.value)
        assertEquals("the menu entries are still shown", 6, count(SCREENS_MENU_ENTRY_TAG))
        rule.onNodeWithTag(SHELL_TITLE_TAG).assertTextEquals("Terminadas")

        layout = PaneLayout.ONE
        emulateSaveAndRestore()
        assertPanes(PaneLayout.ONE)
        assertEquals(Screen.Entries(ListScreen.TERMINADAS), viewModel.screen.value)
        assertTrue("the menu is still open", viewModel.menuOpen.value)
        assertEquals(6, count(SCREENS_MENU_ENTRY_TAG))
    }
}
