package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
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
import androidx.compose.ui.unit.dp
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
import dev.tonatiuham.dotmark.domain.projection.DayFilter
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.tags.Combiner
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.ui.filter.ACTIVE_DAY_CHIP_TAG
import dev.tonatiuham.dotmark.ui.filter.ACTIVE_FILTER_ROW_TAG
import dev.tonatiuham.dotmark.ui.filter.DAY_RANGE_HINT_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_APPLY_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_EXCLUDE_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.FILTER_GROUP_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_INCLUDE_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.INLINE_EXCLUDE_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.INLINE_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.INLINE_GROUP_TAG
import dev.tonatiuham.dotmark.ui.filter.INLINE_INCLUDE_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.InlineFilter
import dev.tonatiuham.dotmark.ui.filter.NAV_FILTERS_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_SECTION_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_TAG_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.morph.FRAME_MS
import dev.tonatiuham.dotmark.ui.morph.LocalMorphHost
import dev.tonatiuham.dotmark.ui.morph.MorphHost
import dev.tonatiuham.dotmark.ui.morph.MorphHostState
import dev.tonatiuham.dotmark.ui.morph.eachFrame
import dev.tonatiuham.dotmark.ui.morph.windowPixels
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.sheets.SHEET_SCRIM_TAG
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import kotlin.math.abs
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

private const val INNER_SCREEN = "w933dp-h704dp"

/** The inner screen in portrait: the left panel is 234.7 dp wide (ADR-195, ADR-202). */
private const val INNER_PORTRAIT = "w704dp-h933dp"

