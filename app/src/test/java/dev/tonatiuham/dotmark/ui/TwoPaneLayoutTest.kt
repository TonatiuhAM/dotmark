package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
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
import dev.tonatiuham.dotmark.ui.filter.APPLY_FILTER_LABEL
import dev.tonatiuham.dotmark.ui.filter.FILTER_APPLY_TAG
import dev.tonatiuham.dotmark.ui.layout.CONTENT_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_GEAR_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_HEADER_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_SCREEN_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_SIDEBAR_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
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
 * floating sidebar holds the gear and no rail or menu exists, the "+" sits at the bottom end of the content pane and the filter
 * sheet grows from its corner (spec 17 section 3.3, ADR-211), and the states without a file keep the one-pane card (Q6). The
 * default Robolectric window is narrow, so every Phase 4 test keeps its one-pane layout (assumption A2).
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

    /**
     * Composes the app over a file with [bytes] (no active file when null), with "Modo zurdo" [leftHanded] in the store, and
     * waits until [ready] holds for the app's ViewModel.
     */
    private fun launch(bytes: ByteArray?, leftHanded: Boolean = false, ready: (AppViewModel) -> Boolean): Pair<AppViewModel, File?> {
        val file = bytes?.let { folder.newFile("bujo.md").also { f -> f.writeBytes(it) } }
        val preferences = InMemoryPreferencesStore()
        val repository = testRepository(prefs = preferences, watcher = FakeFileWatcher())
        runBlocking {
            if (file != null) repository.setActiveFile(file.absolutePath)
            preferences.setLeftHanded(leftHanded)
        }
        val container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { today })
        val viewModel = AppViewModel(container)
        rule.setContent { AppRoot(viewModel) }
        rule.waitUntil(5_000) { ready(viewModel) }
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

    /** "Pantallas" of the old rail and the one-pane Filtros circle: neither is on two panes (spec 17 §3.1, §3.3); "Configuración" is the gear. */
    private val removedRailDescriptions = listOf("Pantallas", "Filtros")

    private fun descriptionBounds(description: String) = rule.onNodeWithContentDescription(description).fetchSemanticsNode().boundsInRoot

    private fun descriptionCount(description: String) = rule.onAllNodesWithContentDescription(description).fetchSemanticsNodes().size

    private fun hasPaneTitle(title: String) =
        SemanticsMatcher("has the pane title $title") { it.config.getOrNull(SemanticsProperties.PaneTitle) == title }

    private fun paneTitleCount(title: String) = rule.onAllNodes(hasPaneTitle(title)).fetchSemanticsNodes().size

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun inTwoPanesTheSidebarFloatsWithItsGearAndOnlyThePlusIsInTheContentPane() {
        launch(journal()) { titleShown() }
        val sidebar = bounds(NAV_SIDEBAR_TAG)
        val content = bounds(CONTENT_PANE_TAG)
        removedRailDescriptions.forEach { assertEquals("no $it control anywhere on two panes", 0, descriptionCount(it)) }
        assertEquals("one Configuración control: the gear", 1, descriptionCount("Configuración"))
        rule.onNodeWithContentDescription("Configuración").assert(hasTestTag(NAV_GEAR_TAG))
        val gear = descriptionBounds("Configuración")
        assertTrue("the gear is inside the floating sidebar", gear.left >= sidebar.left && gear.right <= sidebar.right + onePx())
        assertTrue("and at its top", gear.top >= sidebar.top && gear.bottom < sidebar.center.y)
        assertTrue("the gear is not in the content pane", gear.right <= content.left + onePx())
        val plus = descriptionBounds("Agregar")
        assertTrue("+ is inside the content pane", plus.left >= content.left && plus.right <= content.right + onePx())
        assertTrue("+ is at the bottom end of the content pane", plus.left >= content.center.x && plus.top >= content.center.y)
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun thePantallasRowsChangeTheSectionAndNoMenuExistsOnTwoPanes() {
        val (viewModel, file) = launch(journal()) { titleShown() }
        val before = file!!.readBytes()
        assertEquals("no Pantallas button opens a menu on two panes", 0, descriptionCount("Pantallas"))

        rule.onNodeWithTag(NAV_SCREEN_TAG_PREFIX + ListScreen.NOTAS.name).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(SHELL_TITLE_TAG).assertTextEquals("Notas")
        rule.onNodeWithTag(NAV_SCREEN_TAG_PREFIX + ListScreen.NOTAS.name).assertIsSelected()

        // A menu state on two panes (spec 17 section 6) is closed at once and nothing is drawn for it.
        rule.runOnUiThread { viewModel.openMenu() }
        rule.waitUntil(5_000) { !viewModel.menuOpen.value }
        rule.waitForIdle()
        assertEquals("no menu pane is drawn", 0, paneTitleCount("Pantallas"))
        assertEquals("the section is unchanged", Screen.Entries(ListScreen.NOTAS), viewModel.screen.value)
        assertArrayEquals("a section change writes nothing", before, file.readBytes())
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun theGearOpensTheSettingsAndTheSidebarKeepsItsHeader() {
        launch(journal()) { titleShown() }
        rule.onNodeWithTag(NAV_GEAR_TAG).performClick()
        rule.waitUntil(5_000) { count(SETTINGS_SCREEN_TAG) > 0 }
        val content = bounds(CONTENT_PANE_TAG)
        val settings = bounds(SETTINGS_SCREEN_TAG)
        assertTrue("the settings are in the content pane", settings.left >= content.left - onePx() && settings.right <= content.right + onePx())
        removedRailDescriptions.forEach { assertEquals("$it is not drawn with the settings", 0, descriptionCount(it)) }
        assertEquals("the panel is still shown", 1, count(NAV_PANE_TAG))
        assertEquals("with its header", 1, count(NAV_HEADER_TAG))
        assertEquals("and its gear, the only Configuración control", 1, descriptionCount("Configuración"))
        assertEquals("no filter sheet was opened", 0, count(FILTER_APPLY_TAG))
    }

    /**
     * Opens the filter with the clock paused and returns its bounds on the first frame it is drawn and once it has settled.
     */
    private fun filterGrowth(viewModel: AppViewModel): Pair<Rect, Rect> {
        rule.mainClock.autoAdvance = false
        rule.runOnUiThread { viewModel.openFilter() }
        var frames = 0
        while (paneTitleCount(APPLY_FILTER_LABEL) == 0) {
            check(frames++ < 30) { "the filter never appeared" }
            rule.mainClock.advanceTimeByFrame()
        }
        val first = rule.onNode(hasPaneTitle(APPLY_FILTER_LABEL)).fetchSemanticsNode().boundsInRoot
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        val settled = rule.onNode(hasPaneTitle(APPLY_FILTER_LABEL)).fetchSemanticsNode().boundsInRoot
        return first to settled
    }

    /** On two panes there is no circle to grow from: it fades in with a short scale, where it stays (spec 18 section 3.5). */
    private fun assertFadesInItsPlace(growth: Pair<Rect, Rect>, layout: String) {
        val (first, settled) = growth
        assertTrue("$layout: it starts a little smaller ($first, $settled)", first.width < settled.width && first.width > settled.width * 0.9f)
        assertEquals("$layout: at its place", settled.center.x, first.center.x, 2 * onePx())
        assertEquals("$layout: at its place", settled.center.y, first.center.y, 2 * onePx())
    }

    /** On one pane it is the circle that grows (spec 18 section 3.4). */
    private fun assertGrowsFromTheCircle(circle: Rect, growth: Pair<Rect, Rect>, layout: String) {
        val (first, settled) = growth
        assertEquals("$layout: it starts on the circle", circle, first)
        assertTrue("$layout: and grows ($settled)", settled.width > circle.width && settled.height > circle.height)
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun theFilterFadesInOnTwoPanes() {
        val (viewModel, _) = launch(journal()) { titleShown() }
        assertFadesInItsPlace(filterGrowth(viewModel), "two panes, right-handed")
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun theFilterFadesInOnTwoPanesLeftHanded() {
        val (viewModel, _) = launch(journal(), leftHanded = true) { titleShown() && it.settings.value.leftHanded }
        assertFadesInItsPlace(filterGrowth(viewModel), "two panes, left-handed")
    }

    @Test
    fun theFilterGrowsFromItsCircleOnOnePane() {
        val (viewModel, _) = launch(journal()) { titleShown() }
        assertGrowsFromTheCircle(descriptionBounds("Filtros"), filterGrowth(viewModel), "one pane, right-handed")
    }

    @Test
    fun theFilterGrowsFromItsCircleOnOnePaneLeftHanded() {
        val (viewModel, _) = launch(journal(), leftHanded = true) { titleShown() && it.settings.value.leftHanded }
        assertGrowsFromTheCircle(descriptionBounds("Filtros"), filterGrowth(viewModel), "one pane, left-handed")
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
