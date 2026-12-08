package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.ui.filter.FILTER_APPLY_TAG
import dev.tonatiuham.dotmark.ui.layout.CONTENT_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_SCREEN_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.SCREENS_MENU_ENTRY_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.layout.ThumbSide
import dev.tonatiuham.dotmark.ui.layout.filterOrigin
import dev.tonatiuham.dotmark.ui.layout.opposite
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_SCREEN_TAG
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

private const val INNER_SCREEN = "w933dp-h704dp"

/**
 * LAY-04 under Robolectric: on a window of at least 600 x 600 dp (the inner screen, 932.6 x 704.0 dp, ADR-195) a loaded file
 * shows the navigation pane at 1/3 and the content pane at 2/3, a tap in the panel shows that screen without writing, the
 * rail sits at the bottom start of the panel and the "+" at the bottom end of the content pane (C-04, ADR-211), and the states without a file keep the one-pane card
 * (Q6). The default Robolectric window is narrow, so every Phase 4 test keeps its one-pane layout (assumption A2).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TwoPaneLayoutTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 2)

    private fun journal(rows: Int = 3): ByteArray =
        (listOf("# 2026", "", dayHeading(LocalDate.of(2026, 12, 1))) + (1..rows).map { "- [ ] tarea $it" })
            .joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)

    /** Composes the app over a file with [bytes] (no active file when null) and waits until [ready] holds. */
    private fun launch(bytes: ByteArray?, ready: () -> Boolean): Pair<AppViewModel, File?> {
        val file = bytes?.let { folder.newFile("bujo.md").also { f -> f.writeBytes(it) } }
        val preferences = InMemoryPreferencesStore()
        val repository = testRepository(prefs = preferences, watcher = FakeFileWatcher())
        if (file != null) runBlocking { repository.setActiveFile(file.absolutePath) }
        val container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { today })
        val viewModel = AppViewModel(container)
        rule.setContent { AppRoot(viewModel) }
        rule.waitUntil(5_000, ready)
        return viewModel to file
    }

    private fun titleShown() = rule.onAllNodesWithTag(SHELL_TITLE_TAG).fetchSemanticsNodes().isNotEmpty()

    private fun count(tag: String) = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    private fun bounds(tag: String) = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun rootWidth() = rule.onRoot().fetchSemanticsNode().boundsInRoot.width

    private fun onePx() = with(rule.density) { 1.dp.toPx() }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun anUnfoldedWindowShowsTheNavigationPaneAtOneThirdAndTheContentAtTwoThirds() {
        launch(journal()) { titleShown() }
        val root = rootWidth()
        assertEquals("the navigation pane is 1/3 of the window", root / 3f, bounds(NAV_PANE_TAG).width, onePx())
        assertEquals("the content pane is 2/3 of the window", root * 2f / 3f, bounds(CONTENT_PANE_TAG).width, onePx())
        assertTrue("the navigation pane is on the left", bounds(NAV_PANE_TAG).right <= bounds(CONTENT_PANE_TAG).left + onePx())
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun tappingAScreenInThePanelShowsItInTheContentPaneAndSelectsItWithoutWriting() {
        val (_, file) = launch(journal()) { titleShown() }
        val before = file!!.readBytes()
        rule.onNodeWithTag(NAV_SCREEN_TAG_PREFIX + ListScreen.PENDIENTES.name).assertIsSelected()

        rule.onNodeWithTag(NAV_SCREEN_TAG_PREFIX + ListScreen.TERMINADAS.name).performClick()
        rule.waitForIdle()

        rule.onNodeWithTag(SHELL_TITLE_TAG).assertTextEquals("Terminadas")
        val content = bounds(CONTENT_PANE_TAG)
        val title = bounds(SHELL_TITLE_TAG)
        assertTrue("the title is inside the content pane", title.left >= content.left && title.right <= content.right + onePx())
        rule.onNodeWithTag(NAV_SCREEN_TAG_PREFIX + ListScreen.TERMINADAS.name).assertIsSelected()
        assertArrayEquals("a panel tap writes nothing", before, file.readBytes())
    }

    private val railDescriptions = listOf("Pantallas", "Filtrar", "Configuración")

    private fun descriptionBounds(description: String) = rule.onNodeWithContentDescription(description).fetchSemanticsNode().boundsInRoot

    private fun descriptionCount(description: String) = rule.onAllNodesWithContentDescription(description).fetchSemanticsNodes().size

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun inTwoPanesTheRailIsAtTheBottomStartOfThePanelAndOnlyThePlusIsInTheContentPane() {
        launch(journal()) { titleShown() }
        val nav = bounds(NAV_PANE_TAG)
        val content = bounds(CONTENT_PANE_TAG)
        railDescriptions.forEach { description ->
            val b = descriptionBounds(description)
            assertTrue("$description is inside the navigation pane", b.left >= nav.left && b.right <= nav.right + onePx())
            assertTrue("$description is at the start of the navigation pane", b.left < nav.center.x)
            assertTrue("$description is at the bottom of the navigation pane", b.top >= nav.center.y)
            assertTrue("$description is not inside the content pane", b.right <= content.left + onePx())
        }
        val plus = descriptionBounds("Agregar")
        assertTrue("+ is inside the content pane", plus.left >= content.left && plus.right <= content.right + onePx())
        assertTrue("+ is at the bottom end of the content pane", plus.left >= content.center.x && plus.top >= content.center.y)
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun pantallasInThePanelOpensTheScreensMenu() {
        launch(journal()) { titleShown() }
        rule.onNodeWithContentDescription("Pantallas").performClick()
        rule.waitForIdle()
        assertEquals("the screens menu opens with its six entries", 6, count(SCREENS_MENU_ENTRY_TAG))
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun rightHandedInnerScreenMenuIs320dpAndOpensFromTheRailsCornerOverThePanel() {
        launch(journal()) { titleShown() }
        val root = rule.onRoot().fetchSemanticsNode().boundsInRoot
        val nav = bounds(NAV_PANE_TAG)
        val content = bounds(CONTENT_PANE_TAG)
        rule.onNodeWithContentDescription("Pantallas").performClick()
        rule.waitForIdle()
        val first = rule.onAllNodesWithTag(SCREENS_MENU_ENTRY_TAG)[0].fetchSemanticsNode().boundsInRoot
        val edgeToEntry = with(rule.density) { (16 + 24).dp.toPx() }
        assertEquals("the menu starts at the window's start padding", root.left + edgeToEntry, first.left, onePx())
        assertEquals("the panel is capped at 320 dp", with(rule.density) { (320 - 2 * 24).dp.toPx() }, first.width, onePx())
        assertTrue("the menu is over the navigation pane", first.left >= nav.left && first.left < nav.right)
        assertTrue("the menu reaches the edge of the content pane", first.right > content.left)
    }

    @Test
    fun theFilterSheetGrowsFromTheContentPanesCornerNearestTheRail() {
        assertEquals("right-handed: the rail is at the start, so the bottom start corner", 0f, ThumbSide.End.filterOrigin(railInPanel = true).pivotFractionX, 0f)
        assertEquals("left-handed: the rail is at the end, so the bottom end corner", 1f, ThumbSide.Start.filterOrigin(railInPanel = true).pivotFractionX, 0f)
        assertEquals("both corners are at the bottom", 1f, ThumbSide.Start.filterOrigin(railInPanel = true).pivotFractionY, 0f)
        assertEquals("one pane: the rail is by the +", 1f, ThumbSide.End.filterOrigin(railInPanel = false).pivotFractionX, 0f)
        assertEquals("one pane left-handed", 0f, ThumbSide.Start.filterOrigin(railInPanel = false).pivotFractionX, 0f)
    }

    @Test
    fun theOppositeSideIsTheOtherOne() {
        assertEquals(ThumbSide.Start, ThumbSide.End.opposite())
        assertEquals(ThumbSide.End, ThumbSide.Start.opposite())
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun filtrarInThePanelOpensTheFilterSheet() {
        launch(journal()) { titleShown() }
        rule.onNodeWithContentDescription("Filtrar").performClick()
        rule.waitUntil(5_000) { count(FILTER_APPLY_TAG) > 0 }
        assertEquals("the filter sheet is open", 1, count(FILTER_APPLY_TAG))
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun configuracionInThePanelShowsTheSettingsInTheContentPaneAndHidesThePanelRail() {
        launch(journal()) { titleShown() }
        rule.onNodeWithContentDescription("Configuración").performClick()
        rule.waitUntil(5_000) { count(SETTINGS_SCREEN_TAG) > 0 }
        val content = bounds(CONTENT_PANE_TAG)
        val settings = bounds(SETTINGS_SCREEN_TAG)
        assertTrue("the settings are in the content pane", settings.left >= content.left - onePx() && settings.right <= content.right + onePx())
        railDescriptions.forEach { assertEquals("$it is not drawn in the settings", 0, descriptionCount(it)) }
        assertEquals("the panel is still shown", 1, count(NAV_PANE_TAG))
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun withoutAFileThereIsNoPanelAndTheStateCardFillsTheWindow() {
        val (viewModel, _) = launch(null) { true }
        rule.waitUntil(5_000) { viewModel.repositoryState.value == RepositoryState.NoFile }
        rule.waitForIdle()
        assertEquals("no navigation pane", 0, count(NAV_PANE_TAG))
        assertEquals("the content fills the window width", rootWidth(), bounds(CONTENT_PANE_TAG).width, onePx())
    }

    @Test
    fun theDefaultNarrowWindowKeepsTheOnePaneLayout() {
        launch(journal()) { titleShown() }
        assertEquals("no navigation pane on a narrow window", 0, count(NAV_PANE_TAG))
        assertEquals(rootWidth(), bounds(CONTENT_PANE_TAG).width, onePx())
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun aReadOnlyFileShowsThePanelAndItsRitualRowDoesNothing() {
        // "café" in ISO-8859-1: the byte 0xE9 is not valid UTF-8 (ADR-148).
        val bytes = ("# 2026\n\n" + dayHeading(LocalDate.of(2026, 12, 1)) + "\n- [ ] caf").toByteArray(Charsets.UTF_8) +
            byteArrayOf(0xE9.toByte(), '\n'.code.toByte())
        val (viewModel, file) = launch(bytes) { titleShown() }
        assertTrue(viewModel.repositoryState.value is RepositoryState.ReadOnly)
        assertEquals("the panel is shown in read-only", 1, count(NAV_PANE_TAG))

        rule.onNodeWithTag(NAV_SCREEN_TAG_PREFIX + "RITUAL").performClick()
        rule.waitForIdle()

        assertEquals("the screen is unchanged", Screen.Home, viewModel.screen.value)
        rule.onNodeWithTag(SHELL_TITLE_TAG).assertTextEquals("Pendientes")
        assertArrayEquals("nothing was written", bytes, file!!.readBytes())
    }
}