/**
 * A window tall enough for the whole panel, the expanded inline filter included, to be composed at once, so the order of the
 * options and the chips can be read in one frame. The tests that tap inline chips run in the 704 dp window: nothing is drawn
 * over the sidebar (spec 17 section 3.3, G-05-1), so a chip scrolled into view at its bottom edge takes the tap.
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
            "Día" to topOfText("Día"),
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
        assertEquals("the day part is the same as the popover's", listOf("today", "yesterday", "last7", "calendar"), listOf("today", "yesterday", "last7", "calendar").filter { countTag(INLINE_DAY_TAG_PREFIX + it) == 1 })
    }

    @Test
    fun aShortcutNarrowsTheListAtOnceLightsTheRowWithNoTagAndTheSameChipTakesTheDayOut() {
        // One task on the day before today and one older: «Ayer» keeps only the first (today is 2026-12-02).
        launch(bytes = bytesOf(listOf("# 2026", "", dayHeading(LocalDate.of(2026, 11, 20)), "- [ ] vieja", dayHeading(d1), "- [ ] informe")))
        val before = file.readBytes()
        expand()
        assertFalse(stateOfRow()!!.contains("Filtro activo"))

        tap(INLINE_DAY_TAG_PREFIX + "yesterday")

        waitFor { count("vieja") == 0 }
        assertEquals(1, count("informe"))
        assertEquals(DayFilter.Yesterday, pendientesView().days)
        assertEquals("no tag was chosen", TagFilter(), pendientesView().filter)
        assertTrue("the row says the filter is active with no tag", stateOfRow()!!.contains("Filtro activo"))
        rule.onNodeWithTag(ACTIVE_DAY_CHIP_TAG).assert(hasText("Ayer"))
        assertEquals("one chip row", 1, countTag(ACTIVE_FILTER_ROW_TAG))

        tap(INLINE_DAY_TAG_PREFIX + "yesterday")

        waitFor { count("vieja") == 1 }
        assertNull(pendientesView().days)
        assertEquals(0, countTag(ACTIVE_DAY_CHIP_TAG))
        assertFalse(stateOfRow()!!.contains("Filtro activo"))
        assertArrayEquals("an inline change never writes", before, file.readBytes())
    }

    @Test
    fun aDayAndATagCombineAndATagTapKeepsTheDay() {
        launch(bytes = bytesOf(listOf("# 2026", "", dayHeading(LocalDate.of(2026, 11, 20)), "- [ ] \$CASA: vieja", dayHeading(d1), "- [ ] \$CASA: limpiar", "- [ ] \$TRABAJO: informe")))
        expand()
        tap(INLINE_DAY_TAG_PREFIX + "yesterday")
        waitFor { count("vieja") == 0 }

        tap(INLINE_INCLUDE_TAG_PREFIX + "CASA")

        waitFor { count("informe") == 0 }
        assertEquals(1, count("limpiar"))
        assertEquals(ScreenView(TagFilter(setOf("CASA")), grouped = false, days = DayFilter.Yesterday), pendientesView())
        assertEquals("one chip row for both parts", 1, countTag(ACTIVE_FILTER_ROW_TAG))
        assertEquals("one day chip", 1, countTag(ACTIVE_DAY_CHIP_TAG))
    }

    @Test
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

        for (label in listOf("Día", "Hoy", "Ayer", "Últimos 7 días", "Otro día o rango", "Incluir", "Excluir", "Y (todos)", "O (alguno)", "Agrupar por tag")) {
            assertEquals("$label is shown", 1, count(label))
        }
        assertEquals("no chip in either area", 0, countPrefix(INLINE_INCLUDE_TAG_PREFIX) + countPrefix(INLINE_EXCLUDE_TAG_PREFIX))
        tap(INLINE_GROUP_TAG)
        assertTrue(pendientesView().grouped)
        assertArrayEquals("nothing was written", bytes, file.readBytes())
    }

    @Test
    fun aFileWithNoTagsStillOffersTheDayPart() {
        launch(bytes = bytesOf(listOf("# 2026", "", dayHeading(d1), "- [ ] suelta")))

        expand()

        for (label in listOf("Día", "Hoy", "Ayer", "Últimos 7 días", "Otro día o rango")) assertEquals("$label is shown", 1, count(label))
        assertEquals(0, countPrefix(INLINE_INCLUDE_TAG_PREFIX))
        tap(INLINE_DAY_TAG_PREFIX + "today")
        assertEquals(DayFilter.Today, pendientesView().days)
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
        for (label in listOf("Últimos 7 días", "Otro día o rango", "Y (todos)", "O (alguno)", "Agrupar por tag")) {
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

    // ---- It unfolds and folds (spec 18 section 3.4 row 14) ---------------------------------------------------------------

    private val block = Block()

    private val restoration by lazy { StateRestorationTester(rule) }

    private fun showBlock() {
        restoration.setContent { InlineBlock(block, reduceMotion = false) }
        rule.waitForIdle()
    }

    private fun frames(change: () -> Unit) = rule.blockFrames(change)

    private fun tapFiltros() {
        rule.onNodeWithTag(NAV_FILTERS_TAG).performClick()
    }

    @Test
    fun theOptionsUnfoldAndFoldLittleByLittleAndWhatIsBelowFollows() {
        showBlock()

        val unfolding = frames(::tapFiltros)
        val whole = rule.blockHeight()
        val folding = frames(::tapFiltros)

        assertTrue("it has a height: $whole", whole > 150f)
        assertEquals("it starts folded", 0f, unfolding.first().height, 1f)
        assertTrue("it grows little by little: $unfolding", unfolding.count { it.height > 1f && it.height < whole - 1f } > 5)
        unfolding.map { it.height }.zipWithNext { a, b -> assertTrue("it only grows: $a to $b", b >= a - whole * 0.02f) }
        assertEquals("it ends whole", whole, unfolding.last().height, 1f)
        assertTrue("it shrinks little by little: $folding", folding.count { it.height > 1f && it.height < whole - 1f } > 5)
        folding.map { it.height }.zipWithNext { a, b -> assertTrue("it only shrinks: $a to $b", b <= a + whole * 0.02f) }
        assertEquals("it ends folded", 0f, rule.blockHeight(), 1f)
        assertEquals("and with no options", 0, countTag(INLINE_GROUP_TAG))
    }

    @Test
    fun theRowSaysWhatItIsGoingToBeAtOnce() {
        showBlock()

        assertEquals("unfolding", "Desplegado", frames(::tapFiltros)[1].state)
        assertEquals("folding", "Plegado", frames(::tapFiltros)[1].state)
    }

    @Test
    fun aTapInTheMiddleTurnsItRoundWithNoJump() {
        showBlock()
        frames(::tapFiltros)
        val whole = rule.blockHeight()
        frames(::tapFiltros)
        rule.mainClock.autoAdvance = false
        tapFiltros()
        repeat(8) {
            rule.waitForIdle()
            rule.mainClock.advanceTimeByFrame()
        }
        val before = rule.blockHeight()
        assertTrue("it is on its way: $before of $whole", before > whole * 0.1f && before < whole * 0.95f)

        // The tap takes a frame of its own.
        tapFiltros()
        val heights = listOf(before, rule.blockHeight()) + List(60) {
            rule.mainClock.advanceTimeByFrame()
            rule.blockHeight()
        }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()

        heights.zipWithNext { a, b -> assertTrue("from $a to $b in one frame: $heights", abs(b - a) < whole * 0.1f) }
        assertTrue("no further than whole: $heights", heights.all { it <= whole * 1.02f })
        assertEquals("it ends folded", 0f, rule.blockHeight(), 1f)
        assertEquals(0, countTag(INLINE_GROUP_TAG))
    }

    @Test
    fun itBlocksNothingAndIsNoSurface() {
        showBlock()
        rule.mainClock.autoAdvance = false
        tapFiltros()
        repeat(5) {
            rule.waitForIdle()
            rule.mainClock.advanceTimeByFrame()
        }

        assertEquals("it draws no scrim", 0, countTag(SHEET_SCRIM_TAG))
        assertFalse("nor is it open in the morphs", checkNotNull(block.host).isAnyOpen)
        rule.onNodeWithTag(BELOW_TAG).performClick()
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()

        assertEquals("what is below takes taps meanwhile", 1, block.taps)
        assertEquals("and it unfolds all the same", 1, countTag(INLINE_GROUP_TAG))
        assertFalse(checkNotNull(block.host).isAnyOpen)
    }

    /** Spec 18 criterion 17, the day filter's half (ADR-264): the calendar unfolds in line too, with no morph and no scrim. */
    @Test
    @Config(qualifiers = TALL_INNER)
    fun theCalendarOfTheDayFilterUnfoldsAndFoldsInLineWithNoMorphNorScrim() {
        block.showDays = true
        showBlock()
        tapFiltros()
        rule.waitForIdle()
        val options = rule.blockHeight()
        assertEquals("the calendar starts folded", 0, countTag(DAY_RANGE_HINT_TAG))
        class Frame(val height: Float, val scrims: Int, val morph: Boolean)
        fun frames() = rule.eachFrame(frames = 60, change = { rule.onNodeWithTag(INLINE_DAY_TAG_PREFIX + "calendar").performClick() }) {
            Frame(rule.blockHeight(), countTag(SHEET_SCRIM_TAG), checkNotNull(block.host).isAnyOpen)
        }

        val unfolding = frames()
        val whole = rule.blockHeight()
        assertEquals("the calendar is there", 1, countTag(DAY_RANGE_HINT_TAG))
        val folding = frames()

        assertTrue("the calendar has a height of its own: $options to $whole", whole > options + 100f)
        assertTrue("it unfolds little by little", unfolding.count { it.height > options + 1f && it.height < whole - 1f } > 5)
        assertTrue("it folds little by little", folding.count { it.height > options + 1f && it.height < whole - 1f } > 5)
        assertTrue("no scrim in any frame", (unfolding + folding).all { it.scrims == 0 })
        assertTrue("no morph in any frame", (unfolding + folding).none { it.morph })
        assertEquals("it ends folded", options, rule.blockHeight(), 1f)
        assertEquals(0, countTag(DAY_RANGE_HINT_TAG))
    }

    @Test
    fun unfoldedItStaysSoAfterAFoldOfThePhoneWithNoAnimation() {
        showBlock()
        frames(::tapFiltros)
        val whole = rule.blockHeight()
        rule.mainClock.autoAdvance = false

        restoration.emulateSavedInstanceStateRestore()

        repeat(10) {
            assertEquals("it is whole in frame $it", whole, rule.blockHeight(), 1f)
            rule.mainClock.advanceTimeByFrame()
        }
        rule.onNodeWithTag(NAV_FILTERS_TAG).assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Desplegado"))
    }
}

