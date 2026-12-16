package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.down
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.moveBy
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.modelOf
import dev.tonatiuham.dotmark.domain.projection.ListOptions
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.projection.Projections
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.ui.layout.NAV_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.lists.FILTER_EMPTY_CLEAR_TAG
import dev.tonatiuham.dotmark.ui.lists.FILTER_EMPTY_TEXT
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_SCREEN_TAG
import dev.tonatiuham.dotmark.ui.states.STATE_CARD_TAG
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

private const val INNER_SCREEN = "w933dp-h704dp"

/**
 * NAV-07 and NAV-08 under Robolectric (spec 17 §4.3, ADR-230, ADR-231): a section change slides only the list, by the order
 * of the form shown, inside a frame whose controls neither slide nor double; a change to or from a screen that is not a
 * section does not slide; a change of rows inside a section starts no transition; the "+" is back after every section change; and
 * the E12 backstops of the UI-SPEC (empty, one-row, filtered-to-zero and reloading lists). The main clock is paused to read
 * the frames in the middle of a change.
 *
 * The rows of a section are projected on another thread, and by default the rule runs whatever collects them, and the
 * recomposer with it, on the thread they come from: one that is not there yet when the paused clock advances misses all
 * its frames. A standard dispatcher runs everything on the thread of the test.
 */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ListSlideTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>(effectContext = StandardTestDispatcher())
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 2)
    private val d1 = LocalDate.of(2026, 12, 1)

    /** Three pending tasks, one note and one done task; Migradas and Canceladas are empty. */
    private val journal = listOf(
        "# 2026", "",
        dayHeading(d1), "- [ ] tarea 1", "- [ ] tarea 2", "- [ ] tarea 3", "- una nota", "- [x] hecha", "",
    )

    private fun container(lines: List<String>): AppContainer {
        val file = folder.newFile("bujo.md")
        file.writeBytes(lines.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8))
        val preferences = InMemoryPreferencesStore()
        val repository = testRepository(prefs = preferences, watcher = FakeFileWatcher())
        runBlocking { repository.setActiveFile(file.absolutePath) }
        return AppContainer(repository, preferences, PermissionChecker { true }, Clock { today })
    }

    private fun launch(lines: List<String> = journal): AppViewModel {
        val viewModel = AppViewModel(container(lines))
        rule.setContent { AppRoot(viewModel) }
        rule.waitUntil(5_000) { titles().isNotEmpty() && viewModel.content.value != null }
        rule.waitForIdle()
        return viewModel
    }

    private fun titles(): List<String> = rule.onAllNodesWithTag(SHELL_TITLE_TAG).fetchSemanticsNodes()
        .map { node -> node.config[SemanticsProperties.Text].joinToString("") { it.text } }

    private fun title(text: String): SemanticsNodeInteraction = rule.onNode(hasTestTag(SHELL_TITLE_TAG) and hasText(text))

    private fun titleTop(text: String): Float = title(text).fetchSemanticsNode().boundsInRoot.top

    private fun settingsTop(): Float = rule.onNodeWithTag(SETTINGS_SCREEN_TAG).fetchSemanticsNode().boundsInRoot.top

    private fun settingsWidth(): Float = rule.onNodeWithTag(SETTINGS_SCREEN_TAG).fetchSemanticsNode().boundsInRoot.width

    private fun settingsShown(): Int = rule.onAllNodesWithTag(SETTINGS_SCREEN_TAG).fetchSemanticsNodes().size

    private fun plusCount(): Int = rule.onAllNodesWithContentDescription("Agregar").fetchSemanticsNodes().size

    private fun count(text: String): Int = rule.onAllNodesWithText(text).fetchSemanticsNodes().size

    private fun navPane(): Rect = rule.onNodeWithTag(NAV_PANE_TAG).fetchSemanticsNode().boundsInRoot

    private fun navigate(viewModel: AppViewModel, to: Screen) {
        rule.runOnUiThread { viewModel.navigate(to) }
        rule.waitForIdle()
    }

    /** Pauses the main clock, changes the screen and runs the first [millis] of the change. */
    private fun navigatePaused(viewModel: AppViewModel, to: Screen, millis: Long = 100) {
        pausedChange(millis) { viewModel.navigate(to) }
    }

    /** Pauses the main clock, runs [change] on the main thread and then the first [millis] of what it starts. */
    private fun pausedChange(millis: Long = 100, change: () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.runOnUiThread {
            change()
            // A state written outside composition reaches it once the global snapshot is applied.
            Snapshot.sendApplyNotifications()
        }
        rule.mainClock.advanceTimeBy(millis)
    }

    /** Runs the paused clock frame by frame until the change ends, checking [eachFrame] on every frame. */
    private fun runToIdle(eachFrame: () -> Unit = {}) {
        repeat(60) {
            rule.mainClock.advanceTimeByFrame()
            eachFrame()
        }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
    }

    @Test
    fun goingDownFromPendientesToNotasSlidesTheNewListInFromBelowAndKeepsOnePlus() {
        val viewModel = launch()
        val rest = titleTop("Pendientes")
        assertEquals(1, plusCount())

        navigatePaused(viewModel, Screen.Entries(ListScreen.NOTAS))

        assertEquals("both lists are on screen mid-slide", 2, titles().size)
        assertEquals("the + is in the frame, not in the sliding list", 1, plusCount())
        assertTrue("the incoming Notas list enters from below", titleTop("Notas") > rest + 1f)
        assertTrue("the outgoing Pendientes list leaves upward", titleTop("Pendientes") < rest - 1f)

        runToIdle { assertEquals("one + at every frame", 1, plusCount()) }

        assertEquals(listOf("Notas"), titles())
        assertEquals(1, plusCount())
        assertEquals(rest, titleTop("Notas"), 0.5f)
    }

    @Test
    fun goingUpFromNotasToPendientesSlidesTheNewListInFromAbove() {
        val viewModel = launch()
        navigate(viewModel, Screen.Entries(ListScreen.NOTAS))
        val rest = titleTop("Notas")

        navigatePaused(viewModel, Screen.Home)

        assertEquals(2, titles().size)
        assertTrue("the incoming Pendientes list enters from above", titleTop("Pendientes") < rest - 1f)
        assertTrue("the outgoing Notas list leaves downward", titleTop("Notas") > rest + 1f)
        runToIdle()
        assertEquals(listOf("Pendientes"), titles())
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun onTheSidebarNotasToTerminadasEntersFromAboveAndThePanelDoesNotMove() {
        // R-4, ADR-230: on the sidebar Terminadas is above Notas in the "Pantallas" rows, the reverse of the capsule.
        val viewModel = launch()
        navigate(viewModel, Screen.Entries(ListScreen.NOTAS))
        val rest = titleTop("Notas")
        val panel = navPane()

        navigatePaused(viewModel, Screen.Entries(ListScreen.TERMINADAS))

        assertEquals(2, titles().size)
        assertTrue("the incoming Terminadas list enters from above", titleTop("Terminadas") < rest - 1f)
        assertEquals("the sidebar does not move mid-slide", panel, navPane())
        runToIdle { assertEquals("the sidebar does not move", panel, navPane()) }
        assertEquals(listOf("Terminadas"), titles())
        assertEquals(panel, navPane())
    }

    /** A day view has no place in either form: going there and back fades the lists in place (ADR-231). */
    private fun aDayViewFadesInAndOutWithoutSliding() {
        val viewModel = launch()
        val rest = titleTop("Pendientes")
        val dayTitle = viewModel.dateLabel(d1)

        navigatePaused(viewModel, Screen.Day(d1))
        assertEquals("a cross-fade keeps both lists mid-change", 2, titles().size)
        assertEquals("the day fades in at its resting top", rest, titleTop(dayTitle), 0.5f)
        assertEquals("Pendientes fades out in place", rest, titleTop("Pendientes"), 0.5f)
        runToIdle()
        assertEquals(listOf(dayTitle), titles())

        navigatePaused(viewModel, Screen.Home)
        assertEquals(2, titles().size)
        assertEquals("Pendientes fades back in at its resting top", rest, titleTop("Pendientes"), 0.5f)
        assertEquals(rest, titleTop(dayTitle), 0.5f)
        runToIdle()
        assertEquals(listOf("Pendientes"), titles())
    }

    @Test
    fun onOnePaneADayViewFadesInAndOutWithoutSliding() = aDayViewFadesInAndOutWithoutSliding()

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun onTwoPanesADayViewFadesInAndOutWithoutSliding() = aDayViewFadesInAndOutWithoutSliding()

    /** The settings are not a section: they come out of their control and go back, and nothing slides (NAV-08, spec 18 §3.4). */
    private fun theSettingsOpenAndCloseWithoutSliding() {
        val viewModel = launch()
        val rest = titleTop("Pendientes")
        navigate(viewModel, Screen.Settings)
        val settingsRest = settingsTop()
        val settingsRestWidth = settingsWidth()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        assertEquals(listOf("Pendientes"), titles())

        navigatePaused(viewModel, Screen.Settings)
        // They grow out of the Configuración circle, which is at the very top on one pane (ADR-250 (b)), so it is their
        // width, not their top, that shows them on their way.
        assertTrue("the settings are on their way to their full size", settingsWidth() < settingsRestWidth - 1f)
        assertEquals("what is under them is not read", emptyList<String>(), titles())
        runToIdle()
        assertEquals(settingsRest, settingsTop(), 0.5f)
        assertEquals(emptyList<String>(), titles())

        pausedChange { rule.activity.onBackPressedDispatcher.onBackPressed() }
        assertEquals("the list is at its resting top", rest, titleTop("Pendientes"), 0.5f)
        assertEquals("the settings are still there", 1, settingsShown())
        runToIdle { assertEquals("the list does not move", rest, titleTop("Pendientes"), 0.5f) }
        assertEquals(0, settingsShown())
        assertEquals(listOf("Pendientes"), titles())
    }

    @Test
    fun onOnePaneTheSettingsOpenAndCloseWithoutSliding() = theSettingsOpenAndCloseWithoutSliding()

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun onTwoPanesTheSettingsOpenAndCloseWithoutSliding() = theSettingsOpenAndCloseWithoutSliding()

    @Test
    fun tickingARowChangesTheRowsWithoutATransition() {
        val viewModel = launch()
        assertEquals(3, rule.onAllNodesWithContentDescription("Marcar como hecha").fetchSemanticsNodes().size)

        rule.mainClock.autoAdvance = false
        rule.onAllNodesWithContentDescription("Marcar como hecha")[0].performClick()
        repeat(60) {
            rule.mainClock.advanceTimeByFrame()
            assertEquals("a change inside the section never shows a second list", 1, titles().size)
            Thread.sleep(5)
        }
        rule.mainClock.autoAdvance = true
        rule.waitUntil(5_000) { rule.onAllNodesWithContentDescription("Marcar como hecha").fetchSemanticsNodes().size == 2 }
        assertEquals(listOf("Pendientes"), titles())
        assertEquals(Screen.Home, viewModel.screen.value)
    }

    @Test
    fun changingToAnEmptyCanceladasSlidesInItsEmptyState() {
        val viewModel = launch()
        navigatePaused(viewModel, Screen.Entries(ListScreen.CANCELADAS))
        assertEquals(2, titles().size)
        runToIdle()
        rule.waitUntil(5_000) { count("Aún no hay tareas canceladas") == 1 }
        assertEquals(listOf("Canceladas"), titles())
    }

    @Test
    fun changingToAOneRowNotasSlidesInThatRow() {
        val viewModel = launch()
        navigatePaused(viewModel, Screen.Entries(ListScreen.NOTAS))
        assertEquals(2, titles().size)
        runToIdle()
        assertEquals(listOf("Notas"), titles())
        rule.waitUntil(5_000) { count("una nota") == 1 && count("tarea 1") == 0 }
    }

    @Test
    fun changingToAScreenWhoseFilterMatchesNothingSlidesInTheFilterEmptyState() {
        val viewModel = launch(
            listOf("# 2026", "", dayHeading(d1), "- [ ] \$CASA: con tag", "- [x] hecha sin tag", ""),
        )
        navigate(viewModel, Screen.Entries(ListScreen.TERMINADAS))
        rule.runOnUiThread { viewModel.applyView(TagFilter(included = setOf("CASA")), grouped = false) }
        rule.waitUntil(5_000) { count(FILTER_EMPTY_TEXT) == 1 }
        navigate(viewModel, Screen.Home)
        rule.waitUntil(5_000) { count("con tag") == 1 }

        navigatePaused(viewModel, Screen.Entries(ListScreen.TERMINADAS))
        assertEquals(2, titles().size)
        runToIdle()
        assertEquals(listOf("Terminadas"), titles())
        rule.waitUntil(5_000) { count(FILTER_EMPTY_TEXT) == 1 }
        // "Quitar filtro" of the empty state itself (the chip row of the active filter carries another one).
        rule.onNodeWithTag(FILTER_EMPTY_CLEAR_TAG).assertExists()
    }

    @Test
    fun changingSectionWhileTheFileReloadsSlidesThePreviousRowsAndKeepsTheBarInTheFrame() {
        // The repository publishes Loading only before its first read, so a Loading that follows a Loaded cannot be staged
        // through it (ListScreensTest.theLoadingIndicatorShowsOverThePreviousRows): the screen the root renders in that case
        // is composed directly with the previous projection, and the section is changed under it.
        val viewModel = AppViewModel(container(journal))
        val previous = Projections.pendientes(modelOf(journal.joinToString("\n", postfix = "\n")), ListOptions(today = LocalDate.now()))
        var screen by mutableStateOf<Screen.Listing>(Screen.Home)
        rule.setContent { EntriesScreen(viewModel, screen, previous, recentDone = null, menuOpen = false, loading = true) }
        rule.waitForIdle()
        val rest = titleTop("Pendientes")
        val bar = rule.onNodeWithContentDescription("Cargando").fetchSemanticsNode().boundsInRoot
        val barInTheList = hasContentDescription("Cargando") and hasAnyAncestor(hasTestTag(SHELL_LIST_TAG))

        pausedChange { screen = Screen.Entries(ListScreen.NOTAS) }

        assertEquals(2, titles().size)
        assertTrue(titleTop("Notas") > rest + 1f)
        assertEquals("one loading bar, not one per list", 1, rule.onAllNodesWithContentDescription("Cargando").fetchSemanticsNodes().size)
        assertEquals("the bar is in the frame, not in the sliding list", 0, rule.onAllNodes(barInTheList).fetchSemanticsNodes().size)
        assertEquals("the bar does not slide", bar, rule.onNodeWithContentDescription("Cargando").fetchSemanticsNode().boundsInRoot)
        runToIdle()

        assertEquals(listOf("Notas"), titles())
        assertEquals("the previous rows stay under the new title", 1, count("tarea 1"))
        assertEquals(bar, rule.onNodeWithContentDescription("Cargando").fetchSemanticsNode().boundsInRoot)
        assertEquals("no state card slid in", 0, rule.onAllNodesWithTag(STATE_CARD_TAG).fetchSemanticsNodes().size)
    }

    @Test
    fun rowsThatArriveForTheIncomingSectionMidSlideDoNotCutTheSlide() {
        // The rows of a new section are projected off the main thread, so they reach the frame a few frames after the
        // screen changed: the outgoing list must keep sliding out with its own rows (RESEARCH Pitfall 2).
        val viewModel = AppViewModel(container(journal))
        val model = modelOf(journal.joinToString("\n", postfix = "\n"))
        val pendientes = Projections.pendientes(model, ListOptions(today = LocalDate.now()))
        var screen by mutableStateOf<Screen.Listing>(Screen.Home)
        var rows by mutableStateOf(pendientes)
        rule.setContent { EntriesScreen(viewModel, screen, rows, recentDone = null, menuOpen = false) }
        rule.waitForIdle()

        pausedChange(millis = 48) { screen = Screen.Entries(ListScreen.NOTAS) }
        assertEquals(2, titles().size)
        pausedChange(millis = 48) { rows = Projections.forScreen(ListScreen.NOTAS, model, ListOptions(today = LocalDate.now())) }

        assertEquals("the slide goes on after the new rows arrive", 2, titles().size)
        assertEquals("the outgoing list keeps its own rows", 1, count("tarea 1"))
        runToIdle()
        assertEquals(listOf("Notas"), titles())
        assertEquals(0, count("tarea 1"))
        assertEquals(1, count("una nota"))
    }

    @Test
    fun theControlsHiddenByAScrollAreShownAgainOnASectionChange() {
        // Both lists scroll, so only show() can bring the "+" back (a list that cannot scroll always shows it).
        val many = (1..30).flatMap { listOf("- [ ] tarea $it", "- nota $it") }
        val viewModel = launch(listOf("# 2026", "", dayHeading(d1)) + many + "")
        rule.onNodeWithTag(SHELL_LIST_TAG).performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(0f, -20f), delayMillis = 16) }
        }
        rule.waitForIdle()
        assertEquals("scrolling down hid the +", 0, plusCount())

        navigatePaused(viewModel, Screen.Entries(ListScreen.NOTAS), millis = 32)
        assertEquals("the + comes back at once", 1, plusCount())
        runToIdle()
        rule.onNodeWithContentDescription("Agregar").assertExists()
        assertEquals(listOf("Notas"), titles())
    }
}
