package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.cancel
import androidx.compose.ui.test.center
import androidx.compose.ui.test.down
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.moveBy
import androidx.compose.ui.test.onAllNodesWithContentDescription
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
import dev.tonatiuham.dotmark.ui.filter.FILTER_APPLY_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.SCREENS_MENU_ENTRY_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.ritual.RITUAL_CARD_TAG
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_SCREEN_TAG
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
 * LAY-01..03, VIEW-01/02 and NOTE-01 under Robolectric: the closed-fold shell, the screens menu, back, and the
 * hide-on-scroll of the controls. Since 05.1-07 the one-pane frame has the two glass circles Configuración and Filtros
 * (spec 17 §3.2, D12, ADR-231, ADR-232) and the rail keeps only "Pantallas" until the capsule replaces it. The default
 * Robolectric window is 320 x 470 dp with no system-bar insets, so `listTop` is 0 and the circles are in the TOP band
 * (`controlsPlacement`): 470 >= 0 + 168 + 292.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ShellLayoutTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private lateinit var file: File

    private fun launch(rows: Int = 3): AppViewModel {
        file = folder.newFile("bujo.md")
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

    private fun top(description: String): Float = bounds(description).top

    private fun bounds(description: String): Rect =
        rule.onNodeWithContentDescription(description).fetchSemanticsNode().boundsInRoot

    private fun descriptionCount(description: String): Int =
        rule.onAllNodesWithContentDescription(description).fetchSemanticsNodes().size

    private fun window(): Rect = rule.onRoot().fetchSemanticsNode().boundsInRoot

    private fun dp(value: Float): Float = with(rule.density) { value.dp.toPx() }

    /** The two circles of the one-pane frame, top to bottom (spec 17 §3.2). */
    private val circles = listOf("Configuración", "Filtros")

    /** The rail keeps only "Pantallas" until the capsule of 05.1-08; the "+" stays below it. */
    private val bottomStack = listOf("Pantallas", "Agregar")

    /**
     * The bottom of the screen title's text. The title node's bounds are those of the text, inside the `space.md` padding of
     * the title block; the circles start at `listTop + 52 dp`, the block's height at font scale 1.0 on the device (UI-SPEC
     * P-3). Robolectric's font metrics make the text taller than the 28 sp line, so the tests check that the circles start
     * at that fixed value and never cover the title text, not that they touch it.
     */
    private fun titleBottom(): Float = title().fetchSemanticsNode().boundsInRoot.bottom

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
    fun opensOnPendientesWithTheCirclesUnderTheTitleAndPantallasAboveTheAddButton() {
        launch()
        title().assertTextEquals("Pendientes")
        (circles + bottomStack).forEach { rule.onNodeWithContentDescription(it).assertIsDisplayed() }
        val tops = (circles + bottomStack).map(::top)
        assertEquals("Configuración, Filtros, then Pantallas and the + below it", tops.sorted(), tops)
        assertTrue("all four are at different heights", tops.toSet().size == 4)
    }

    @Test
    fun theListFillsTheWindowWithTheCirclesAtTheTopEndAndPantallasAndThePlusAtTheBottomEnd() {
        // Spec 14 section 3.1 and spec 17 §3.2: the list takes the whole window (no top or bottom bar); the circles sit at
        // the top end under the title and the rail and the "+" at the bottom end, the "+" below the rail.
        launch()
        val window = window()
        val list = rule.onNodeWithTag(SHELL_LIST_TAG).fetchSemanticsNode().boundsInRoot
        assertEquals("the list starts at the top of the window", window.top, list.top, 0.5f)
        assertEquals("the list ends at the bottom of the window", window.bottom, list.bottom, 0.5f)
        assertEquals("the list spans the window width", window.width, list.width, 0.5f)
        circles.forEach { description ->
            val bounds = bounds(description)
            assertTrue("$description is in the end half of the window", bounds.left >= window.center.x)
            assertTrue("$description is in the upper half of the window", bounds.bottom <= window.center.y)
        }
        bottomStack.forEach { description ->
            val bounds = bounds(description)
            assertTrue("$description is in the end half of the window", bounds.left >= window.center.x)
            assertTrue("$description is in the lower half of the window", bounds.top >= window.center.y)
        }
        val plus = bounds("Agregar")
        assertTrue("the + is the lowest control", plus.top >= bounds("Pantallas").bottom)
        // ADR-222 (d), ADR-230 R-6: the "+" keeps its 56 dp size and its 16 dp margins.
        assertEquals("the + is 56 dp wide", dp(56f), plus.width, 0.5f)
        assertEquals("the + is 56 dp tall", dp(56f), plus.height, 0.5f)
        assertEquals("the + is 16 dp from the end edge", window.right - dp(16f), plus.right, 0.5f)
        assertEquals("the + is 16 dp from the bottom edge", window.bottom - dp(16f), plus.bottom, 0.5f)
    }

    @Test
    fun theCirclesAre52dpTwelveDpApartEightDpFromTheEndEdgeAndStartAtTheTitlesBottom() {
        // Spec 17 §3.2, D12, UI-SPEC P-3: Configuración above Filtros, 52 x 52 dp each, 12 dp between them, 8 dp from the
        // thumb-side edge, the top circle's top edge at the bottom of the title block (listTop + 52 dp).
        launch()
        val window = window()
        val settings = bounds("Configuración")
        val filter = bounds("Filtros")
        listOf(settings, filter).forEach {
            assertEquals("a circle is 52 dp wide", dp(52f), it.width, 0.5f)
            assertEquals("a circle is 52 dp tall", dp(52f), it.height, 0.5f)
            assertEquals("a circle is 8 dp from the end edge", window.right - dp(8f), it.right, 0.5f)
        }
        assertEquals("12 dp between Configuración and Filtros", dp(12f), filter.top - settings.bottom, 0.5f)
        assertEquals("Configuración starts at the title block's bottom, listTop + 52 dp (no insets here)", dp(52f), settings.top, 0.5f)
        assertTrue("Configuración does not cover the title", settings.top >= titleBottom())
    }

    @Test
    fun theCirclesTheRailAndTheAddButtonShowOnAnEmptyList() {
        launch(rows = 0)
        title().assertTextEquals("Pendientes")
        (circles + bottomStack).forEach { rule.onNodeWithContentDescription(it).assertIsDisplayed() }
    }

    @Test
    fun tappingFiltrosOpensTheFilterSheetAndWritesNothing() {
        launch()
        val before = file.readBytes()
        rule.onNodeWithContentDescription("Filtros").performClick()
        rule.waitForIdle()
        assertEquals("the filter sheet is open", 1, rule.onAllNodesWithTag(FILTER_APPLY_TAG).fetchSemanticsNodes().size)
        assertArrayEquals("opening the filter writes nothing", before, file.readBytes())
    }

    @Test
    fun tappingConfiguracionShowsTheSettingsAndWritesNothing() {
        val viewModel = launch()
        val before = file.readBytes()
        rule.onNodeWithContentDescription("Configuración").performClick()
        rule.waitForIdle()
        assertEquals(Screen.Settings, viewModel.screen.value)
        assertEquals("the settings are shown", 1, rule.onAllNodesWithTag(SETTINGS_SCREEN_TAG).fetchSemanticsNodes().size)
        assertArrayEquals("opening the settings writes nothing", before, file.readBytes())
    }

    @Test
    fun pressingACircleScalesItToPressScaleControl() {
        // NAV-21, ADR-229: a held press settles the circle at press.scale.control 0.92 with spring.press.
        launch()
        rule.onNodeWithContentDescription("Filtros").performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(1_000)
        rule.waitForIdle()
        assertEquals("the pressed circle is 52 dp x 0.92", dp(52f) * 0.92f, bounds("Filtros").width, 0.5f)
        rule.onNodeWithContentDescription("Filtros").performTouchInput { cancel() }
        rule.waitForIdle()
        assertEquals("released, it is 52 dp again", dp(52f), bounds("Filtros").width, 0.5f)
    }

    @Test
    fun theCirclesAreAbsentInTheSettingsAndInTheRitual() {
        // Spec 17 §3.2: the settings and the ritual show no floating controls. The settings' own "Configuración" is its
        // title text, not a control described "Configuración".
        launch()
        rule.onNodeWithContentDescription("Configuración").performClick()
        rule.waitForIdle()
        circles.forEach { assertEquals("no $it circle in the settings", 0, descriptionCount(it)) }
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        openMenu()
        rule.onNode(hasTestTag(SCREENS_MENU_ENTRY_TAG) and hasText("Ritual de migración")).performClick()
        rule.waitForIdle()
        circles.forEach { assertEquals("no $it circle in the ritual", 0, descriptionCount(it)) }
    }

    @Test
    @Config(qualifiers = "w933dp-h704dp")
    fun onTwoPanesThereAreNoCircles() {
        // Spec 17 §3.3: on two panes the sidebar is the form of these controls; its gear is the only "Configuración".
        launch()
        assertEquals("no Filtros circle on two panes", 0, descriptionCount("Filtros"))
        assertEquals("only the gear is Configuración", 1, descriptionCount("Configuración"))
        rule.onNode(hasContentDescription("Configuración") and hasAnyAncestor(hasTestTag(NAV_PANE_TAG))).assertExists()
    }

    @Test
    @Config(qualifiers = "w411dp-h440dp")
    fun inAShortWindowTheCirclesSitJustAboveTheBottomStackOnTheEightDpAxis() {
        // ADR-231: 440 dp is in the ABOVE_CAPSULE band (420 <= h < 460 with no insets). Top to bottom: Configuración,
        // Filtros, the rail, the "+"; 12 dp between the circles and 12 dp between Filtros and the top of the bottom stack.
        launch()
        val window = window()
        val settings = bounds("Configuración")
        val filter = bounds("Filtros")
        // The top of the bottom stack is the rail's glass, `space.sm` above its "Pantallas" button.
        val stackTop = bounds("Pantallas").top - dp(8f)
        assertEquals("Filtros ends 12 dp above the bottom stack", dp(12f), stackTop - filter.bottom, 0.5f)
        assertEquals("Configuración is 12 dp above Filtros", dp(12f), filter.top - settings.bottom, 0.5f)
        listOf(settings, filter).forEach {
            assertEquals("a circle is 52 dp", dp(52f), it.width, 0.5f)
            assertEquals("a circle is on the 8 dp axis", window.right - dp(8f), it.right, 0.5f)
        }
        assertTrue("the circles are below the title block", settings.top >= dp(52f) && settings.top >= titleBottom())
        val plus = bounds("Agregar")
        assertEquals("the + keeps its 16 dp margin", window.right - dp(16f), plus.right, 0.5f)
        assertEquals("the + keeps its 16 dp bottom margin", window.bottom - dp(16f), plus.bottom, 0.5f)
    }

    @Test
    @Config(qualifiers = "w411dp-h440dp")
    fun inAShortWindowTheCirclesHideAndReturnWithTheBottomStack() {
        launch(rows = 60)
        dragHeld(dy = -40f)
        (circles + bottomStack).forEach { rule.onNodeWithContentDescription(it).assertDoesNotExist() }
        release()
        (circles + bottomStack).forEach { rule.onNodeWithContentDescription(it).assertIsDisplayed() }
    }

    @Test
    @Config(qualifiers = "w411dp-h400dp")
    fun inAWindowTooShortForTheStackedColumnTheCirclesHideAndTheRailAndThePlusStay() {
        // ADR-232: below the stacked column's height (420 dp here) only the bottom stack shows.
        launch()
        circles.forEach { assertEquals("no $it circle", 0, descriptionCount(it)) }
        bottomStack.forEach { rule.onNodeWithContentDescription(it).assertIsDisplayed() }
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
    fun scrollingDownHidesTheCirclesTheRailAndThePlusAndTheScrollStoppingRevealsThem() {
        launch(rows = 60)
        // Content moves up while the finger moves up: the user scrolls down. The circles slide off the top edge and the
        // bottom stack off the bottom edge (spec 17 §3.4, UI-SPEC P-17).
        dragHeld(dy = -40f)
        (circles + bottomStack).forEach { rule.onNodeWithContentDescription(it).assertDoesNotExist() }
        // ADR-091: they come back when the scroll stops.
        release()
        (circles + bottomStack).forEach { rule.onNodeWithContentDescription(it).assertIsDisplayed() }
    }

    @Test
    fun scrollingBackUpRevealsThemWhileTheFingerIsStillDown() {
        launch(rows = 60)
        dragHeld(dy = -40f)
        rule.onNodeWithContentDescription("Agregar").assertDoesNotExist()
        circles.forEach { rule.onNodeWithContentDescription(it).assertDoesNotExist() }
        rule.onNodeWithTag(SHELL_LIST_TAG).performTouchInput { repeat(10) { moveBy(Offset(0f, 40f), delayMillis = 16) } }
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Agregar").assertIsDisplayed()
        circles.forEach { rule.onNodeWithContentDescription(it).assertIsDisplayed() }
        release()
    }

    @Test
    fun aListThatFitsTheViewportKeepsTheCirclesTheRailAndThePlusVisible() {
        // The list's bottom padding clears the rail stack, so on the small Robolectric screen only one row still fits.
        launch(rows = 1)
        dragHeld(dy = -40f)
        (circles + bottomStack).forEach { rule.onNodeWithContentDescription(it).assertIsDisplayed() }
        release()
        (circles + bottomStack).forEach { rule.onNodeWithContentDescription(it).assertIsDisplayed() }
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
