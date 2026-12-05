package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.center
import androidx.compose.ui.test.down
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.moveBy
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.up
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.ui.layout.SCREENS_MENU_ENTRY_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * LAY-01..03, VIEW-01/02 and NOTE-01 under Robolectric: the closed-fold shell, the screens menu, back, and the
 * hide-on-scroll of the rail and "+".
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ShellLayoutTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private fun launch(rows: Int = 3): AppViewModel {
        val file = folder.newFile("bujo.md")
        val lines = listOf("# 2026", "", dayHeading(LocalDate.of(2026, 12, 1))) + (1..rows).map { "- [ ] tarea $it" }
        file.writeBytes(lines.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8))
        val preferences = InMemoryPreferencesStore()
        val repository = testRepository(prefs = preferences, watcher = FakeFileWatcher())
        runBlocking { repository.setActiveFile(file.absolutePath) }
        val container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { LocalDate.of(2026, 12, 2) })
        val viewModel = AppViewModel(container)
        rule.setContent { AppRoot(viewModel) }
        rule.waitUntil(5_000) { rule.onAllNodesWithTag(SHELL_TITLE_TAG).fetchSemanticsNodes().isNotEmpty() }
        return viewModel
    }

    private fun title(): SemanticsNodeInteraction = rule.onNodeWithTag(SHELL_TITLE_TAG)

    private fun menuEntries() = rule.onAllNodesWithTag(SCREENS_MENU_ENTRY_TAG)

    private fun openMenu() {
        rule.onNodeWithContentDescription("Pantallas").performClick()
        rule.waitForIdle()
    }

    private fun top(description: String): Float =
        rule.onNodeWithContentDescription(description).fetchSemanticsNode().boundsInRoot.top

    /** Finger down on the list, then [steps] drags of [dy] px each; the finger stays down. */
    private fun dragHeld(dy: Float, steps: Int = 10) {
        rule.onNodeWithTag(SHELL_LIST_TAG).performTouchInput {
            down(center)
            repeat(steps) { moveBy(Offset(0f, dy), delayMillis = 16) }
        }
        rule.waitForIdle()
    }

    private fun release() {
        rule.onNodeWithTag(SHELL_LIST_TAG).performTouchInput { up() }
        rule.waitForIdle()
    }

    @Test
    fun opensOnPendientesWithTheRailAboveTheAddButtonInOrder() {
        launch()
        title().assertTextEquals("Pendientes")
        listOf("Pantallas", "Filtrar", "Configuración", "Agregar").forEach {
            rule.onNodeWithContentDescription(it).assertIsDisplayed()
        }
        val tops = listOf("Pantallas", "Filtrar", "Configuración", "Agregar").map(::top)
        assertEquals("rail top to bottom, then the + below it", tops.sorted(), tops)
        assertTrue("all four are at different heights", tops.toSet().size == 4)
    }

    @Test
    fun theListFillsTheWindowAndTheRailAndThePlusSitAtTheBottomEnd() {
        // Spec 14 section 3.1: the list takes the whole window (no top or bottom bar), and the "+" and the rail sit at the
        // bottom end, the "+" below the rail.
        launch()
        val window = rule.onRoot().fetchSemanticsNode().boundsInRoot
        val list = rule.onNodeWithTag(SHELL_LIST_TAG).fetchSemanticsNode().boundsInRoot
        assertEquals("the list starts at the top of the window", window.top, list.top, 0.5f)
        assertEquals("the list ends at the bottom of the window", window.bottom, list.bottom, 0.5f)
        assertEquals("the list spans the window width", window.width, list.width, 0.5f)
        listOf("Pantallas", "Filtrar", "Configuración", "Agregar").forEach { description ->
            val bounds = rule.onNodeWithContentDescription(description).fetchSemanticsNode().boundsInRoot
            assertTrue("$description is in the end half of the window", bounds.left >= window.center.x)
            assertTrue("$description is in the lower half of the window", bounds.top >= window.center.y)
        }
        val plus = rule.onNodeWithContentDescription("Agregar").fetchSemanticsNode().boundsInRoot
        assertTrue("the + is the lowest control", plus.bottom >= top("Configuración"))
    }

    @Test
    fun theRailAndTheAddButtonShowOnAnEmptyList() {
        launch(rows = 0)
        title().assertTextEquals("Pendientes")
        listOf("Pantallas", "Filtrar", "Configuración", "Agregar").forEach {
            rule.onNodeWithContentDescription(it).assertIsDisplayed()
        }
    }

    @Test
    fun theMenuListsTheFiveScreensAndTheRitualAndChoosingOneClosesItAndShowsThatScreen() {
        launch()
        openMenu()
        menuEntries().assertCountEquals(6)
        rule.onNode(hasTestTag(SCREENS_MENU_ENTRY_TAG) and hasText("Terminadas")).performClick()
        rule.waitForIdle()
        menuEntries().assertCountEquals(0)
        title().assertTextEquals("Terminadas")
    }

    @Test
    fun everyMenuEntryIsAtLeast48dpTall() {
        launch()
        openMenu()
        val entries = menuEntries()
        entries.assertCountEquals(6)
        (0 until 6).forEach { entries[it].assertHeightIsAtLeast(48.dp) }
    }

    @Test
    fun backClosesTheMenuFirstAndThenReturnsToPendientes() {
        launch()
        openMenu()
        menuEntries().assertCountEquals(6)

        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        menuEntries().assertCountEquals(0)
        title().assertTextEquals("Pendientes")

        openMenu()
        rule.onNode(hasTestTag(SCREENS_MENU_ENTRY_TAG) and hasText("Terminadas")).performClick()
        rule.waitForIdle()
        title().assertTextEquals("Terminadas")

        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        title().assertTextEquals("Pendientes")
    }

    @Test
    fun backAtPendientesWithTheMenuClosedIsNotConsumed() {
        val viewModel = launch()
        assertFalse(viewModel.onBack())
        assertEquals(Screen.Home, viewModel.screen.value)
    }

    @Test
    fun theScreenAndTheMenuLiveInTheViewModel() {
        val viewModel = launch()
        viewModel.openMenu()
        assertTrue(viewModel.menuOpen.value)
        viewModel.navigate(Screen.Entries(ListScreen.NOTAS))
        assertFalse(viewModel.menuOpen.value)
        assertEquals(Screen.Entries(ListScreen.NOTAS), viewModel.screen.value)
        assertTrue(viewModel.onBack())
        assertEquals(Screen.Home, viewModel.screen.value)
    }

    @Test
    fun scrollingDownHidesTheRailAndThePlusAndTheScrollStoppingRevealsThem() {
        launch(rows = 60)
        // Content moves up while the finger moves up: the user scrolls down.
        dragHeld(dy = -40f)
        rule.onNodeWithContentDescription("Agregar").assertDoesNotExist()
        rule.onNodeWithContentDescription("Pantallas").assertDoesNotExist()
        // ADR-091: they come back when the scroll stops.
        release()
        rule.onNodeWithContentDescription("Agregar").assertIsDisplayed()
        rule.onNodeWithContentDescription("Pantallas").assertIsDisplayed()
    }

    @Test
    fun scrollingBackUpRevealsThemWhileTheFingerIsStillDown() {
        launch(rows = 60)
        dragHeld(dy = -40f)
        rule.onNodeWithContentDescription("Agregar").assertDoesNotExist()
        rule.onNodeWithTag(SHELL_LIST_TAG).performTouchInput { repeat(10) { moveBy(Offset(0f, 40f), delayMillis = 16) } }
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Agregar").assertIsDisplayed()
        release()
    }

    @Test
    fun aListThatFitsTheViewportKeepsTheRailAndThePlusVisible() {
        // The list's bottom padding clears the rail stack, so on the small Robolectric screen only one row still fits.
        launch(rows = 1)
        dragHeld(dy = -40f)
        rule.onNodeWithContentDescription("Agregar").assertIsDisplayed()
        rule.onNodeWithContentDescription("Pantallas").assertIsDisplayed()
        release()
        rule.onNodeWithContentDescription("Agregar").assertIsDisplayed()
    }

    @Test
    fun theLastRowEndsAboveTheRailAndThePlusSoNeitherCoversIt() {
        // Spec 14 section 4 and UI-SPEC Spacing: the bottom padding clears the "+" AND the rail stacked above it.
        launch(rows = 60)
        // The title is item 0 and the 60 rows follow it, so index 60 is the last row.
        rule.onNodeWithTag(SHELL_LIST_TAG).performScrollToIndex(60)
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Pantallas").assertIsDisplayed()

        val lastRowBottom = rule.onNodeWithText("tarea 60").fetchSemanticsNode().boundsInRoot.bottom
        val railTop = top("Pantallas")

        assertTrue("last row bottom $lastRowBottom must not pass the rail top $railTop", lastRowBottom <= railTop)
    }
}