private const val BELOW_TAG = "inlineFilterBelow"

/** What [InlineBlock] tells its test. */
private class Block {
    var host: MorphHostState? = null
    var taps = 0

    /** Set before the content: the block offers the day part, as on a list. */
    var showDays = false
}

/** The inline filter on its own, with something below it that takes taps. */
@Composable
private fun InlineBlock(block: Block, reduceMotion: Boolean) {
    CompositionLocalProvider(LocalReduceMotion provides reduceMotion) {
        DotmarkTheme {
            MorphHost {
                block.host = LocalMorphHost.current
                Column(Modifier.width(300.dp)) {
                    InlineFilter(listOf("CASA"), TagFilter(), false, false, true, { Color.Magenta }, onChange = { _, _, _ -> }, today = LocalDate.of(2026, 12, 2), entryDays = emptyList(), showDays = block.showDays)
                    Box(Modifier.fillMaxWidth().height(48.dp).testTag(BELOW_TAG).clickable { block.taps++ })
                }
            }
        }
    }
}

/** The inline filter in one frame: the room between its row and what is below, and what the row says it is. */
private data class BlockFrame(val height: Float, val state: String?)

private fun ComposeContentTestRule.blockHeight(): Float =
    onNodeWithTag(BELOW_TAG).fetchSemanticsNode().boundsInRoot.top - onNodeWithTag(NAV_FILTERS_TAG).fetchSemanticsNode().boundsInRoot.bottom

