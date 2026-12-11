package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.ui.filter.APPLY_FILTER_LABEL
import dev.tonatiuham.dotmark.ui.filter.INLINE_EXCLUDE_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.INLINE_INCLUDE_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.NAV_FILTERS_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_GEAR_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_SCREEN_ROWS_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_SCREEN_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_SIDEBAR_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_TAG_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.nav.MORE_ENTRY_TAG
import dev.tonatiuham.dotmark.ui.nav.PillVisible
import dev.tonatiuham.dotmark.ui.nav.SECTION_CAPSULE_TAG
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_SCREEN_TAG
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
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/** A window tall enough for the whole sidebar, the expanded inline filter included, to be composed at once (as InlineFilterTest). */
private const val TALL_INNER = "w933dp-h1600dp"

/** The inner screen of the Fold (932.6 x 704.0 dp, ADR-195). */
private const val INNER_SCREEN = "w933dp-h704dp"

/**
 * NAV-19 (spec 17 §4.5, ADR-180, UI-SPEC "Accessibility"): every navigation control of both forms and both hands has its
 * spoken name, a touch target of at least 48 x 48 dp (read from the semantics node's `touchBoundsInRoot`) and the right role;
 * the active segment or "Pantallas" row is the only one read as selected; "Más" carries the section inside it as its state;
 * the inline "Filtros" row says whether it is folded or unfolded; and nothing behind the popover or a sheet can be reached by
 * accessibility. The default Robolectric window (320 x 470 dp) is one pane; the inner-screen windows are two.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NavAccessibilityTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 2)

    private lateinit var file: File

    /** Two tags so the inline filter has chips to measure; synthetic text only. */
    private fun journal(): ByteArray =
        listOf(
            "# 2026", "",
            dayHeading(LocalDate.of(2026, 12, 1)), "- [ ] \$CASA: limpiar", "- [ ] \$TRABAJO: informe", "- [ ] suelta",
        ).joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)

    private fun launch(leftHanded: Boolean = false): AppViewModel {
        file = folder.newFile("bujo.md").also { it.writeBytes(journal()) }
        val preferences = InMemoryPreferencesStore()
        val repository = testRepository(prefs = preferences, watcher = FakeFileWatcher())
        runBlocking {
            repository.setActiveFile(file.absolutePath)
            preferences.setLeftHanded(leftHanded)
        }
        val viewModel = AppViewModel(AppContainer(repository, preferences, PermissionChecker { true }, Clock { today }))
        rule.setContent { AppRoot(viewModel) }
        rule.waitUntil(5_000) {
            rule.onAllNodesWithTag(SHELL_TITLE_TAG).fetchSemanticsNodes().isNotEmpty() && viewModel.settings.value.leftHanded == leftHanded
        }
        rule.waitForIdle()
        return viewModel
    }

    private fun dp(px: Float): Float = px / rule.density.density

    private fun role(node: SemanticsNode): Role? = node.config.getOrNull(SemanticsProperties.Role)

    private fun selected(node: SemanticsNode): Boolean? = node.config.getOrNull(SemanticsProperties.Selected)

    private fun state(node: SemanticsNode): String? = node.config.getOrNull(SemanticsProperties.StateDescription)

    private fun assertTarget(what: String, node: SemanticsNode, minWidthDp: Float = 48f) {
        val touch = node.touchBoundsInRoot
        assertTrue("$what: touch width ${dp(touch.width)} dp < $minWidthDp dp", dp(touch.width) >= minWidthDp - 0.5f)
        assertTrue("$what: touch height ${dp(touch.height)} dp < 48 dp", dp(touch.height) >= 47.5f)
    }

    private fun assertTallEnough(what: String, node: SemanticsNode) {
        assertTrue("$what: touch height ${dp(node.touchBoundsInRoot.height)} dp < 48 dp", dp(node.touchBoundsInRoot.height) >= 47.5f)
    }

    /** The one node read [description]; fails unless there is exactly one. */
    private fun only(description: String): SemanticsNode {
        val nodes = rule.onAllNodesWithContentDescription(description).fetchSemanticsNodes()
        assertEquals("one control read \"$description\"", 1, nodes.size)
        return nodes.single()
    }

    private val inCapsule = hasAnyAncestor(hasTestTag(SECTION_CAPSULE_TAG))

    private fun segment(name: String): SemanticsNodeInteraction = rule.onNode(hasContentDescription(name) and inCapsule)

    /** The capsule's segments, top to bottom (spec 17 §3.2). */
    private val segments = listOf("Pendientes", "Notas", "Terminadas", "Más")

    /** The one-pane controls of spec 17 §4.5 besides the segments. */
    private val circlesAndPlus = listOf("Configuración", "Filtros", "Agregar")

    /** The sidebar's six "Pantallas" rows, in their order (spec 17 §3.3). */
    private val pantallasTags =
        listOf(ListScreen.PENDIENTES, ListScreen.TERMINADAS, ListScreen.MIGRADAS, ListScreen.CANCELADAS, ListScreen.NOTAS)
            .map { NAV_SCREEN_TAG_PREFIX + it.name } + (NAV_SCREEN_TAG_PREFIX + "RITUAL")

    /**
     * What TalkBack reaches, read from the nodes Compose gives it: an ancestor with `hideFromAccessibility` does not hide a
     * node (review WR-01).
     */
    private val notHidden = rule.reachedByTalkBack()

    /** TalkBack reaches nothing that [matcher] matches, nor anything inside it. */
    private fun assertHidden(matcher: SemanticsMatcher) = rule.assertNotReachedByTalkBack(matcher or hasAnyAncestor(matcher))

    private fun hasPaneTitle(title: String) = SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, title)

    // ---- One pane: the capsule, the circles and the "+" ----

    private fun assertOnePaneControls(hand: String) {
        (segments + circlesAndPlus).forEach { assertTarget("$hand: $it", only(it)) }
        val nodes = segments.map { segment(it).fetchSemanticsNode() }
        nodes.zip(segments).forEach { (node, name) -> assertEquals("$hand: $name is a tab", Role.Tab, role(node)) }
        assertEquals("$hand: exactly one segment is selected", 1, nodes.count { selected(it) == true })
        assertEquals("$hand: the selected segment is the shown section", true, selected(segment("Pendientes").fetchSemanticsNode()))
        circlesAndPlus.forEach { assertEquals("$hand: $it is a button", Role.Button, role(only(it))) }
    }

    private fun assertFiltrosSaysTheFilterIsActive(viewModel: AppViewModel, hand: String) {
        assertFalse("$hand: no filter state before a filter", state(only("Filtros"))?.contains("Filtro activo") == true)
        rule.runOnUiThread { viewModel.applyView(TagFilter(included = setOf("CASA")), grouped = false) }
        rule.waitForIdle()
        assertEquals("$hand: with a filter active Filtros says so", "Filtro activo", state(only("Filtros")))
    }

    @Test
    fun onePaneRightHandedEveryControlIsNamedLargeEnoughAndOneSegmentIsSelected() {
        val viewModel = launch()
        assertOnePaneControls("right-handed")
        segment("Notas").performClick()
        rule.waitForIdle()
        assertEquals(Screen.Entries(ListScreen.NOTAS), viewModel.screen.value)
        val nodes = segments.map { segment(it).fetchSemanticsNode() }
        assertEquals("after a tap exactly one segment is selected", 1, nodes.count { selected(it) == true })
        assertEquals("and it is Notas", true, selected(segment("Notas").fetchSemanticsNode()))
        assertFiltrosSaysTheFilterIsActive(viewModel, "right-handed")
    }

    @Test
    fun onePaneLeftHandedEveryControlIsNamedLargeEnoughAndOneSegmentIsSelected() {
        val viewModel = launch(leftHanded = true)
        assertOnePaneControls("left-handed")
        assertFiltrosSaysTheFilterIsActive(viewModel, "left-handed")
    }

    @Test
    fun onePaneOnMigradasMasIsSelectedWithItsStateAndThePopoverRowsAreNamedButtons() {
        val viewModel = launch()
        rule.runOnUiThread { viewModel.navigate(Screen.Entries(ListScreen.MIGRADAS)) }
        rule.waitForIdle()
        val more = segment("Más").fetchSemanticsNode()
        assertEquals("Más is selected", true, selected(more))
        assertEquals("Más says the section inside it", "Migradas", state(more))
        assertEquals("no other segment is selected", 1, segments.count { selected(segment(it).fetchSemanticsNode()) == true })

        segment("Más").performClick()
        rule.waitForIdle()
        assertEquals("the popover has the pane title Más", 1, rule.onAllNodes(hasPaneTitle("Más")).fetchSemanticsNodes().size)
        val rows = rule.onAllNodesWithTag(MORE_ENTRY_TAG).fetchSemanticsNodes().sortedBy { it.boundsInRoot.top }
        assertEquals("three rows", 3, rows.size)
        val names = listOf("Migradas", "Canceladas", "Ritual de migración")
        rows.zip(names).forEach { (row, name) ->
            val texts = row.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
            assertEquals("the row is read $name", name, texts.firstOrNull())
            assertEquals("$name is a button", Role.Button, role(row))
            assertTarget("popover row $name", row)
        }
    }

    // ---- Two panes: the sidebar ----

    private fun assertSidebarControls(viewModel: AppViewModel, hand: String) {
        rule.waitUntil(5_000) { rule.onAllNodesWithTag(NAV_TAG_TAG_PREFIX + "TRABAJO").fetchSemanticsNodes().isNotEmpty() }
        val gear = rule.onNodeWithTag(NAV_GEAR_TAG).fetchSemanticsNode()
        assertEquals("$hand: the gear is read Configuración", listOf("Configuración"), gear.config.getOrNull(SemanticsProperties.ContentDescription))
        assertEquals("$hand: the gear is a button", Role.Button, role(gear))
        assertTarget("$hand: the gear", gear)
        assertEquals("$hand: the gear is the only Configuración control", 1, rule.onAllNodesWithContentDescription("Configuración").fetchSemanticsNodes().size)

        val rows = pantallasTags.map { rule.onNodeWithTag(it).fetchSemanticsNode() }
        rows.zip(pantallasTags).forEach { (row, tag) ->
            assertEquals("$hand: $tag is a tab", Role.Tab, role(row))
            assertTarget("$hand: $tag", row)
        }
        assertEquals("$hand: exactly one Pantallas row is selected", 1, rows.count { selected(it) == true })
        assertEquals("$hand: it is the shown section", true, selected(rows.first()))
        assertEquals(Screen.Home, viewModel.screen.value)

        val filtros = rule.onNodeWithTag(NAV_FILTERS_TAG)
        assertEquals("$hand: the Filtros row is a button", Role.Button, role(filtros.fetchSemanticsNode()))
        filtros.assert(hasText("Filtros"))
        assertTarget("$hand: the Filtros row", filtros.fetchSemanticsNode())
        assertEquals("$hand: folded", "Plegado", state(filtros.fetchSemanticsNode()))
        filtros.performClick()
        rule.waitForIdle()
        assertEquals("$hand: unfolded", "Desplegado", state(rule.onNodeWithTag(NAV_FILTERS_TAG).fetchSemanticsNode()))

        listOf("CASA", "TRABAJO").forEach { tag ->
            listOf(INLINE_INCLUDE_TAG_PREFIX, INLINE_EXCLUDE_TAG_PREFIX).forEach { prefix ->
                assertTallEnough("$hand: inline chip $prefix$tag", rule.onNodeWithTag(prefix + tag).fetchSemanticsNode())
            }
        }
        listOf("Y (todos)", "O (alguno)").forEach { label ->
            val node = rule.onNode(hasText(label) and hasAnyAncestor(hasTestTag(NAV_PANE_TAG))).fetchSemanticsNode()
            assertTallEnough("$hand: inline $label", node)
        }
    }

    @Test
    @Config(qualifiers = TALL_INNER)
    fun twoPanesRightHandedTheGearThePantallasRowsAndTheInlineFilterAreNamedLargeEnoughAndSelected() {
        val viewModel = launch()
        assertSidebarControls(viewModel, "right-handed")
    }

    @Test
    @Config(qualifiers = TALL_INNER)
    fun twoPanesLeftHandedTheGearThePantallasRowsAndTheInlineFilterAreNamedLargeEnoughAndSelected() {
        val viewModel = launch(leftHanded = true)
        assertSidebarControls(viewModel, "left-handed")
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun twoPanesOnTheSettingsNoPantallasRowIsSelectedAndThePillIsNotVisible() {
        launch()
        rule.onNodeWithTag(NAV_GEAR_TAG).performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag(SETTINGS_SCREEN_TAG).fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
        pantallasTags.forEach { tag ->
            assertEquals("$tag is not selected on the settings", false, selected(rule.onNodeWithTag(tag).fetchSemanticsNode()))
        }
        assertEquals(
            "the pill is not visible",
            false,
            rule.onNodeWithTag(NAV_SCREEN_ROWS_TAG).fetchSemanticsNode().config.getOrNull(PillVisible),
        )
    }

    // ---- Nothing behind an overlay is reachable ----

    private fun assertOnePaneBackgroundHidden(what: String) {
        assertHidden(hasTestTag(SHELL_LIST_TAG))
        assertHidden(hasTestTag(SECTION_CAPSULE_TAG))
        circlesAndPlus.forEach { assertHidden(hasContentDescription(it)) }
        assertTrue("$what: the overlay itself is reachable", rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle) and notHidden).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun onePaneNothingBehindThePopoverOrASheetIsReachable() {
        val viewModel = launch()
        rule.onNodeWithTag(SHELL_LIST_TAG).assert(notHidden)
        rule.onNodeWithTag(SECTION_CAPSULE_TAG).assert(notHidden)

        segment("Más").performClick()
        rule.waitForIdle()
        assertOnePaneBackgroundHidden("the popover")
        rule.onNode(hasPaneTitle("Más")).assert(notHidden)
        rule.runOnUiThread { viewModel.closeMenu() }
        rule.waitForIdle()
        rule.onNodeWithTag(SHELL_LIST_TAG).assert(notHidden)

        rule.onNodeWithContentDescription("Filtros").performClick()
        rule.waitUntil(5_000) { rule.onAllNodes(hasPaneTitle(APPLY_FILTER_LABEL)).fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
        assertOnePaneBackgroundHidden("the filter sheet")
        rule.onNode(hasPaneTitle(APPLY_FILTER_LABEL)).assert(notHidden)
        rule.runOnUiThread { viewModel.closeFilter() }
        rule.waitForIdle()

        rule.onNodeWithContentDescription("Agregar").performClick()
        rule.waitUntil(5_000) { viewModel.sheetOpen.value }
        rule.waitForIdle()
        assertOnePaneBackgroundHidden("the composer")
    }

    private fun assertSidebarAndContentHidden(what: String) {
        assertHidden(hasTestTag(NAV_SIDEBAR_TAG))
        assertHidden(hasTestTag(NAV_GEAR_TAG))
        pantallasTags.forEach { assertHidden(hasTestTag(it)) }
        assertHidden(hasTestTag(SHELL_LIST_TAG))
        assertHidden(hasContentDescription("Agregar"))
        assertTrue("$what: the sheet itself is reachable", rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle) and notHidden).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    @Config(qualifiers = TALL_INNER)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun twoPanesNothingBehindTheFilterSheetOrASheetIsReachableTheInlineFilterIncluded() {
        val viewModel = launch()
        rule.waitUntil(5_000) { rule.onAllNodesWithTag(NAV_FILTERS_TAG).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag(NAV_SIDEBAR_TAG).assert(notHidden)
        rule.onNodeWithTag(SHELL_LIST_TAG).assert(notHidden)

        rule.runOnUiThread { viewModel.openFilter() }
        rule.waitUntil(5_000) { rule.onAllNodes(hasPaneTitle(APPLY_FILTER_LABEL)).fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
        assertSidebarAndContentHidden("the filter sheet")
        assertHidden(hasTestTag(NAV_FILTERS_TAG))
        rule.onNode(hasPaneTitle(APPLY_FILTER_LABEL)).assert(notHidden)
        rule.runOnUiThread { viewModel.closeFilter() }
        rule.waitForIdle()
        rule.onNodeWithTag(NAV_SIDEBAR_TAG).assert(notHidden)

        rule.onNodeWithContentDescription("Agregar").performClick()
        rule.waitUntil(5_000) { viewModel.sheetOpen.value }
        rule.waitForIdle()
        assertSidebarAndContentHidden("the composer")
    }
}
