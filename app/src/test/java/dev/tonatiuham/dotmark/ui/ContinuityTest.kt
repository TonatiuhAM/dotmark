package dev.tonatiuham.dotmark.ui

import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.FileOps
import dev.tonatiuham.dotmark.data.GatedReadFileOps
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.NioFileOps
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.hasStarted
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.DayFilter
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.ui.filter.ACTIVE_DAY_CHIP_TAG
import dev.tonatiuham.dotmark.ui.filter.ACTIVE_FILTER_ROW_TAG
import dev.tonatiuham.dotmark.ui.filter.DAY_CALENDAR_TOGGLE_TAG
import dev.tonatiuham.dotmark.ui.filter.DAY_RANGE_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.DAY_RANGE_HINT_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.FILTER_APPLY_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_INCLUDE_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.CONTENT_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_SCREEN_ROWS_TAG
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.layout.NAV_SCREEN_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_SIDEBAR_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.morph.assertBounds
import dev.tonatiuham.dotmark.ui.morph.eachFrame
import dev.tonatiuham.dotmark.ui.morph.surfaceBounds
import dev.tonatiuham.dotmark.ui.nav.MORE_ENTRY_TAG
import dev.tonatiuham.dotmark.ui.nav.PillSlot
import dev.tonatiuham.dotmark.ui.nav.PillVisible
import dev.tonatiuham.dotmark.ui.nav.SECTION_CAPSULE_TAG
import dev.tonatiuham.dotmark.ui.ritual.RITUAL_CARD_TAG
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_NOTIFICATION_TIME_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_SCREEN_TAG
import dev.tonatiuham.dotmark.ui.settings.TIME_PICKER_SAVE_TAG
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_TEXT_TAG
import dev.tonatiuham.dotmark.ui.sheets.EDIT_TEXT_TAG
import dev.tonatiuham.dotmark.ui.sheets.SHEET_SCRIM_TAG
import dev.tonatiuham.dotmark.ui.states.STATE_CARD_TAG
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
import org.robolectric.annotation.Config
import java.io.File
import java.nio.file.Paths
import java.time.LocalDate
import kotlin.concurrent.thread

