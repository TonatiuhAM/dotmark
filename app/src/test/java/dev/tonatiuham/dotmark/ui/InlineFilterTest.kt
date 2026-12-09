package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.FileRepository
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.NioFileOps
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.tags.Combiner
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.ui.filter.ACTIVE_FILTER_ROW_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_APPLY_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_EXCLUDE_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.FILTER_GROUP_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_INCLUDE_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.INLINE_EXCLUDE_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.INLINE_GROUP_TAG
import dev.tonatiuham.dotmark.ui.filter.INLINE_INCLUDE_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.NAV_FILTERS_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_SECTION_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_TAG_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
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
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

private const val INNER_SCREEN = "w933dp-h704dp"

/** The inner screen in portrait: the left panel is 234.7 dp wide (ADR-195, ADR-202). */
private const val INNER_PORTRAIT = "w704dp-h933dp"

/**
 * A window tall enough for the whole panel, the expanded inline filter included, to be composed at once. The tests that tap
 * the inline chips use it: until plan 05.1-05 removes it, the panel's rail still sits over the bottom corner of the sidebar
 * (G-05-1), so a chip scrolled just into view at the bottom of a 704 dp window would be under it.
 */
private const val TALL_INNER = "w933dp-h1600dp"

/**
 * NAV-15 and the sidebar half of NAV-03 (spec 17 sections 3.3 and 3.8, ADR-224, ADR-230 R-7): the "Filtros" row of the
 * sidebar's Tags block expands in place, above the tag chips, the options of the filter sheet; every change applies at once to
 * the filter of the screen shown, gives the filter the sheet would give for the same choices, and never writes to the file.
 * The row carries the active-filter state, and is collapsed, dimmed and inert on the settings and the ritual. Real temp files;
 * synthetic text only.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = INNER_SCREEN)
class InlineFilterTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 2)
    private val d1 = LocalDate.of(2026, 12, 1)

    private lateinit var file: File
    private lateinit var repository: FileRepository
    private lateinit var viewModel: AppViewModel

    /** The font scale the composition saw, read from `LocalDensity` (the backstop checks it took effect). */
    private var seenFontScale = 0f

    private fun bytesOf(lines: List<String>): ByteArray = lines.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)

    /** Three tags written out of alphabetical order, one entry each, and an untagged one (as NavPaneTest). */
    private val journal = listOf(
        "# 2026", "",
        dayHeading(d1), "- [ ] \$TRABAJO: informe", "- [ ] \$CASA: limpiar", "- [ ] \$AMIGOS: cena", "- [ ] suelta",
    )

    private fun launch(bytes: ByteArray = bytesOf(journal), fontScale: Float? = null) {
        if (fontScale != null) RuntimeEnvironment.setFontScale(fontScale)
        file = folder.newFile("bujo.md")
        file.writeBytes(bytes)
        val preferences = InMemoryPreferencesStore()
        repository = testRepository(ops = NioFileOps(), prefs = preferences, watcher = FakeFileWatcher(), debounceMillis = 50)
        runBlocking { repository.setActiveFile(file.absolutePath) }
        val container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { today })
        viewModel = AppViewModel(container)
        rule.setContent {
            seenFontScale = LocalDensity.current.fontScale
            AppRoot(viewModel)
        }
        waitFor { countTag(SHELL_TITLE_TAG) > 0 && countTag(NAV_SECTION_TAG_PREFIX + "Tags") > 0 }
    }

    private fun count(text: String): Int = rule.onAllNodesWithText(text).fetchSemanticsNodes().size

    private fun countTag(tag: String): Int = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    /** Polls [condition] in real time: file reads run on another thread and the test clock does not wait. */
    private fun waitFor(timeoutMillis: Long = 10_000, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMillis
        rule.waitForIdle()
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "condition not met after $timeoutMillis ms" }
            Thread.sleep(10)
            rule.waitForIdle()
        }
    }

    private fun hasTestTagPrefix(prefix: String) =
        SemanticsMatcher("test tag starts with $prefix") { it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(prefix) == true }

    private fun countPrefix(prefix: String): Int = rule.onAllNodes(hasTestTagPrefix(prefix)).fetchSemanticsNodes().size

    private fun navList() = rule.onNode(hasScrollAction() and hasAnyAncestor(hasTestTag(NAV_PANE_TAG)))

    private fun dp(px: Float) = px / rule.density.density

    private fun pendientesView() = viewModel.views.value.getValue(ViewKey.OfList(ListScreen.PENDIENTES))

    /** The "Filtros" row, scrolled into view in the lazy panel. */
    private fun row(): androidx.compose.ui.test.SemanticsNodeInteraction {
        navList().performScrollToNode(hasTestTag(NAV_FILTERS_TAG))
        rule.waitForIdle()
        return rule.onNodeWithTag(NAV_FILTERS_TAG)
    }

    private fun stateOfRow(): String? = row().fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)

    private fun expand() {
        row().performClick()
        rule.waitForIdle()
        assertEquals("the row is expanded", "Desplegado", stateOfRow())
    }

    /** Scrolls the panel to the node tagged [tag] and taps it. */
    private fun tap(tag: String) {
        rule.onNodeWithTag(tag).performScrollTo().performClick()
        rule.waitForIdle()
    }

    private fun top(tag: String) = rule.onNodeWithTag(tag).fetchSemanticsNode().positionInRoot.y

    private fun topOfText(text: String) = rule.onNodeWithText(text).fetchSemanticsNode().positionInRoot.y

    @Test
    fun theFiltrosRowIsOne48DpToggleReadPlegadoAndShowsNoOptionCollapsed() {
        launch()

        assertEquals("one Filtros row", 1, countTag(NAV_FILTERS_TAG))
        row().assertTextEquals("Filtros").assertHasClickAction().assertIsEnabled()
        assertEquals("the row is 48 dp tall", 48f, dp(row().fetchSemanticsNode().size.height.toFloat()), 1f)
        assertEquals("collapsed by default", "Plegado", stateOfRow())
        assertEquals("no option shown collapsed", 0, count("Incluir") + count("Excluir") + count("Agrupar por tag"))
        assertEquals(0, countPrefix(INLINE_INCLUDE_TAG_PREFIX) + countPrefix(INLINE_EXCLUDE_TAG_PREFIX) + countTag(INLINE_GROUP_TAG))
    }

    @Test
    @Config(qualifiers = TALL_INNER)
    fun tappingFiltrosShowsTheSheetsOptionsInItsOrderAboveTheTagChips() {
        launch()
        waitFor { countTag(NAV_TAG_TAG_PREFIX + "AMIGOS") > 0 }

        expand()

        val positions = listOf(
            "Filtros row" to top(NAV_FILTERS_TAG),
            "Incluir" to topOfText("Incluir"),
            "include chips" to top(INLINE_INCLUDE_TAG_PREFIX + "AMIGOS"),
            "Y / O" to topOfText("Y (todos)"),
            "Excluir" to topOfText("Excluir"),
            "exclude chips" to top(INLINE_EXCLUDE_TAG_PREFIX + "AMIGOS"),
            "Agrupar por tag" to top(INLINE_GROUP_TAG),
            "the Tags chips" to top(NAV_TAG_TAG_PREFIX + "AMIGOS"),
        )
        assertEquals("the sheet's order, above the chips", positions.sortedBy { it.second }.map { it.first }, positions.map { it.first })
        assertEquals("each tag of the file in each area", 3, countPrefix(INLINE_INCLUDE_TAG_PREFIX))
        assertEquals(3, countPrefix(INLINE_EXCLUDE_TAG_PREFIX))
        assertEquals("no Aplicar filtro button inline", 0, count("Aplicar filtro"))
        assertEquals("the Tags chips are still there", 3, countPrefix(NAV_TAG_TAG_PREFIX))
    }

    @Test
    @Config(qualifiers = TALL_INNER)
    fun includingATagInlineAppliesAtOnceMarksTheRowAndGivesTheFilterOfTheSheet() {
        launch()
        val before = file.readBytes()
        expand()

        tap(INLINE_INCLUDE_TAG_PREFIX + "CASA")

        waitFor { count("informe") == 0 }
        assertEquals("only the matching rows", 1, count("limpiar"))
        assertEquals(0, count("cena") + count("suelta"))
        assertEquals("the screen shows its active-filter chip row", 1, countTag(ACTIVE_FILTER_ROW_TAG))
        assertEquals(ScreenView(TagFilter(setOf("CASA")), grouped = false), pendientesView())
        assertTrue("the Filtros row says the filter is active", stateOfRow()!!.contains("Filtro activo"))
        assertTrue("and that it is expanded", stateOfRow()!!.startsWith("Desplegado"))
        assertArrayEquals("an inline change never writes", before, file.readBytes())

        // More choices, each applied at once: a second tag, O, an exclusion and the group mode.
        tap(INLINE_INCLUDE_TAG_PREFIX + "TRABAJO")
        rule.onNodeWithText("O (alguno)").performScrollTo().performClick()
        rule.waitForIdle()
        tap(INLINE_EXCLUDE_TAG_PREFIX + "AMIGOS")
        tap(INLINE_GROUP_TAG)
        waitFor { pendientesView().grouped }
        val inline = pendientesView()
        assertEquals(ScreenView(TagFilter(setOf("CASA", "TRABAJO"), Combiner.OR, setOf("AMIGOS")), grouped = true), inline)
        assertArrayEquals("no inline change writes", before, file.readBytes())

        // The same choices through the sheet, from the same empty start, give the same view. The inline options are folded
        // first, so the sheet's "O (alguno)" is the only one on screen.
        row().performClick()
        rule.waitForIdle()
        rule.runOnUiThread { viewModel.applyView(TagFilter(), false) }
        rule.runOnUiThread { viewModel.openFilter() }
        waitFor { countTag(FILTER_APPLY_TAG) > 0 }
        assertEquals(ScreenView(), pendientesView())
        rule.onNodeWithTag(FILTER_INCLUDE_TAG_PREFIX + "CASA").performClick()
        rule.onNodeWithTag(FILTER_INCLUDE_TAG_PREFIX + "TRABAJO").performClick()
        rule.onNodeWithText("O (alguno)").performClick()
        rule.onNodeWithTag(FILTER_EXCLUDE_TAG_PREFIX + "AMIGOS").performScrollTo().performClick()
        rule.onNodeWithTag(FILTER_GROUP_TAG).performScrollTo().performClick()
        rule.onNodeWithTag(FILTER_APPLY_TAG).performScrollTo().performClick()
        waitFor { countTag(FILTER_APPLY_TAG) == 0 }
        assertEquals("the inline filter gives the sheet's filter", inline, pendientesView())
        assertArrayEquals("nothing was written", before, file.readBytes())
    }

    @Test
    @Config(qualifiers = TALL_INNER)
    fun excludingTheIncludedTagMovesItAndAgruparGroupsTheListAtOnce() {
        launch()
        val before = file.readBytes()
        expand()
        tap(INLINE_INCLUDE_TAG_PREFIX + "CASA")
        waitFor { count("informe") == 0 }

        tap(INLINE_EXCLUDE_TAG_PREFIX + "CASA")

        waitFor { count("limpiar") == 0 }
        assertEquals(TagFilter(emptySet(), Combiner.AND, setOf("CASA")), pendientesView().filter)
        rule.onNodeWithTag(INLINE_INCLUDE_TAG_PREFIX + "CASA").assertIsOff()
        rule.onNodeWithTag(INLINE_EXCLUDE_TAG_PREFIX + "CASA").assertIsOn()
        assertEquals("the other rows are back", listOf(1, 1, 1), listOf("informe", "cena", "suelta").map { count(it) })
        assertEquals("no group header yet", 0, count("sin tag"))

        tap(INLINE_GROUP_TAG)

        waitFor { count("sin tag") > 0 }
        assertTrue(pendientesView().grouped)
        rule.onNodeWithTag(INLINE_GROUP_TAG).assertIsOn()
        assertArrayEquals("no inline change writes", before, file.readBytes())
    }

    @Test
    fun onTheSettingsAndTheRitualTheRowIsCollapsedAndInertAndWorksAgainOnAList() {
        launch()
        val before = file.readBytes()
        expand()

        rule.runOnUiThread { viewModel.navigate(Screen.Settings) }
        waitFor { viewModel.screen.value == Screen.Settings }
        row().assertIsNotEnabled()
        assertEquals("collapsed on the settings", "Plegado", stateOfRow())
        assertEquals(0, count("Incluir"))
        row().performClick()
        rule.waitForIdle()
        assertEquals("a tap does nothing", "Plegado", stateOfRow())
        assertEquals(0, count("Incluir"))

        rule.runOnUiThread { viewModel.navigate(Screen.Home) }
        waitFor { viewModel.screen.value == Screen.Home }
        row().assertIsEnabled()
        assertEquals("still collapsed when the list is back", "Plegado", stateOfRow())
        expand()
        assertEquals(1, count("Incluir"))

        rule.runOnUiThread { viewModel.openRitual() }
        waitFor { viewModel.screen.value == Screen.Ritual }
        row().assertIsNotEnabled()
        assertEquals("collapsed on the ritual", "Plegado", stateOfRow())
        row().performClick()
        rule.waitForIdle()
        assertEquals("a tap does nothing", "Plegado", stateOfRow())
        assertArrayEquals("nothing was written", before, file.readBytes())
    }

    @Test
    fun aReadOnlyFileExpandsToTheLabelsTheYOControlAndTheSwitchWithNoChips() {
        // "café" in ISO-8859-1: the byte 0xE9 is not valid UTF-8 (ADR-148).
        val bytes = ("# 2026\n\n" + dayHeading(d1) + "\n- [ ] \$CASA: caf").toByteArray(Charsets.UTF_8) +
            byteArrayOf(0xE9.toByte(), '\n'.code.toByte())
        launch(bytes = bytes)
        assertTrue(repository.state.value is RepositoryState.ReadOnly)

        expand()

        for (label in listOf("Incluir", "Excluir", "Y (todos)", "O (alguno)", "Agrupar por tag")) {
            assertEquals("$label is shown", 1, count(label))
        }
        assertEquals("no chip in either area", 0, countPrefix(INLINE_INCLUDE_TAG_PREFIX) + countPrefix(INLINE_EXCLUDE_TAG_PREFIX))
        tap(INLINE_GROUP_TAG)
        assertTrue(pendientesView().grouped)
        assertArrayEquals("nothing was written", bytes, file.readBytes())
    }

    // ---- Backstop E11: long text at the 234.7 dp pane --------------------------------------------------------------

    private fun layoutOf(node: SemanticsNode): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        return results.first()
    }

    /**
     * No ellipsized line, no line cut at the bottom, a text allowed to wrap and kept inside the pane. The width half of
     * `hasVisualOverflow` is not asserted: Robolectric lays glyphs out about one pixel wide, so the laid-out width is always
     * narrower than the paragraph width and `didOverflowWidth` is always true there; the real wrap is checked on the device.
     */
    private fun assertLabelsWrapAndAreNeverCut(fontScale: Float) {
        launch(fontScale = fontScale)
        assertEquals("the composition uses the font scale", fontScale, seenFontScale, 0.001f)
        expand()
        for (label in listOf("Y (todos)", "O (alguno)", "Agrupar por tag")) {
            rule.onNodeWithText(label, useUnmergedTree = true).performScrollTo()
            rule.waitForIdle()
            val node = rule.onNodeWithText(label, useUnmergedTree = true).fetchSemanticsNode()
            val layout = layoutOf(node)
            for (line in 0 until layout.lineCount) assertFalse("$label line $line is not ellipsized", layout.isLineEllipsized(line))
            assertFalse("$label has no line cut at the bottom", layout.didOverflowHeight)
            assertEquals("$label may wrap", Int.MAX_VALUE, layout.layoutInput.maxLines)
            assertTrue("$label wraps instead of being cut", layout.layoutInput.softWrap && layout.layoutInput.overflow != TextOverflow.Ellipsis)
            val pane = rule.onNodeWithTag(NAV_PANE_TAG).fetchSemanticsNode().boundsInRoot
            assertTrue("$label stays inside the pane", node.boundsInRoot.left >= pane.left && node.boundsInRoot.right <= pane.right)
        }
    }

    @Test
    @Config(qualifiers = INNER_PORTRAIT)
    fun atTheNarrowPaneTheInlineLabelsWrapAndAreNeverCutAtFontScaleOne() {
        assertLabelsWrapAndAreNeverCut(1.0f)
    }

    @Test
    @Config(qualifiers = INNER_PORTRAIT)
    fun atTheNarrowPaneTheInlineLabelsWrapAndAreNeverCutAtFontScaleOnePointThree() {
        assertLabelsWrapAndAreNeverCut(1.3f)
    }
}