private fun ComposeContentTestRule.blockFrames(change: () -> Unit): List<BlockFrame> = eachFrame(change = change) {
    BlockFrame(blockHeight(), onNodeWithTag(NAV_FILTERS_TAG).fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription))
}

/** With reduce motion the system runs no animation, as a phone with "remove animations" does. */
private object NoSystemAnimations : MotionDurationScale {
    override val scaleFactor: Float get() = 0f
}

/** The inline filter with reduce motion: it takes its whole height at once and only fades (spec 18 section 4.3). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = INNER_SCREEN)
class InlineFilterReduceMotionTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>(effectContext = NoSystemAnimations)

    /** How much is seen inside [area]: how far any of it is from its corner, as the channel that changes most. */
    private fun seen(area: Rect): Float {
        val picture = windowPixels(rule.activity)
        val around = Color(picture.getPixel(area.left.toInt(), area.top.toInt()))
        var most = 0f
        for (x in area.left.toInt() until area.right.toInt()) {
            for (y in area.top.toInt() until area.bottom.toInt()) {
                val color = Color(picture.getPixel(x, y))
                most = maxOf(most, abs(color.red - around.red), abs(color.green - around.green), abs(color.blue - around.blue))
            }
        }
        return most
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun itTakesItsHeightAtOnceAndOnlyFades() {
        rule.setContent { InlineBlock(remember { Block() }, reduceMotion = true) }
        fun tap() {
            rule.onNodeWithTag(NAV_FILTERS_TAG).performClick()
        }
        tap()
        rule.waitForIdle()
        val area = rule.onNodeWithText("Incluir").fetchSemanticsNode().boundsInRoot
        val full = rule.blockHeight()
        val whole = seen(area)
        assertTrue("there is something to see: $whole", whole > 0.2f)
        tap()
        rule.waitForIdle()
        class Frame(val height: Float, val options: Boolean, val seen: Float)
        fun frames() = rule.eachFrame(frames = 30, change = ::tap) {
            val options = rule.onAllNodesWithTag(INLINE_GROUP_TAG).fetchSemanticsNodes().isNotEmpty()
            Frame(rule.blockHeight(), options, if (options) seen(area) / whole else 0f)
        }

        val unfolding = frames()
        val folding = frames()

        assertTrue("it has a height: $full", full > 150f)
        for (frame in unfolding + folding) {
            assertEquals("all its height or none", if (frame.options) full else 0f, frame.height, 1f)
        }
        val fade = MotionTokens.FADE_REDUCED_MS / FRAME_MS
        val appearing = unfolding.count { it.options && it.seen < 0.98f }
        assertTrue("it fades in over $appearing frames", appearing in fade - 3..fade + 3)
        val leaving = folding.count { it.options && it.seen < 0.98f }
        assertTrue("it fades out over $leaving frames", leaving in fade - 3..fade + 3)
        assertFalse("and it goes", folding.last().options)
    }
}