/**
 * LAY-05 and SC-06, the proof of the fixed content slot (UI-SPEC "Continuity on fold and unfold"): a fold or an unfold
 * recreates the Activity, and the screen, the list scroll position, the panel selection, the filter and group mode of each
 * screen and every open sheet with its content must be the same afterwards. The ViewModel lives outside the composition as
 * an Activity recreation keeps it; the saved state of the composition goes through `StateRestorationTester`, with the
 * navigation pane appearing and disappearing around the content. Every case also asserts that the file is not written.
 * The physical hinge is confirmed on the device (plan 05-09); this class covers recreation and window change on the JVM.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w933dp-h704dp")
class ContinuityTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private lateinit var viewModel: AppViewModel
    private lateinit var container: AppContainer
    private lateinit var file: File
    private lateinit var restoration: StateRestorationTester
    private var layout by mutableStateOf(PaneLayout.ONE)

    /** The window width the composition sees; 0 keeps the one of the test window. Changing it is a window change without recreation. */
    private var configWidthDp by mutableIntStateOf(0)

    private val today = LocalDate.of(2026, 12, 2)
    private val day1 = LocalDate.of(2026, 12, 1)

    /** A day with tagged pending and done tasks, a plain task and a note: enough for every screen of the continuity table. */
    private val journal = listOf(
        "# 2026", "",
        dayHeading(day1),
        "- [ ] \$CASA: limpiar", "- [ ] \$TRABAJO: informe", "- [x] \$CASA: lavar", "- [x] \$TRABAJO: enviar", "- [ ] suelta", "- nota",
    )

    /** Whether the composition of the Activity is there; with [launchRecreatable] a case takes it away and back. */
    private var composed by mutableStateOf(true)

    /** The saved state of the composition of [launchRecreatable]. */
    private var savedState by mutableStateOf(SaveableStateRegistry(null) { true })

    /**
     * As [launchLines], with a recreation that can be read frame by frame ([recreateOneFrame]): `StateRestorationTester`
     * composes nothing while the clock is paused.
     */
    private fun launchRecreatable(lines: List<String>) = launchLines(lines) { content ->
        rule.setContent {
            if (composed) CompositionLocalProvider(LocalSaveableStateRegistry provides savedState) { content() }
        }
    }

    /** The Activity is recreated with the panes of [next], and composes the first frame of the new one. The clock is paused. */
    private fun recreateOneFrame(next: PaneLayout) {
        rule.waitForIdle()
        val values = rule.runOnUiThread { savedState.performSave() }
        composed = false
        oneFrame()
        assertEquals("the composition is gone", 0, count(CONTENT_PANE_TAG))
        savedState = SaveableStateRegistry(values) { true }
        layout = next
        composed = true
        oneFrame()
    }

    /** One frame of the paused clock, with what was pending before it. */
    private fun oneFrame() {
        rule.waitForIdle()
        rule.mainClock.advanceTimeByFrame()
        rule.waitForIdle()
    }

    private fun launch(rows: Int) =
        launchLines(listOf("# 2026", "", dayHeading(day1)) + (1..rows).map { "- [ ] tarea $it" })

    private fun launchLines(
        lines: List<String>,
        leftHanded: Boolean = false,
        ops: FileOps = NioFileOps(),
        show: (@Composable () -> Unit) -> Unit = { content ->
            restoration = StateRestorationTester(rule)
            restoration.setContent(content)
        },
    ) {
        file = folder.newFile("bujo.md")
        file.writeBytes(lines.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8))
        val preferences = InMemoryPreferencesStore()
        runBlocking { preferences.setLeftHanded(leftHanded) }
        val watcher = FakeFileWatcher()
        val repository = testRepository(ops = ops, prefs = preferences, watcher = watcher)
        runBlocking { repository.setActiveFile(file.absolutePath) }
        container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { today })
        viewModel = AppViewModel(container)
        show {
            val base = LocalConfiguration.current
            val width = configWidthDp
            val config = remember(base, width) { Configuration(base).apply { if (width > 0) screenWidthDp = width } }
            CompositionLocalProvider(LocalConfiguration provides config) { AppRoot(viewModel, paneLayout = layout) }
        }
        rule.waitUntil(5_000) { rule.onAllNodesWithTag(SHELL_TITLE_TAG).fetchSemanticsNodes().isNotEmpty() }
        waitFor { viewModel.settings.value.leftHanded == leftHanded && repository.hasStarted(watcher) }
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

    /** A fold or an unfold: the layout changes across a save and restore of the composition (the Activity is recreated). */
    private fun flip(next: PaneLayout) {
        layout = next
        emulateSaveAndRestore()
        assertPanes(next)
    }

    private fun count(tag: String) = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    /** Whether the pill of the form tagged [tag] (the capsule or the sidebar's "Pantallas" rows) reports a visible pill. */
    private fun pillVisible(tag: String): Boolean? = rule.onNodeWithTag(tag).fetchSemanticsNode().config.getOrNull(PillVisible)

    private fun countText(text: String) = rule.onAllNodesWithText(text).fetchSemanticsNodes().size

    /** Polls [condition] in real time: file reads and writes run on another thread and the test clock does not wait. */
    private fun waitFor(timeoutMillis: Long = 10_000, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMillis
        rule.waitForIdle()
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "condition not met after $timeoutMillis ms" }
            Thread.sleep(10)
            rule.waitForIdle()
        }
    }

    private fun bounds(tag: String): Rect = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun windowWidth() = rule.onRoot().fetchSemanticsNode().boundsInRoot.width

    private fun onePx() = rule.density.density

    private fun hasPaneTitle(title: String) =
        SemanticsMatcher("has the pane title $title") { it.config.getOrNull(SemanticsProperties.PaneTitle) == title }

    private fun paneBounds(title: String): Rect = rule.onNode(hasPaneTitle(title)).fetchSemanticsNode().boundsInRoot

    private fun assertInsideContentPane(what: String, b: Rect) {
        val content = bounds(CONTENT_PANE_TAG)
        assertTrue("$what lies inside the content pane: $b in $content", b.left >= content.left - onePx() && b.right <= content.right + onePx())
    }

    /**
     * A sheet takes the width of the content pane when unfolded (D-14) and the window width when folded, and the
     * navigation pane stays on screen next to it.
     */
    private fun assertSheetWidth(title: String, layout: PaneLayout) {
        rule.waitForIdle()
        val sheet = paneBounds(title)
        if (layout == PaneLayout.TWO) {
            val content = bounds(CONTENT_PANE_TAG)
            assertEquals("$title takes the width of the content pane", content.width, sheet.width, onePx())
            assertInsideContentPane(title, sheet)
            assertEquals("the navigation pane stays at 1/3", windowWidth() / 3f, bounds(NAV_PANE_TAG).width, onePx())
        } else {
            assertEquals("$title takes the window width", windowWidth(), sheet.width, onePx())
        }
    }

    /** The filter is a popover of 320 dp at most, inside the content pane (spec 18 section 3.4), in both layouts. */
    private fun assertFilterWidth(layout: PaneLayout) {
        rule.waitForIdle()
        val filter = paneBounds("Aplicar filtro")
        assertTrue("the filter is at most 320 dp wide: ${filter.width}", filter.width <= with(rule.density) { 320.dp.toPx() } + onePx())
        assertInsideContentPane("the filter", filter)
        if (layout == PaneLayout.TWO) {
            assertEquals("the navigation pane stays at 1/3", windowWidth() / 3f, bounds(NAV_PANE_TAG).width, onePx())
        }
    }

    private fun pressBack() {
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private fun navList() = rule.onNode(hasScrollAction() and hasAnyAncestor(hasTestTag(NAV_PANE_TAG)))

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

    private fun tapScrim() {
        rule.onNodeWithTag(SHEET_SCRIM_TAG).performTouchInput {
            down(topCenter)
            up()
        }
    }

    /** Frames until the composer is at least half way between the "+" and the window's width; the clock is paused. */
    private fun untilHalfWay(open: Boolean): Rect {
        val half = windowWidth() / 2f
        repeat(60) {
            oneFrame()
            val now = rule.surfaceBounds("Agregar tarea")
            if (now != null && (if (open) now.width >= half else now.width <= half)) return now
        }
        error("the composer is never half way")
    }

    @Test
    fun aFoldMidOpeningLeavesTheComposerOpenAndSettled() {
        launchRecreatable(journal)
        val before = file.readBytes()
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithContentDescription("Agregar").performClick()
        val cut = untilHalfWay(open = true)
        assertTrue("it is still opening: $cut", cut.width < windowWidth() - 1f)
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar al banco")

        recreateOneFrame(PaneLayout.TWO)
        val frames = List(30) { rule.surfaceBounds("Agregar tarea").also { oneFrame() } }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()

        assertPanes(PaneLayout.TWO)
        assertSheetWidth("Agregar tarea", PaneLayout.TWO)
        val rest = paneBounds("Agregar tarea")
        frames.forEachIndexed { i, frame -> assertEquals("it does not move after the fold (frame $i)", rest, frame) }
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).assertTextContains("llamar al banco")

        val closing = rule.eachFrame(change = ::tapScrim) { rule.surfaceBounds("Agregar tarea") }.filterNotNull()
        assertEquals("the composer closes", 0, count(COMPOSER_TEXT_TAG))
        val plus = plusBounds()
        assertEquals("into the + of the new form", plus.center.x, closing.last().center.x, 2f)
        assertEquals("into the + of the new form", plus.center.y, closing.last().center.y, 2f)
        assertTrue("with the morph", closing.any { it.width < rest.width * 0.75f && it.width > plus.width + 1f })
        assertArrayEquals("nothing was written", before, file.readBytes())
    }

    @Test
    fun aFoldMidClosingLeavesItClosed() {
        launchRecreatable(journal)
        val before = file.readBytes()
        rule.onNodeWithContentDescription("Agregar").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar al banco")
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        tapScrim()
        untilHalfWay(open = false)

        recreateOneFrame(PaneLayout.TWO)
        repeat(30) { i ->
            assertEquals("the composer is not there (frame $i)", null, rule.surfaceBounds("Agregar tarea"))
            assertEquals("nor its scrim (frame $i)", 0, count(SHEET_SCRIM_TAG))
            oneFrame()
        }
        rule.mainClock.autoAdvance = true
        assertPanes(PaneLayout.TWO)
        assertEquals(null, viewModel.composer.value)
        assertArrayEquals("nothing was written", before, file.readBytes())
    }

    /**
     * The "+" stays at the thumb's bottom corner: of the window in one pane, of the content pane in two panes, in either
     * handedness (ADR-211, spec 17 section 3.7). On two panes no rail control exists and the floating sidebar is shown.
     */
    private fun assertPlusPlace(next: PaneLayout, leftHanded: Boolean) {
        rule.waitForIdle()
        val plus = plusBounds()
        if (next == PaneLayout.TWO) {
            assertInsideContentPane("the +", plus)
            val content = bounds(CONTENT_PANE_TAG)
            val thumbSide = if (leftHanded) plus.center.x < content.center.x else plus.center.x > content.center.x
            assertTrue("two panes: the + is at the thumb's side of the content pane", thumbSide)
            assertTrue("two panes: the + is at the bottom of the content pane", plus.top >= content.center.y)
            assertEquals("two panes: no Filtros circle", 0, rule.onAllNodesWithContentDescription("Filtros").fetchSemanticsNodes().size)
            if (viewModel.sheetOpen.value) {
                // Under a sheet the sidebar is drawn and gives accessibility services nothing (ADR-204, review WR-01): its
                // pane, which always draws it, is there.
                assertEquals("two panes: the pane of the floating sidebar is shown", 1, count(NAV_PANE_TAG))
                assertEquals("two panes: under a sheet the sidebar has no nodes", 0, count(NAV_SIDEBAR_TAG))
            } else {
                assertEquals("two panes: the floating sidebar is shown", 1, count(NAV_SIDEBAR_TAG))
            }
        } else {
            val sameSide = if (leftHanded) plus.center.x < windowWidth() / 2f else plus.center.x > windowWidth() / 2f
            assertTrue("one pane: the + is at the thumb's side", sameSide)
            assertTrue("one pane: the + is at the bottom", plus.top >= rule.onRoot().fetchSemanticsNode().boundsInRoot.center.y)
            assertEquals("one pane: no sidebar", 0, count(NAV_SIDEBAR_TAG))
        }
    }

    /** The "Más" popover is absent: closed in the ViewModel and no pane titled "Más" is drawn (spec 17 section 6). */
    private fun assertMenuClosed(why: String) {
        rule.waitForIdle()
        assertFalse(why, viewModel.menuOpen.value)
        assertEquals("$why: no popover pane is drawn", 0, rule.onAllNodes(hasPaneTitle("Más")).fetchSemanticsNodes().size)
        assertEquals("$why: no popover row is drawn", 0, count(MORE_ENTRY_TAG))
    }

    /** The pill slot the capsule reports (one pane). */
    private fun capsulePillSlot(): Int? = rule.onNodeWithTag(SECTION_CAPSULE_TAG).fetchSemanticsNode().config.getOrNull(PillSlot)

    private fun theScreenIsKeptAndTheMenuIsClosedAcrossTheFlips(leftHanded: Boolean) {
        launchLines(journal, leftHanded = leftHanded)
        rule.runOnUiThread { viewModel.navigate(Screen.Entries(ListScreen.TERMINADAS)) }
        rule.waitForIdle()
        assertEquals("the pill is on Terminadas", 2, capsulePillSlot())
        // The popover opens from "Más" of the section capsule (spec 17 §3.2, D8).
        rule.onNode(hasContentDescription("Más") and hasAnyAncestor(hasTestTag(SECTION_CAPSULE_TAG))).performClick()
        rule.waitForIdle()
        assertTrue("the popover is open on one pane", viewModel.menuOpen.value)
        assertEquals("the popover is drawn", 1, rule.onAllNodes(hasPaneTitle("Más")).fetchSemanticsNodes().size)
        val before = file.readBytes()

        flip(PaneLayout.TWO)
        assertEquals(Screen.Entries(ListScreen.TERMINADAS), viewModel.screen.value)
        waitFor { !viewModel.menuOpen.value }
        assertMenuClosed("unfolding closes the popover: it does not exist on two panes")
        rule.onNodeWithTag(SHELL_TITLE_TAG).assertTextEquals("Terminadas")
        rule.onNodeWithTag(NAV_SCREEN_TAG_PREFIX + ListScreen.TERMINADAS.name).assertIsSelected()

        flip(PaneLayout.ONE)
        assertEquals(Screen.Entries(ListScreen.TERMINADAS), viewModel.screen.value)
        assertMenuClosed("back on one pane the popover starts closed")
        rule.onNodeWithTag(SHELL_TITLE_TAG).assertTextEquals("Terminadas")
        assertEquals("the pill is still on Terminadas", 2, capsulePillSlot())
        assertArrayEquals("a layout change writes nothing", before, file.readBytes())
    }

    @Test
    fun theScreenIsKeptAndTheMenuIsClosedAfterUnfoldingAndStaysClosedAfterFolding() =
        theScreenIsKeptAndTheMenuIsClosedAcrossTheFlips(leftHanded = false)

    @Test
    fun theScreenIsKeptAndTheMenuIsClosedAfterUnfoldingAndStaysClosedAfterFoldingLeftHanded() =
        theScreenIsKeptAndTheMenuIsClosedAcrossTheFlips(leftHanded = true)

    private fun theOpenFilterSheetStaysOpenAcrossTheFlips(leftHanded: Boolean) {
        launchLines(journal, leftHanded = leftHanded)
        val before = file.readBytes()
        assertPlusPlace(PaneLayout.ONE, leftHanded)
        rule.onNodeWithContentDescription("Filtros").performClick()
        waitFor { count(FILTER_APPLY_TAG) > 0 }
        rule.onNodeWithTag(FILTER_INCLUDE_TAG_PREFIX + "CASA").performClick()

        flip(PaneLayout.TWO)
        assertEquals("the filter sheet is still open", 1, count(FILTER_APPLY_TAG))
        rule.onNodeWithTag(FILTER_INCLUDE_TAG_PREFIX + "CASA").assertIsOn()
        assertFilterWidth(PaneLayout.TWO)
        assertPlusPlace(PaneLayout.TWO, leftHanded)

        flip(PaneLayout.ONE)
        assertEquals(1, count(FILTER_APPLY_TAG))
        rule.onNodeWithTag(FILTER_INCLUDE_TAG_PREFIX + "CASA").assertIsOn()
        assertFilterWidth(PaneLayout.ONE)
        assertPlusPlace(PaneLayout.ONE, leftHanded)
        assertArrayEquals("a layout change writes nothing", before, file.readBytes())
    }

    @Test
    fun theOpenFilterSheetAndThePlusPlaceSurviveTheFlip() = theOpenFilterSheetStaysOpenAcrossTheFlips(leftHanded = false)

    @Test
    fun theOpenFilterSheetAndThePlusPlaceSurviveTheFlipLeftHanded() = theOpenFilterSheetStaysOpenAcrossTheFlips(leftHanded = true)

    @Test
    fun theContentListKeepsItsScrollAndTheSidebarAppearsAcrossTheFlip() {
        launchLines(listOf("# 2026", "", dayHeading(day1)) + (1..40).map { "- [ ] tarea $it" })
        rule.onNodeWithTag(SHELL_LIST_TAG).performScrollToIndex(30)
        rule.waitForIdle()
        assertScrolledToRow30()

        flip(PaneLayout.TWO)
        assertScrolledToRow30()
        assertPlusPlace(PaneLayout.TWO, leftHanded = false)

        flip(PaneLayout.ONE)
        assertScrolledToRow30()
        assertPlusPlace(PaneLayout.ONE, leftHanded = false)
    }

    @Test
    fun theComposerTakesThePaneWidthUnfoldedAndTheWindowWidthFolded() {
        launchLines(journal)
        rule.onNodeWithContentDescription("Agregar").performClick()
        rule.waitUntil(5_000) { count(COMPOSER_TEXT_TAG) > 0 }
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar")
        assertSheetWidth("Agregar tarea", PaneLayout.ONE)

        flip(PaneLayout.TWO)
        assertSheetWidth("Agregar tarea", PaneLayout.TWO)
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).assertTextContains("llamar")

        flip(PaneLayout.ONE)
        assertSheetWidth("Agregar tarea", PaneLayout.ONE)
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).assertTextContains("llamar")
    }

    @Test
    fun theEditSheetKeepsItsTargetAndEditedTextAndFollowsThePaneWidth() {
        launchLines(journal)
        val before = file.readBytes()
        rule.onNodeWithText("suelta").performClick()
        rule.waitUntil(5_000) { count(EDIT_TEXT_TAG) > 0 }
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextClearance()
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextInput("suelta extra")
        val target = viewModel.editTarget.value
        assertEquals("suelta", target?.row?.text)

        flip(PaneLayout.TWO)
        assertEquals("the edit sheet is still open", 1, count(EDIT_TEXT_TAG))
        rule.onNodeWithTag(EDIT_TEXT_TAG).assertTextContains("suelta extra")
        assertEquals("the same edit target", target, viewModel.editTarget.value)
        assertSheetWidth("Guardar cambios", PaneLayout.TWO)

        flip(PaneLayout.ONE)
        assertEquals(1, count(EDIT_TEXT_TAG))
        rule.onNodeWithTag(EDIT_TEXT_TAG).assertTextContains("suelta extra")
        assertEquals("the same edit target", target, viewModel.editTarget.value)
        assertSheetWidth("Guardar cambios", PaneLayout.ONE)
        assertArrayEquals("a layout change writes nothing", before, file.readBytes())
    }

    @Test
    fun theFilterSheetKeepsItsChosenTagAndFollowsThePaneWidth() {
        launchLines(journal)
        val before = file.readBytes()
        rule.onNodeWithContentDescription("Filtros").performClick()
        waitFor { count(FILTER_APPLY_TAG) > 0 }
        rule.onNodeWithTag(FILTER_INCLUDE_TAG_PREFIX + "CASA").performClick()
        rule.onNodeWithTag(FILTER_INCLUDE_TAG_PREFIX + "CASA").assertIsOn()

        flip(PaneLayout.TWO)
        assertEquals("the filter sheet is still open", 1, count(FILTER_APPLY_TAG))
        rule.onNodeWithTag(FILTER_INCLUDE_TAG_PREFIX + "CASA").assertIsOn()
        assertFilterWidth(PaneLayout.TWO)

        flip(PaneLayout.ONE)
        assertEquals(1, count(FILTER_APPLY_TAG))
        rule.onNodeWithTag(FILTER_INCLUDE_TAG_PREFIX + "CASA").assertIsOn()
        assertFilterWidth(PaneLayout.ONE)
        assertTrue(
            "the chosen tag is a draft until Aplicar",
            !viewModel.views.value.getValue(ViewKey.OfList(ListScreen.PENDIENTES)).filter.isActive,
        )
        assertArrayEquals(before, file.readBytes())
    }

    @Test
    fun theTimeSheetOfTheSettingsSurvivesTheFlipAndBackReturnsToTheScreenTheyWereOpenedFrom() {
        launchLines(journal)
        val before = file.readBytes()
        rule.runOnUiThread {
            viewModel.navigate(Screen.Entries(ListScreen.NOTAS))
            viewModel.openSettings()
        }
        waitFor { count(SETTINGS_SCREEN_TAG) > 0 }
        rule.onNodeWithTag(SETTINGS_NOTIFICATION_TIME_TAG_PREFIX + "NIGHT").performScrollTo().performClick()
        waitFor { count(TIME_PICKER_SAVE_TAG) > 0 }

        flip(PaneLayout.TWO)
        assertEquals("still the settings", Screen.Settings, viewModel.screen.value)
        assertEquals(1, count(SETTINGS_SCREEN_TAG))
        assertEquals("the settings fill the content pane", bounds(CONTENT_PANE_TAG).width, bounds(SETTINGS_SCREEN_TAG).width, onePx())
        assertEquals("the time sheet is still open", 1, count(TIME_PICKER_SAVE_TAG))
        assertSheetWidth("Guardar hora", PaneLayout.TWO)

        flip(PaneLayout.ONE)
        assertEquals(Screen.Settings, viewModel.screen.value)
        assertEquals("the time sheet is still open", 1, count(TIME_PICKER_SAVE_TAG))
        assertSheetWidth("Guardar hora", PaneLayout.ONE)
        assertArrayEquals("a layout change writes nothing", before, file.readBytes())

        // Back closes the sheet first, then leaves the settings for the screen they were opened from.
        pressBack()
        waitFor { count(TIME_PICKER_SAVE_TAG) == 0 }
        assertEquals(Screen.Settings, viewModel.screen.value)
        pressBack()
        waitFor { viewModel.screen.value == Screen.Entries(ListScreen.NOTAS) }
        rule.onNodeWithTag(SHELL_TITLE_TAG).assertTextEquals("Notas")
    }

    @Test
    fun theWhatHappenedPanelSurvivesTheFlipWithItsContent() {
        launchLines(journal)
        // An editor outside the app rewrites the target line; the screen has not heard of it (no watcher event).
        val rewritten = journal.map { if (it == "- [ ] \$CASA: limpiar") "- [ ] \$CASA: limpiar editada" else it }
            .joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)
        file.writeBytes(rewritten)
        rule.onAllNodesWithContentDescription("Marcar como hecha")[0].performClick()
        waitFor { countText("Ver qué pasó") > 0 }
        rule.onNodeWithText("Ver qué pasó").performClick()
        waitFor { countText("Qué se intentó") > 0 }

        flip(PaneLayout.TWO)
        assertTrue("the panel is still open", viewModel.discardOpen.value)
        rule.onNodeWithText("Qué se intentó").assertIsDisplayed()
        rule.onNodeWithText("Como estaba").assertExists()
        rule.onNodeWithText("Como está ahora").assertExists()
        assertInsideContentPane("the panel", paneBounds("Ver qué pasó"))

        flip(PaneLayout.ONE)
        assertTrue(viewModel.discardOpen.value)
        rule.onNodeWithText("Qué se intentó").assertIsDisplayed()
        rule.onNodeWithText("Como está ahora").assertExists()
        assertArrayEquals("nothing was written over the external edit", rewritten, file.readBytes())
    }

    @Test
    fun theDayViewStaysAcrossTheFlipAndItsRowIsSelectedInThePanelWhenUnfolded() {
        layout = PaneLayout.TWO
        launchLines(journal)
        val before = file.readBytes()
        rule.runOnUiThread { viewModel.navigate(Screen.Day(day1)) }
        waitFor { viewModel.screen.value == Screen.Day(day1) && viewModel.content.value != null }
        val label = viewModel.dateLabel(day1)
        rule.onNodeWithTag(SHELL_TITLE_TAG).assertTextEquals(label)
        rule.onNodeWithText("limpiar").assertIsDisplayed()

        assertEquals("no pill in the sidebar on a day", false, pillVisible(NAV_SCREEN_ROWS_TAG))

        flip(PaneLayout.ONE)
        assertEquals(Screen.Day(day1), viewModel.screen.value)
        rule.onNodeWithTag(SHELL_TITLE_TAG).assertTextEquals(label)
        rule.onNodeWithText("limpiar").assertIsDisplayed()
        // On one pane the rows start under the circles' room (ADR-247), so the last one is scrolled to.
        rule.onNodeWithTag(SHELL_LIST_TAG).performScrollToNode(hasText("suelta"))
        rule.onNodeWithText("suelta").assertIsDisplayed()
        // A swipe back to the top brings back the controls the scroll hid.
        rule.onNodeWithTag(SHELL_LIST_TAG).performTouchInput { swipeDown() }
        rule.waitForIdle()
        // A fold on the day view shows no pill in the capsule either (spec 17 §3.5).
        assertEquals("no pill in the capsule on a day", false, pillVisible(SECTION_CAPSULE_TAG))

        flip(PaneLayout.TWO)
        assertEquals(Screen.Day(day1), viewModel.screen.value)
        rule.onNodeWithTag(SHELL_TITLE_TAG).assertTextEquals(label)
        assertEquals("still no pill in the sidebar", false, pillVisible(NAV_SCREEN_ROWS_TAG))
        navList().performScrollToNode(hasTestTag(NAV_DAY_TAG_PREFIX + day1))
        rule.waitForIdle()
        rule.onNodeWithTag(NAV_DAY_TAG_PREFIX + day1).assertIsSelected()
        assertArrayEquals("a layout change writes nothing", before, file.readBytes())
    }

    /** A day that grew out of its cell is at rest from the first frame of a fold and an unfold, and goes back to the cell. */
    @Test
    fun aDayTappedOnTheCalendarStaysAcrossTheFlipAndGoesBackToItsCell() {
        layout = PaneLayout.TWO
        launchRecreatable(journal)
        navList().performScrollToNode(hasTestTag(NAV_DAY_TAG_PREFIX + day1))
        rule.onNodeWithTag(NAV_DAY_TAG_PREFIX + day1).performClick()
        rule.waitForIdle()
        val label = viewModel.dateLabel(day1)
        rule.onNodeWithTag(SHELL_TITLE_TAG).assertTextEquals(label)

        for (next in listOf(PaneLayout.ONE, PaneLayout.TWO)) {
            rule.mainClock.autoAdvance = false
            recreateOneFrame(next)
            repeat(20) { i ->
                rule.onNodeWithTag(SHELL_TITLE_TAG).assertTextEquals(label)
                assertEquals("it fills its pane (frame $i)", bounds(CONTENT_PANE_TAG), bounds(SHELL_LIST_TAG))
                oneFrame()
            }
            rule.mainClock.autoAdvance = true
            assertPanes(next)
        }
        navList().performScrollToNode(hasTestTag(NAV_DAY_TAG_PREFIX + day1))
        val cell = bounds(NAV_DAY_TAG_PREFIX + day1)
        val day = hasTestTag(SHELL_LIST_TAG) and hasAnyDescendant(hasTestTag(SHELL_TITLE_TAG) and hasText(label))
        val closing = rule.eachFrame(
            change = { rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() } },
            read = { rule.onAllNodes(day).fetchSemanticsNodes().firstOrNull { it.layoutInfo.isPlaced }?.boundsInRoot },
        )
        assertBounds("it goes back to its cell", cell, closing.mapNotNull { it }.last(), tolerance = 2f)
        assertEquals(Screen.Home, viewModel.screen.value)
    }

    @Test
    fun theCalendarOpensOnTheMonthOfTheDayShownAfterTheFlipAndItsCellIsSelected() {
        val november = LocalDate.of(2026, 11, 28)
        layout = PaneLayout.TWO
        launchLines(
            listOf(
                "# 2026", "",
                dayHeading(november), "- [ ] de noviembre", "",
                dayHeading(day1), "- [ ] de diciembre",
            ),
        )
        // The panel opened on the newest month, December; the day shown is in November.
        rule.runOnUiThread { viewModel.navigate(Screen.Day(november)) }
        waitFor { viewModel.screen.value == Screen.Day(november) && viewModel.content.value != null }

        flip(PaneLayout.ONE)
        flip(PaneLayout.TWO)

        navList().performScrollToNode(hasTestTag(NAV_DAY_TAG_PREFIX + november))
        rule.waitForIdle()
        rule.onNodeWithTag(NAV_DAY_TAG_PREFIX + november).assertIsSelected()
        assertEquals("the calendar shows November, not December", 0, count(NAV_DAY_TAG_PREFIX + day1))
    }

    @Test
    fun theFilterAndGroupModeOfEachScreenSurviveTheFlip() {
        layout = PaneLayout.TWO
        launchLines(journal)
        val before = file.readBytes()
        rule.runOnUiThread {
            viewModel.navigate(Screen.Entries(ListScreen.TERMINADAS))
            viewModel.applyView(TagFilter(included = setOf("CASA")), grouped = true)
            viewModel.navigate(Screen.Home)
            viewModel.applyView(TagFilter(included = setOf("TRABAJO")), grouped = false)
            viewModel.navigate(Screen.Entries(ListScreen.TERMINADAS))
        }
        waitFor { viewModel.content.value?.sections != null && countText("lavar") > 0 }
        assertEquals("only the CASA entry of Terminadas", 0, countText("enviar"))

        flip(PaneLayout.ONE)
        assertEquals(Screen.Entries(ListScreen.TERMINADAS), viewModel.screen.value)
        assertEquals("the chip row of the filter is shown", 1, count(ACTIVE_FILTER_ROW_TAG))
        assertTrue("Terminadas is still grouped by tag", viewModel.content.value?.sections != null)
        rule.onNodeWithText("lavar").assertIsDisplayed()
        assertEquals(0, countText("enviar"))

        rule.runOnUiThread { viewModel.navigate(Screen.Home) }
        waitFor { countText("informe") > 0 }
        assertEquals("Pendientes keeps its own filter", 1, count(ACTIVE_FILTER_ROW_TAG))
        rule.onNodeWithText("informe").assertIsDisplayed()
        assertEquals("the CASA entry is filtered out of Pendientes", 0, countText("limpiar"))
        assertTrue("Pendientes is not grouped", viewModel.content.value?.sections == null)

        flip(PaneLayout.TWO)
        assertEquals(1, count(ACTIVE_FILTER_ROW_TAG))
        rule.onNodeWithText("informe").assertIsDisplayed()
        assertEquals(0, countText("limpiar"))
        assertArrayEquals("a layout change writes nothing", before, file.readBytes())
    }

    private fun views() = viewModel.views.value

    @Test
    fun theDayOfEachListSurvivesTheFlipWithItsChipAndNothingIsWritten() {
        layout = PaneLayout.TWO
        launchLines(journal)
        val before = file.readBytes()
        rule.runOnUiThread {
            viewModel.navigate(Screen.Entries(ListScreen.TERMINADAS))
            viewModel.applyView(TagFilter(included = setOf("CASA")), DayFilter.Yesterday, grouped = true)
            viewModel.navigate(Screen.Home)
            viewModel.applyView(TagFilter(included = setOf("TRABAJO")), DayFilter.LastSevenDays, grouped = false)
            viewModel.navigate(Screen.Entries(ListScreen.TERMINADAS))
        }
        waitFor { viewModel.content.value?.sections != null && countText("lavar") > 0 }
        assertEquals("only the CASA entry of Terminadas", 0, countText("enviar"))
        rule.onNodeWithTag(ACTIVE_DAY_CHIP_TAG).assertTextContains("Ayer")

        flip(PaneLayout.ONE)
        assertEquals(DayFilter.Yesterday, views().getValue(ViewKey.OfList(ListScreen.TERMINADAS)).days)
        assertEquals("the day chip of the list shown", 1, count(ACTIVE_DAY_CHIP_TAG))
        rule.onNodeWithTag(ACTIVE_DAY_CHIP_TAG).assertTextContains("Ayer")
        rule.onNodeWithText("lavar").assertIsDisplayed()
        assertEquals(0, countText("enviar"))

        rule.runOnUiThread { viewModel.navigate(Screen.Home) }
        waitFor { countText("informe") > 0 }
        assertEquals("Pendientes has its own day", 1, count(ACTIVE_DAY_CHIP_TAG))
        rule.onNodeWithTag(ACTIVE_DAY_CHIP_TAG).assertTextContains("Últimos 7 días")
        assertEquals(0, countText("limpiar"))

        flip(PaneLayout.TWO)
        assertEquals(DayFilter.LastSevenDays, views().getValue(ViewKey.OfList(ListScreen.PENDIENTES)).days)
        assertEquals(DayFilter.Yesterday, views().getValue(ViewKey.OfList(ListScreen.TERMINADAS)).days)
        assertNull("Notas never had one", views().getValue(ViewKey.OfList(ListScreen.NOTAS)).days)
        rule.onNodeWithTag(ACTIVE_DAY_CHIP_TAG).assertTextContains("Últimos 7 días")
        rule.onNodeWithText("informe").assertIsDisplayed()
        assertArrayEquals("a layout change writes nothing", before, file.readBytes())
    }

    @Test
    fun theDayChosenInTheOpenPopoverSurvivesTheFlipBothWaysButNotTheTapThatWasWaiting() {
        launchLines(journal)
        val before = file.readBytes()
        val toggle = FILTER_DAY_TAG_PREFIX + DAY_CALENDAR_TOGGLE_TAG
        val cell = DAY_RANGE_DAY_TAG_PREFIX + day1
        rule.onNodeWithContentDescription("Filtros").performClick()
        waitFor { count(FILTER_APPLY_TAG) > 0 }
        rule.onNodeWithTag(toggle).performScrollTo().performClick()
        waitFor { count(cell) > 0 }
        rule.onNodeWithTag(cell).performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(DAY_RANGE_HINT_TAG).assertTextEquals("Toca otro día para completar el rango.")

        flip(PaneLayout.TWO)
        assertEquals("the popover is still open", 1, count(FILTER_APPLY_TAG))
        rule.onNodeWithTag(cell).performScrollTo()
        assertTrue("the chosen day is still chosen", rule.onNodeWithTag(cell).fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single().endsWith("seleccionado"))
        rule.onNodeWithTag(DAY_RANGE_HINT_TAG).assertTextEquals("Toca un día; toca otro para elegir un rango.")

        // A tap now is a first tap, not the second one of the range that was waiting before the fold.
        rule.onNodeWithTag(cell).performClick()
        rule.onNodeWithTag(DAY_RANGE_HINT_TAG).assertTextEquals("Toca otro día para completar el rango.")

        flip(PaneLayout.ONE)
        assertEquals(1, count(FILTER_APPLY_TAG))
        assertTrue("still chosen after folding", rule.onNodeWithTag(cell).fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single().endsWith("seleccionado"))
        rule.onNodeWithTag(DAY_RANGE_HINT_TAG).assertTextEquals("Toca un día; toca otro para elegir un rango.")
        assertNull("the choice is a draft until Aplicar", views().getValue(ViewKey.OfList(ListScreen.PENDIENTES)).days)

        rule.onNodeWithTag(FILTER_APPLY_TAG).performScrollTo().performClick()
        waitFor { count(FILTER_APPLY_TAG) == 0 }
        assertEquals(DayFilter.Range(day1, day1), views().getValue(ViewKey.OfList(ListScreen.PENDIENTES)).days)
        assertArrayEquals(before, file.readBytes())
    }

    @Test
    fun leftHandedModeKeepsItsMirroredLayoutAcrossTheFlip() {
        launchLines(journal, leftHanded = true)
        val before = file.readBytes()
        assertTrue("one pane: the + is in the start half of the window", plusBounds().center.x < windowWidth() / 2f)

        flip(PaneLayout.TWO)
        val content = bounds(CONTENT_PANE_TAG)
        val nav = bounds(NAV_PANE_TAG)
        assertTrue("left-handed: the content is at the start and the panel at the end", content.left < nav.left)
        assertEquals("the content keeps 2/3", windowWidth() * 2f / 3f, content.width, onePx())
        assertInsideContentPane("the +", plusBounds())
        assertTrue("two panes: the + is at the start of the content pane", plusBounds().center.x < content.center.x)

        flip(PaneLayout.ONE)
        assertTrue("one pane again: the + is in the start half of the window", plusBounds().center.x < windowWidth() / 2f)
        assertArrayEquals("a layout change writes nothing", before, file.readBytes())
    }

    @Test
    fun leftHandedModeKeepsTheScrollPositionAcrossTheFlip() {
        launchLines(listOf("# 2026", "", dayHeading(day1)) + (1..40).map { "- [ ] tarea $it" }, leftHanded = true)
        rule.onNodeWithTag(SHELL_LIST_TAG).performScrollToIndex(30)
        rule.waitForIdle()
        assertScrolledToRow30()

        flip(PaneLayout.TWO)
        assertScrolledToRow30()

        flip(PaneLayout.ONE)
        assertScrolledToRow30()
    }

    @Test
    fun aSwipeInProgressWhenTheLayoutChangesIsCancelledWithoutWritingAndTheRowReturnsToRest() {
        layout = PaneLayout.TWO
        launchLines(journal)
        val before = file.readBytes()
        val list = rule.onNodeWithTag(SHELL_LIST_TAG)
        val listBounds = list.fetchSemanticsNode().boundsInRoot
        val width = listBounds.width
        val y = rule.onNodeWithText("suelta").fetchSemanticsNode().boundsInRoot.center.y - listBounds.top
        val atRest = rule.onNodeWithText("suelta").fetchSemanticsNode().boundsInRoot.left - listBounds.left

        // A right swipe held past the commit threshold: released here it would migrate the task (T-05-19).
        list.performTouchInput { down(Offset(0.2f * width, y)) }
        list.performTouchInput { moveBy(Offset(0.6f * width, 0f)) }
        rule.waitForIdle()
        val held = rule.onNodeWithText("suelta").fetchSemanticsNode().boundsInRoot.left - listBounds.left
        assertTrue("the row followed the finger past the threshold: $held from $atRest", held > atRest + 0.4f * width)

        // The window changes without recreation (a fold): the layout and the configuration width change together.
        rule.runOnUiThread {
            layout = PaneLayout.ONE
            configWidthDp = 411
        }
        rule.waitForIdle()
        rule.onNodeWithTag(SHELL_LIST_TAG).performTouchInput { up() }
        rule.waitForIdle()
        Thread.sleep(300)
        rule.waitForIdle()

        assertArrayEquals("the interrupted swipe wrote nothing", before, file.readBytes())
        assertEquals("nothing to undo: no write was started", 0, container.undoStack.size)
        val newList = rule.onNodeWithTag(SHELL_LIST_TAG).fetchSemanticsNode().boundsInRoot
        val rested = rule.onNodeWithText("suelta").fetchSemanticsNode().boundsInRoot.left - newList.left
        assertEquals("the row returned to rest", atRest, rested, onePx())
    }

    @Test
    fun theRitualShowsTheSameFirstCardAfterTheFlipAndNothingIsWritten() {
        val ritualJournal = listOf(
            "# 2026", "",
            dayHeading(LocalDate.of(2026, 11, 28)), "- [ ] vieja", "",
            dayHeading(LocalDate.of(2026, 11, 30)), "- [ ] media", "",
            dayHeading(day1), "- [ ] reciente", "",
            dayHeading(today), "- [ ] hoy",
        )
        launchLines(ritualJournal)
        val before = file.readBytes()
        rule.runOnUiThread { viewModel.openRitual() }
        waitFor { count(RITUAL_CARD_TAG) > 0 }
        rule.onNodeWithText("reciente").assertIsDisplayed()

        flip(PaneLayout.TWO)
        waitFor { count(RITUAL_CARD_TAG) > 0 }
        assertEquals(Screen.Ritual, viewModel.screen.value)
        rule.onNodeWithText("reciente").assertIsDisplayed()
        assertEquals("only the first card is shown", 0, countText("media"))
        assertInsideContentPane("the ritual card", bounds(RITUAL_CARD_TAG))

        flip(PaneLayout.ONE)
        waitFor { count(RITUAL_CARD_TAG) > 0 }
        assertEquals(Screen.Ritual, viewModel.screen.value)
        rule.onNodeWithText("reciente").assertIsDisplayed()
        assertEquals(0, countText("media"))
        assertArrayEquals("no decision was written and none was lost", before, file.readBytes())
    }

    @Test
    fun theUndoNoticeSurvivesTheFlipAndDeshacerRestoresTheBytes() {
        launchLines(journal)
        val original = file.readBytes()
        rule.onAllNodesWithContentDescription("Marcar como hecha")[0].performClick()
        waitFor { countText("Tarea completada") > 0 }
        val written = file.readBytes()
        assertTrue("the circle tap wrote", !written.contentEquals(original))

        flip(PaneLayout.TWO)
        assertEquals("the notice is still shown", 1, countText("Tarea completada"))
        rule.onNodeWithText("Deshacer").assertIsDisplayed()
        assertInsideContentPane("the undo notice", rule.onNodeWithText("Deshacer").fetchSemanticsNode().boundsInRoot)
        assertEquals(1, container.undoStack.size)

        flip(PaneLayout.ONE)
        assertEquals(1, countText("Tarea completada"))
        rule.onNodeWithText("Deshacer").assertIsDisplayed()
        assertArrayEquals("the fold wrote nothing", written, file.readBytes())

        rule.onNodeWithText("Deshacer").performClick()
        waitFor { file.readBytes().contentEquals(original) }
        assertEquals(0, container.undoStack.size)
    }

    @Test
    fun theUndoStackSurvivesTheFlipSoTwoDeshacerRestoreTheOriginalBytes() {
        launchLines(journal)
        val original = file.readBytes()
        rule.onAllNodesWithContentDescription("Marcar como hecha")[0].performClick()
        waitFor { container.undoStack.size == 1 && rule.onAllNodesWithContentDescription("Marcar como hecha").fetchSemanticsNodes().size == 2 }
        rule.onAllNodesWithContentDescription("Marcar como hecha")[0].performClick()
        waitFor { container.undoStack.size == 2 }
        val written = file.readBytes()

        flip(PaneLayout.TWO)
        flip(PaneLayout.ONE)
        assertEquals("both entries are still on the stack", 2, container.undoStack.size)
        assertArrayEquals("the folds wrote nothing", written, file.readBytes())

        rule.onNodeWithText("Deshacer").performClick()
        waitFor { container.undoStack.size == 1 && countText("Deshacer") > 0 }
        // The offer that follows an undo takes a tap once it has been shown for the double-tap time (ADR-251 (a)).
        rule.mainClock.advanceTimeBy(android.view.ViewConfiguration.getDoubleTapTimeout().toLong())
        rule.onNodeWithText("Deshacer").performClick()
        waitFor { container.undoStack.size == 0 && file.readBytes().contentEquals(original) }
    }

    private fun plusBounds(): Rect = rule.onNodeWithContentDescription("Agregar").fetchSemanticsNode().boundsInRoot

    // ---- Spec 17 §3.5 and §6 (NAV-18): the section, the pill and the popover across a fold ----

    /** The pill slot the sidebar's "Pantallas" rows report (two panes). */
    private fun sidebarPillSlot(): Int? = rule.onNodeWithTag(NAV_SCREEN_ROWS_TAG).fetchSemanticsNode().config.getOrNull(PillSlot)

    /**
     * Changes the window to [next] with the clock paused and runs frames until [tag] (the new form's pill holder) is
     * composed; returns how many frames that took. The pill is then read on the first frame the new form is drawn.
     */
    private fun firstFrameOf(next: PaneLayout, tag: String): Int {
        rule.mainClock.autoAdvance = false
        rule.runOnUiThread {
            layout = next
            Snapshot.sendApplyNotifications()
        }
        var frames = 0
        while (count(tag) == 0) {
            check(frames < 5) { "the new form was not composed within 5 frames" }
            rule.mainClock.advanceTimeByFrame()
            frames++
        }
        return frames
    }

    private fun resumeClock() {
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
    }

    @Test
    fun thePillIsAlreadyOnTheActiveSectionAfterUnfoldingAndFolding() {
        launchLines(journal)
        rule.runOnUiThread { viewModel.navigate(Screen.Entries(ListScreen.CANCELADAS)) }
        rule.waitForIdle()
        assertEquals("one pane: Canceladas puts the pill on Más", 3, capsulePillSlot())
        val before = file.readBytes()

        // Unfold: on the first frame the sidebar is drawn, its pill is already on Canceladas (rank 3 of Pantallas), with no
        // travel from another row (the state is created on the active slot, SectionIndicatorTest).
        val unfoldFrames = firstFrameOf(PaneLayout.TWO, NAV_SCREEN_ROWS_TAG)
        assertEquals("the sidebar is drawn on the first frame", 1, unfoldFrames)
        assertEquals("first sidebar frame: the pill is on Canceladas", 3, sidebarPillSlot())
        assertEquals(true, pillVisible(NAV_SCREEN_ROWS_TAG))
        resumeClock()
        // The Activity recreation of the unfold (ADR-232 (e): the change of form is immediate).
        emulateSaveAndRestore()
        assertPanes(PaneLayout.TWO)
        assertEquals("after the recreation the pill is still on Canceladas", 3, sidebarPillSlot())
        rule.onNodeWithTag(NAV_SCREEN_TAG_PREFIX + ListScreen.CANCELADAS.name).assertIsSelected()

        // Fold back: the capsule's first frame has the pill on Más again.
        val foldFrames = firstFrameOf(PaneLayout.ONE, SECTION_CAPSULE_TAG)
        assertEquals("the capsule is drawn on the first frame", 1, foldFrames)
        assertEquals("first capsule frame: the pill is on Más", 3, capsulePillSlot())
        assertEquals(true, pillVisible(SECTION_CAPSULE_TAG))
        resumeClock()
        emulateSaveAndRestore()
        assertPanes(PaneLayout.ONE)
        assertEquals(3, capsulePillSlot())
        assertEquals(
            "Más still says Canceladas",
            "Canceladas",
            rule.onNode(hasContentDescription("Más") and hasAnyAncestor(hasTestTag(SECTION_CAPSULE_TAG))).fetchSemanticsNode()
                .config.getOrNull(SemanticsProperties.StateDescription),
        )
        assertEquals(Screen.Entries(ListScreen.CANCELADAS), viewModel.screen.value)
        assertArrayEquals("a fold writes nothing", before, file.readBytes())
    }

    @Test
    fun theOpenPopoverIsRemovedOnUnfoldingAndStartsClosedOnFolding() {
        launchLines(journal + (1..40).map { "- [ ] tarea $it" })
        rule.runOnUiThread { viewModel.applyView(TagFilter(excluded = setOf("TRABAJO")), grouped = false) }
        waitFor { count(ACTIVE_FILTER_ROW_TAG) > 0 }
        val filtered = viewModel.views.value[ViewKey.OfList(ListScreen.PENDIENTES)]
        assertTrue("Pendientes is filtered", filtered?.filter?.isActive == true)
        // Scrolled down (item 30), then a short drag back up shows the controls again (spec 17 §3.4) with row 30 still in view.
        rule.onNodeWithTag(SHELL_LIST_TAG).performScrollToIndex(30)
        rule.waitForIdle()
        rule.onNodeWithTag(SHELL_LIST_TAG).performTouchInput {
            swipe(Offset(centerX, centerY), Offset(centerX, centerY + 80.dp.toPx()), durationMillis = 300)
        }
        rule.waitForIdle()
        assertScrolledToRow30()
        assertEquals("the controls are shown", 1, count(SECTION_CAPSULE_TAG))
        rule.onNode(hasContentDescription("Más") and hasAnyAncestor(hasTestTag(SECTION_CAPSULE_TAG))).performClick()
        rule.waitForIdle()
        assertTrue("the popover is open", viewModel.menuOpen.value)
        val before = file.readBytes()

        flip(PaneLayout.TWO)
        waitFor { !viewModel.menuOpen.value }
        assertMenuClosed("unfolding removes the popover")
        assertEquals("the section is kept", Screen.Home, viewModel.screen.value)
        assertScrolledToRow30()
        assertEquals("the filter is kept", filtered, viewModel.views.value[ViewKey.OfList(ListScreen.PENDIENTES)])

        flip(PaneLayout.ONE)
        assertMenuClosed("back on one pane the popover starts closed")
        assertEquals(Screen.Home, viewModel.screen.value)
        assertScrolledToRow30()
        assertEquals(filtered, viewModel.views.value[ViewKey.OfList(ListScreen.PENDIENTES)])
        assertEquals("the capsule is back with the pill on Pendientes", 0, capsulePillSlot())
        assertArrayEquals("a fold writes nothing", before, file.readBytes())
    }

    @Test
    fun aFlipWhileTheFileReloadsWithPreviousContentLandsThePillOnTheActiveSection() {
        val ops = GatedReadFileOps()
        launchLines(journal, ops = ops)
        rule.runOnUiThread { viewModel.navigate(Screen.Entries(ListScreen.NOTAS)) }
        waitFor { countText("nota") > 0 }
        assertEquals("one pane: the pill is on Notas", 1, capsulePillSlot())

        // Another app adds a note and the app re-reads the file; the read is held, so the reload is still running.
        ops.hold(Paths.get(file.absolutePath))
        val external = (journal + "- nota nueva").joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)
        file.writeBytes(external)
        val reload = thread { runBlocking { container.repository.refresh() } }
        assertTrue("the reload is held", ops.awaitHeld())

        flip(PaneLayout.TWO)
        assertEquals(Screen.Entries(ListScreen.NOTAS), viewModel.screen.value)
        assertEquals("no state card while the file reloads", 0, count(STATE_CARD_TAG))
        rule.onNodeWithText("nota").assertIsDisplayed()
        assertEquals("the previous content is shown until the reload ends", 0, countText("nota nueva"))
        assertEquals("the pill is on Notas (rank 4 of Pantallas)", 4, sidebarPillSlot())

        ops.release()
        reload.join(10_000)
        waitFor { countText("nota nueva") > 0 }
        assertEquals("once the content is shown the pill is on Notas", 4, sidebarPillSlot())
        assertEquals(true, pillVisible(NAV_SCREEN_ROWS_TAG))
        rule.onNodeWithTag(NAV_SCREEN_TAG_PREFIX + ListScreen.NOTAS.name).assertIsSelected()
        assertEquals(0, count(STATE_CARD_TAG))

        flip(PaneLayout.ONE)
        assertEquals("back on one pane the pill is on Notas", 1, capsulePillSlot())
        assertEquals(Screen.Entries(ListScreen.NOTAS), viewModel.screen.value)
        assertArrayEquals("the app wrote nothing: the file is what the other app wrote", external, file.readBytes())
        assertEquals("nothing to undo", 0, container.undoStack.size)
    }
}
