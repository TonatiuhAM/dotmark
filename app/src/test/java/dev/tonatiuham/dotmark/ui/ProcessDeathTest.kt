package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.DayFilter
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.settings.AppSettings
import dev.tonatiuham.dotmark.domain.settings.NotificationKind
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.ui.filter.ACTIVE_DAY_CHIP_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.FILTER_APPLY_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_GROUP_TAG
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_NOTIFICATION_TIME_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_SCREEN_TAG
import dev.tonatiuham.dotmark.ui.settings.TIME_PICKER_SHEET_TAG
import dev.tonatiuham.dotmark.ui.sheets.ACTION_ADD_SUBTASK
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_TEXT_TAG
import dev.tonatiuham.dotmark.ui.sheets.EDIT_TEXT_TAG
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

/**
 * The system kills the process and the user comes back: the saved state of the composition is kept, and everything else,
 * the view model with it, is new. No panel is open then, and one that is opened must not show what was typed in another
 * before, which saving would write on the wrong entry.
 *
 * ContinuityTest covers the other thing: a fold keeps the view model, and its open panels keep what was typed in them.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w470dp-h900dp")
class ProcessDeathTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    /** One process: view models of its own, over the saved state of the composition of the one before ([saved]). */
    private class Process(val viewModel: AppViewModel, val saved: SaveableStateRegistry, val others: ViewModelStoreOwner = Others()) {
        /** The view models the app makes as it needs them, which a fold keeps too. */
        private class Others : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
    }

    private val day = LocalDate.of(2026, 12, 1)
    private lateinit var file: File
    private lateinit var preferences: InMemoryPreferencesStore
    private var process by mutableStateOf<Process?>(null)

    private val viewModel get() = checkNotNull(process).viewModel

    private fun write(lines: List<String>) =
        file.writeText((listOf("# 2026", "", dayHeading(day)) + lines).joinToString("\n", postfix = "\n"))

    private fun startProcess(saved: Map<String, List<Any?>>?) {
        preferences = InMemoryPreferencesStore()
        val repository = testRepository(prefs = preferences, watcher = FakeFileWatcher())
        runBlocking { repository.setActiveFile(file.absolutePath) }
        val container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { day })
        val registry = SaveableStateRegistry(saved) { true }
        rule.runOnUiThread { process = Process(AppViewModel(container), registry) }
        waitFor { count(SHELL_TITLE_TAG) == 1 && viewModel.current.value != null }
    }

    private fun launch(vararg lines: String) {
        file = folder.newFile("bujo.md")
        write(lines.toList())
        rule.setContent {
            process?.let {
                CompositionLocalProvider(LocalSaveableStateRegistry provides it.saved, LocalViewModelStoreOwner provides it.others) {
                    AppRoot(it.viewModel, paneLayout = PaneLayout.ONE)
                }
            }
        }
        startProcess(saved = null)
    }

    /** The process dies with its state saved, and the user comes back; with [lines], the file was changed meanwhile. */
    private fun die(vararg lines: String) {
        val saved = leave()
        if (lines.isNotEmpty()) write(lines.toList())
        startProcess(saved)
        assertEquals("nothing opens by itself", 0, count(EDIT_TEXT_TAG) + count(COMPOSER_TEXT_TAG) + count(FILTER_APPLY_TAG))
    }

    /** The composition is gone, and this is the state it saved. */
    private fun leave(): Map<String, List<Any?>> {
        rule.waitForIdle()
        val saved = rule.runOnUiThread { checkNotNull(process).saved.performSave() }
        rule.runOnUiThread { process = null }
        rule.waitForIdle()
        assertEquals("the composition is gone", 0, count(SHELL_TITLE_TAG))
        return saved
    }

    private fun count(tag: String) = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    /** Polls [condition] in real time: the file is read on another thread. */
    private fun waitFor(condition: () -> Boolean) {
        val end = System.currentTimeMillis() + 10_000
        rule.waitForIdle()
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "condition not met" }
            Thread.sleep(10)
            rule.waitForIdle()
        }
    }

    /** Taps the first card that reads [text], and waits for its edit panel. */
    private fun edit(text: String) {
        waitFor { rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithText(text).onFirst().performClick()
        waitFor { count(EDIT_TEXT_TAG) == 1 }
    }

    private fun compose() {
        rule.onNodeWithContentDescription("Agregar").performClick()
        waitFor { count(COMPOSER_TEXT_TAG) == 1 }
    }

    private fun composeChild() {
        rule.onNodeWithText(ACTION_ADD_SUBTASK).performClick()
        waitFor { count(COMPOSER_TEXT_TAG) == 1 }
    }

    private fun openFilter() {
        rule.runOnUiThread { viewModel.openFilter() }
        waitFor { count(FILTER_APPLY_TAG) == 1 }
    }

    private fun openSettings() {
        rule.runOnUiThread { viewModel.openSettings() }
        waitFor { count(SETTINGS_SCREEN_TAG) == 1 }
        rule.waitForIdle()
    }

    private fun openTimeSheet() {
        rule.onNodeWithTag(SETTINGS_NOTIFICATION_TIME_TAG_PREFIX + NotificationKind.NIGHT.name).performScrollTo().performClick()
        waitFor { count(TIME_PICKER_SHEET_TAG) == 1 }
    }

    /** What the field tagged [tag] holds. */
    private fun typed(tag: String): String =
        rule.onNodeWithTag(tag).fetchSemanticsNode().config[SemanticsProperties.EditableText].text

    /** That the state these cases keep is the one a panel reads: with the view model kept, as in a fold, the text is there. */
    @Test
    fun withTheSameViewModelWhatWasTypedIsKept() {
        launch("- [ ] uno")
        edit("uno")
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextReplacement("otra cosa")

        val kept = viewModel
        val others = checkNotNull(process).others
        val saved = leave()
        rule.runOnUiThread { process = Process(kept, SaveableStateRegistry(saved) { true }, others) }
        waitFor { count(EDIT_TEXT_TAG) == 1 }
        assertEquals("otra cosa", typed(EDIT_TEXT_TAG))
    }

    @Test
    fun theEditPanelOfAnotherEntryShowsItsOwnText() {
        launch("- [ ] uno", "- [ ] dos")
        edit("uno")
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextReplacement("otra cosa")

        die()
        edit("dos")
        assertEquals("dos", typed(EDIT_TEXT_TAG))
    }

    @Test
    fun theEditPanelOfTheSameEntryShowsWhatTheFileSays() {
        launch("- [ ] uno", "- [ ] dos")
        edit("uno")
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextReplacement("otra cosa")

        die()
        edit("uno")
        assertEquals("uno", typed(EDIT_TEXT_TAG))
    }

    /** The first of two entries that read the same is done elsewhere meanwhile, so the other takes its place in the list. */
    @Test
    fun theEditPanelOfAnotherEntryThatReadsTheSameShowsItsOwnText() {
        launch("- [ ] pan", "- [ ] leche", "- [ ] pan")
        edit("pan")
        assertEquals("it is the first one", 3, viewModel.editTarget.value?.row?.index)
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextReplacement("pan integral")

        die("- [x] hecha", "- [ ] leche", "- [ ] pan")
        edit("pan")
        assertEquals("it is the other one", 5, viewModel.editTarget.value?.row?.index)
        assertEquals("pan", typed(EDIT_TEXT_TAG))
    }

    @Test
    fun theComposerOpensEmpty() {
        launch("- [ ] uno")
        compose()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("a medias")

        die()
        compose()
        assertEquals("", typed(COMPOSER_TEXT_TAG))
    }

    /** A panel need not be open when the process dies: the draft of one that was closed is saved too. */
    @Test
    fun theComposerOpensEmptyAfterOneThatWasClosed() {
        launch("- [ ] uno")
        compose()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("descartado")
        rule.runOnUiThread { viewModel.closeSheet() }
        waitFor { count(COMPOSER_TEXT_TAG) == 0 }

        die()
        compose()
        assertEquals("", typed(COMPOSER_TEXT_TAG))
    }

    @Test
    fun theComposerOfAChildOfAnotherEntryOpensEmpty() {
        launch("- [ ] uno", "- [ ] dos")
        edit("uno")
        composeChild()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("hija de uno")

        die()
        edit("dos")
        composeChild()
        assertEquals("dos", viewModel.composer.value?.parent?.row?.text)
        assertEquals("", typed(COMPOSER_TEXT_TAG))
    }

    @Test
    fun theFilterOfAnotherScreenShowsItsOwnChoices() {
        launch("- [ ] \$CASA: uno", "- \$CASA: nota")
        openFilter()
        rule.onNodeWithTag(FILTER_GROUP_TAG).performScrollTo().performClick()
        rule.onNodeWithTag(FILTER_GROUP_TAG).assertIsOn()

        die()
        rule.runOnUiThread { viewModel.navigate(Screen.Entries(ListScreen.NOTAS)) }
        openFilter()
        rule.onNodeWithTag(FILTER_GROUP_TAG).assertIsOff()
    }

    @Test
    fun theFilterOfAnotherScreenShowsItsOwnDay() {
        launch("- [ ] \$CASA: uno", "- \$CASA: nota")
        openFilter()
        rule.onNodeWithTag(FILTER_DAY_TAG_PREFIX + "yesterday").performScrollTo().performClick()
        rule.onNodeWithTag(FILTER_DAY_TAG_PREFIX + "yesterday").assertIsSelected()

        die()
        rule.runOnUiThread { viewModel.navigate(Screen.Entries(ListScreen.NOTAS)) }
        openFilter()
        rule.onNodeWithTag(FILTER_DAY_TAG_PREFIX + "yesterday").performScrollTo().assertIsNotSelected()
        rule.onNodeWithTag(FILTER_DAY_TAG_PREFIX + "today").assertIsNotSelected()
    }

    @Test
    fun theDayOfTheFilterThatWasOpenIsKeptWithTheSameViewModelsAndTheSameScreen() {
        launch("- [ ] \$CASA: uno")
        openFilter()
        rule.onNodeWithTag(FILTER_DAY_TAG_PREFIX + "today").performScrollTo().performClick()

        val kept = checkNotNull(process)
        val saved = leave()
        rule.runOnUiThread { process = Process(kept.viewModel, SaveableStateRegistry(saved) { true }, kept.others) }
        waitFor { count(FILTER_APPLY_TAG) == 1 }
        rule.onNodeWithTag(FILTER_DAY_TAG_PREFIX + "today").performScrollTo().assertIsSelected()
    }

    @Test
    fun theDayThatWasAppliedIsGoneAfterTheProcessEndsAndNothingIsStored() {
        launch("- [ ] \$CASA: uno", "- [ ] dos")
        rule.runOnUiThread { viewModel.applyView(TagFilter(), DayFilter.Yesterday, grouped = false) }
        waitFor { count(ACTIVE_DAY_CHIP_TAG) == 1 }
        rule.runOnUiThread { viewModel.navigate(Screen.Entries(ListScreen.NOTAS)) }
        rule.runOnUiThread { viewModel.applyView(TagFilter(), DayFilter.Today, grouped = false) }

        die()

        assertEquals("a new process has no day on any list", emptyList<DayFilter?>(), viewModel.views.value.values.mapNotNull { it.days })
        assertEquals(Screen.Home, viewModel.screen.value)
        assertEquals(0, count(ACTIVE_DAY_CHIP_TAG))
        assertEquals("nothing is stored", AppSettings(), runBlocking { preferences.settings().first() })
        openFilter()
        rule.onNodeWithTag(FILTER_DAY_TAG_PREFIX + "yesterday").performScrollTo().assertIsNotSelected()
    }

    /** The settings are not shown when the user comes back, and their saved state waits for them to open. */
    @Test
    fun theTimeSheetDoesNotOpenByItselfInTheSettings() {
        launch("- [ ] uno")
        openSettings()
        openTimeSheet()

        die()
        assertEquals(Screen.Home, viewModel.screen.value)
        openSettings()
        assertEquals("the time sheet is closed", 0, count(TIME_PICKER_SHEET_TAG))
        assertEquals("nothing is stored", AppSettings(), runBlocking { preferences.settings().first() })
        openTimeSheet()
    }

    /** A fold does not close it. */
    @Test
    fun withTheSameViewModelsTheTimeSheetStaysOpen() {
        launch("- [ ] uno")
        openSettings()
        openTimeSheet()

        val before = checkNotNull(process)
        val saved = leave()
        rule.runOnUiThread { process = Process(before.viewModel, SaveableStateRegistry(saved) { true }, before.others) }
        waitFor { count(TIME_PICKER_SHEET_TAG) == 1 }
    }
}
