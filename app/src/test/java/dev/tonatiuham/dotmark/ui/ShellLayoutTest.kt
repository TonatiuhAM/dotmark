package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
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
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.ui.filter.FILTER_APPLY_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.layout.listBottomPadding
import dev.tonatiuham.dotmark.ui.nav.MORE_ENTRY_TAG
import dev.tonatiuham.dotmark.ui.nav.PillSlot
import dev.tonatiuham.dotmark.ui.nav.SECTION_CAPSULE_TAG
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
 * LAY-01..03, VIEW-01/02 and NOTE-01 under Robolectric: the closed-fold shell, the section capsule, the "Más" popover
 * (spec 17 §3.2, D8; its own cases are in MorePopoverTest), back, and the hide-on-scroll of the controls. The one-pane frame has
 * the two glass circles Configuración and Filtros (spec 17 §3.2, D12, ADR-231, ADR-232) and, at the bottom on the thumb
 * side, the section capsule 18 dp from the edge with the "+" 12 dp below it at its own 16 dp margin, all on the
 * same vertical axis (D14, ADR-234). The default Robolectric window is 320 x 470 dp with no system-bar insets, so `listTop` is 0 and the circles are in the TOP
 * band (`controlsPlacement`): 470 >= 0 + 168 + 292.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ShellLayoutTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private lateinit var file: File

    private fun launch(rows: Int = 3): AppViewModel {
        val lines = listOf("# 2026", "", dayHeading(LocalDate.of(2026, 12, 1))) + (1..rows).map { "- [ ] tarea $it" }
        return launchBytes(lines.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8))
    }

    private fun launchBytes(bytes: ByteArray): AppViewModel {
        file = folder.newFile("bujo.md")
        file.writeBytes(bytes)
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

    /** The rows of the "Más" popover: Migradas, Canceladas and "Ritual de migración" (spec 17 §3.2). */
    private fun popoverRows() = rule.onAllNodesWithTag(MORE_ENTRY_TAG)

    private val inCapsule = hasAnyAncestor(hasTestTag(SECTION_CAPSULE_TAG))

    /** A segment of the capsule, by its spoken name. */
    private fun segment(name: String): SemanticsNodeInteraction = rule.onNode(hasContentDescription(name) and inCapsule)

    /** "Más" opens the popover (D8). */
    private fun openMore() {
        segment("Más").performClick()
        rule.waitForIdle()
    }

    private fun tap(name: String) {
        segment(name).performClick()
        rule.waitForIdle()
    }

    private fun capsule(): Rect = rule.onNodeWithTag(SECTION_CAPSULE_TAG).fetchSemanticsNode().boundsInRoot

    private fun capsuleCount(): Int = rule.onAllNodesWithTag(SECTION_CAPSULE_TAG).fetchSemanticsNodes().size

    private fun reportedPillSlot(): Int? = rule.onNodeWithTag(SECTION_CAPSULE_TAG).fetchSemanticsNode().config.getOrNull(PillSlot)

    private fun top(description: String): Float = bounds(description).top

    private fun bounds(description: String): Rect =
        rule.onNodeWithContentDescription(description).fetchSemanticsNode().boundsInRoot

    private fun descriptionCount(description: String): Int =
        rule.onAllNodesWithContentDescription(description).fetchSemanticsNodes().size

    private fun window(): Rect = rule.onRoot().fetchSemanticsNode().boundsInRoot

    private fun dp(value: Float): Float = with(rule.density) { value.dp.toPx() }

    /** The list's scroll range as its semantics report it: 0 when it cannot scroll, above 0 when it can (an estimate). */
    private fun listMaxScroll(): Float =
        rule.onNodeWithTag(SHELL_LIST_TAG).fetchSemanticsNode().config.getOrNull(SemanticsProperties.VerticalScrollAxisRange)
            ?.maxValue?.invoke() ?: 0f

    /** The two circles of the one-pane frame, top to bottom (spec 17 §3.2). */
    private val circles = listOf("Configuración", "Filtros")

    /** The capsule's four segments, top to bottom (D14); none of these names is a control anywhere else on one pane. */
    private val segments = listOf("Pendientes", "Notas", "Terminadas", "Más")

    /** The bottom stack: the capsule's segments, then the "+". */
    private val bottomStack = segments + "Agregar"

    /** Every floating control of the one-pane frame. */
    private val controls = circles + bottomStack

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

    private fun assertControlsShown() = controls.forEach { rule.onNodeWithContentDescription(it).assertIsDisplayed() }

    private fun assertControlsHidden() {
        controls.forEach { rule.onNodeWithContentDescription(it).assertDoesNotExist() }
        assertEquals("the capsule is hidden", 0, capsuleCount())
    }

    @Test
    fun opensOnPendientesWithTheCirclesUnderTheTitleAndTheCapsuleAboveTheAddButton() {
        launch()
        title().assertTextEquals("Pendientes")
        controls.forEach { rule.onNodeWithContentDescription(it).assertIsDisplayed() }
        val tops = (circles + listOf("Pendientes", "Agregar")).map(::top)
        assertEquals("Configuración, Filtros, then the capsule and the + below it", tops.sorted(), tops)
        assertEquals("the capsule's segments are in their order", segments.map(::top).sorted(), segments.map(::top))
    }

    @Test
    fun theListFillsTheWindowWithTheCirclesAtTheTopEndAndTheCapsuleAndThePlusAtTheBottomEnd() {
        // Spec 14 section 3.1 and spec 17 §3.2: the list takes the whole window (no top or bottom bar); the circles sit at
        // the top end under the title and the capsule and the "+" at the bottom end, the "+" below the capsule.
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
        val capsule = capsule()
        assertTrue("the capsule is in the end half of the window", capsule.left >= window.center.x)
        assertTrue("the capsule's center is in the lower half of the window", capsule.center.y >= window.center.y)
        val plus = bounds("Agregar")
        assertTrue("the + is the lowest control", plus.top >= capsule.bottom)
        // ADR-222 (d), ADR-234: the "+" keeps its 56 dp size and its 16 dp margins.
        assertEquals("the + is 56 dp wide", dp(56f), plus.width, 0.5f)
        assertEquals("the + is 56 dp tall", dp(56f), plus.height, 0.5f)
        assertEquals("the + is 16 dp from the end edge", window.right - dp(16f), plus.right, 0.5f)
        assertEquals("the + is 16 dp from the bottom edge", window.bottom - dp(16f), plus.bottom, 0.5f)
    }

    @Test
    fun theCapsuleIsEighteenDpFromTheEndEdgeTwelveDpAboveThePlusAndThereIsNoPantallasButton() {
        // Spec 17 §3.1, §3.2, D14, ADR-234: the capsule 18 dp from the edge, its bottom 12 dp above the "+"'s top, the "+"
        // on its 16 dp margin; the ≡ "Pantallas" button is gone.
        launch()
        val window = window()
        val capsule = capsule()
        val plus = bounds("Agregar")
        assertEquals("the capsule is 52 dp wide", dp(52f), capsule.width, 0.5f)
        assertEquals("the capsule is 208 dp tall", dp(208f), capsule.height, 0.5f)
        assertEquals("the capsule is 18 dp from the end edge", window.right - dp(18f), capsule.right, 0.5f)
        assertEquals("the + is 16 dp from the end edge", window.right - dp(16f), plus.right, 0.5f)
        assertEquals("12 dp between the capsule and the +", dp(12f), plus.top - capsule.bottom, 0.5f)
        assertEquals("no control is named Pantallas", 0, descriptionCount("Pantallas"))
    }

    @Test
    fun theCirclesAre52dpTwelveDpApartEighteenDpFromTheEndEdgeAndStartAtTheTitlesBottom() {
        // Spec 17 §3.2, D12, UI-SPEC P-3: Configuración above Filtros, 52 x 52 dp each, 12 dp between them, 18 dp from the
        // thumb-side edge, the top circle's top edge at the bottom of the title block (listTop + 52 dp).
        launch()
        val window = window()
        val settings = bounds("Configuración")
        val filter = bounds("Filtros")
        listOf(settings, filter).forEach {
            assertEquals("a circle is 52 dp wide", dp(52f), it.width, 0.5f)
            assertEquals("a circle is 52 dp tall", dp(52f), it.height, 0.5f)
            assertEquals("a circle is 18 dp from the end edge", window.right - dp(18f), it.right, 0.5f)
        }
        assertEquals("12 dp between Configuración and Filtros", dp(12f), filter.top - settings.bottom, 0.5f)
        assertEquals("Configuración starts at the title block's bottom, listTop + 52 dp (no insets here)", dp(52f), settings.top, 0.5f)
        assertTrue("Configuración does not cover the title", settings.top >= titleBottom())
    }

    @Test
    fun theCirclesTheCapsuleAndTheAddButtonShowOnAnEmptyList() {
        launch(rows = 0)
        title().assertTextEquals("Pendientes")
        controls.forEach { rule.onNodeWithContentDescription(it).assertIsDisplayed() }
    }

    @Test
    fun tappingTheCapsuleSegmentsChangesTheSectionThePillFollowsAndNothingIsWritten() {
        // NAV-04, T-05.1-01: a segment only navigates; the pill's target follows the shown section.
        val viewModel = launch()
        val before = file.readBytes()
        assertEquals(0, reportedPillSlot())
        tap("Notas")
        title().assertTextEquals("Notas")
        assertEquals(Screen.Entries(ListScreen.NOTAS), viewModel.screen.value)
        assertEquals("the pill goes to Notas", 1, reportedPillSlot())
        assertArrayEquals("tapping Notas writes nothing", before, file.readBytes())
        tap("Terminadas")
        title().assertTextEquals("Terminadas")
        assertEquals(2, reportedPillSlot())
        tap("Pendientes")
        title().assertTextEquals("Pendientes")
        assertEquals(0, reportedPillSlot())
        assertArrayEquals("the bytes never change", before, file.readBytes())
    }

    @Test
    fun tappingMasOpensThePopoverAndWritesNothing() {
        val viewModel = launch()
        val before = file.readBytes()
        openMore()
        assertTrue(viewModel.menuOpen.value)
        popoverRows().assertCountEquals(3)
        assertEquals("the section is unchanged", Screen.Home, viewModel.screen.value)
        assertArrayEquals("opening the popover writes nothing", before, file.readBytes())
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
    fun pressingThePlusScalesItToPressScaleControl() {
        // NAV-21, ADR-229: the "+" now presses to press.scale.control 0.92, like the circles and the segments.
        launch()
        rule.onNodeWithContentDescription("Agregar").performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(1_000)
        rule.waitForIdle()
        assertEquals("the pressed + is 56 dp x 0.92", dp(56f) * 0.92f, bounds("Agregar").width, 0.5f)
        rule.onNodeWithContentDescription("Agregar").performTouchInput { cancel() }
        rule.waitForIdle()
        assertEquals("released, it is 56 dp again", dp(56f), bounds("Agregar").width, 0.5f)
    }

    @Test
    fun pressingASegmentScalesItToPressScaleControl() {
        // NAV-21: a held press on a segment settles it at 52 dp x 0.92.
        launch()
        segment("Notas").performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(1_000)
        rule.waitForIdle()
        assertEquals("the pressed segment is 52 dp x 0.92", dp(52f) * 0.92f, segment("Notas").fetchSemanticsNode().boundsInRoot.width, 0.5f)
        segment("Notas").performTouchInput { cancel() }
        rule.waitForIdle()
        assertEquals("released, it is 52 dp again", dp(52f), segment("Notas").fetchSemanticsNode().boundsInRoot.width, 0.5f)
    }

    @Test
    fun theCirclesAreAbsentInTheSettingsAndInTheRitual() {
        // Spec 17 §3.2: the settings and the ritual show no floating controls. The settings' own "Configuración" is its
        // title text, not a control described "Configuración".
        launch()
        rule.onNodeWithContentDescription("Configuración").performClick()
        rule.waitForIdle()
        circles.forEach { assertEquals("no $it circle in the settings", 0, descriptionCount(it)) }
        assertEquals("no capsule in the settings", 0, capsuleCount())
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        openMore()
        rule.onNode(hasTestTag(MORE_ENTRY_TAG) and hasText("Ritual de migración")).performClick()
        rule.waitForIdle()
        circles.forEach { assertEquals("no $it circle in the ritual", 0, descriptionCount(it)) }
        assertEquals("no capsule in the ritual", 0, capsuleCount())
    }

    @Test
    @Config(qualifiers = "w933dp-h704dp")
    fun onTwoPanesThereAreNoCirclesAndNoCapsule() {
        // Spec 17 §3.3: on two panes the sidebar is the form of these controls; its gear is the only "Configuración".
        launch()
        assertEquals("no Filtros circle on two panes", 0, descriptionCount("Filtros"))
        assertEquals("no capsule on two panes", 0, capsuleCount())
        assertEquals("only the gear is Configuración", 1, descriptionCount("Configuración"))
        rule.onNode(hasContentDescription("Configuración") and hasAnyAncestor(hasTestTag(NAV_PANE_TAG))).assertExists()
    }

    @Test
    @Config(qualifiers = "w411dp-h440dp")
    fun inAShortWindowTheCirclesSitJustAboveTheCapsuleEighteenDpFromTheEndEdge() {
        // ADR-231: 440 dp is in the ABOVE_CAPSULE band (420 <= h < 460 with no insets). Top to bottom: Configuración,
        // Filtros, the capsule, the "+"; 12 dp between the circles, between Filtros and the capsule and between the capsule
        // and the "+". The stacked column is 420 dp, so Configuración starts 20 dp down: below the list top (`listTop`, 0
        // here), which is what `controlsPlacement` guarantees in this band, and over the title block's end.
        launch()
        val window = window()
        val settings = bounds("Configuración")
        val filter = bounds("Filtros")
        val capsule = capsule()
        val plus = bounds("Agregar")
        assertEquals("Configuración is 12 dp above Filtros", dp(12f), filter.top - settings.bottom, 0.5f)
        assertEquals("Filtros ends 12 dp above the capsule", dp(12f), capsule.top - filter.bottom, 0.5f)
        assertEquals("the capsule ends 12 dp above the +", dp(12f), plus.top - capsule.bottom, 0.5f)
        listOf(settings, filter, capsule).forEach {
            assertEquals("a circle or the capsule is 52 dp wide", dp(52f), it.width, 0.5f)
            assertEquals("a circle or the capsule is 18 dp from the end edge", window.right - dp(18f), it.right, 0.5f)
        }
        assertTrue("the circles start below the list top", settings.top >= window.top)
        assertEquals("the + keeps its 16 dp margin", window.right - dp(16f), plus.right, 0.5f)
        assertEquals("the + keeps its 16 dp bottom margin", window.bottom - dp(16f), plus.bottom, 0.5f)
    }

    @Test
    @Config(qualifiers = "w411dp-h440dp")
    fun inAShortWindowTheCirclesHideAndReturnWithTheBottomStack() {
        launch(rows = 60)
        dragHeld(dy = -40f)
        assertControlsHidden()
        release()
        assertControlsShown()
    }

    @Test
    @Config(qualifiers = "w411dp-h400dp")
    fun inAWindowTooShortForTheStackedColumnTheCirclesHideAndTheCapsuleAndThePlusStay() {
        // ADR-232: below the stacked column's height (420 dp here) only the bottom stack shows.
        launch()
        circles.forEach { assertEquals("no $it circle", 0, descriptionCount(it)) }
        bottomStack.forEach { rule.onNodeWithContentDescription(it).assertIsDisplayed() }
    }

    @Test
    fun thePopoverListsMigradasCanceladasAndTheRitualAndChoosingOneClosesItAndShowsThatScreen() {
        launch()
        openMore()
        popoverRows().assertCountEquals(3)
        assertEquals(
            "Migradas, Canceladas, Ritual de migración",
            listOf("Migradas", "Canceladas", "Ritual de migración"),
            popoverRows().fetchSemanticsNodes().sortedBy { it.boundsInRoot.top }
                .map { it.config.getOrNull(SemanticsProperties.Text)?.first()?.text },
        )
        rule.onNode(hasTestTag(MORE_ENTRY_TAG) and hasText("Canceladas")).performClick()
        rule.waitForIdle()
        popoverRows().assertCountEquals(0)
        title().assertTextEquals("Canceladas")
    }

    @Test
    fun everyPopoverRowIsAtLeast48dpTall() {
        launch()
        openMore()
        val rows = popoverRows()
        rows.assertCountEquals(3)
        (0 until 3).forEach { rows[it].assertHeightIsAtLeast(48.dp) }
    }

    @Test
    fun backClosesThePopoverFirstAndThenReturnsToPendientes() {
        launch()
        openMore()
        popoverRows().assertCountEquals(3)

        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        popoverRows().assertCountEquals(0)
        title().assertTextEquals("Pendientes")

        openMore()
        rule.onNode(hasTestTag(MORE_ENTRY_TAG) and hasText("Migradas")).performClick()
        rule.waitForIdle()
        title().assertTextEquals("Migradas")

        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        title().assertTextEquals("Pendientes")
    }

    @Test
    fun backAtPendientesWithThePopoverClosedIsNotConsumed() {
        val viewModel = launch()
        assertFalse(viewModel.onBack())
        assertEquals(Screen.Home, viewModel.screen.value)
    }

    @Test
    fun theScreenAndThePopoverLiveInTheViewModel() {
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
    fun scrollingDownHidesTheCirclesTheCapsuleAndThePlusAndTheScrollStoppingRevealsThem() {
        launch(rows = 60)
        // Content moves up while the finger moves up: the user scrolls down. The circles slide off the top edge and the
        // bottom stack (capsule and "+") off the bottom edge (spec 17 §3.4, UI-SPEC P-17).
        dragHeld(dy = -40f)
        assertControlsHidden()
        // ADR-091: they come back when the scroll stops.
        release()
        assertControlsShown()
    }

    @Test
    fun scrollingBackUpRevealsThemWhileTheFingerIsStillDown() {
        launch(rows = 60)
        dragHeld(dy = -40f)
        assertControlsHidden()
        rule.onNodeWithTag(SHELL_LIST_TAG).performTouchInput { repeat(10) { moveBy(Offset(0f, 40f), delayMillis = 16) } }
        rule.waitForIdle()
        assertControlsShown()
        release()
    }

    @Test
    fun aListThatFitsTheViewportKeepsTheCirclesTheCapsuleAndThePlusVisible() {
        launch(rows = 1)
        assertEquals("precondition: the list fits, bottom padding included", 0f, listMaxScroll(), 0.5f)
        dragHeld(dy = -40f)
        assertControlsShown()
        release()
        assertControlsShown()
    }

    @Test
    // Tall enough for the circles' room under the title and four rows (ADR-247), short enough for the padding to scroll.
    @Config(qualifiers = "w320dp-h620dp")
    fun aListThatOnlyScrollsThroughItsBottomPaddingHidesTheControlsLikeAnyList() {
        // ADR-171 (31), kept by ADR-225: the bottom padding is part of the scrollable content, so a short list that scrolls
        // only through it hides the controls on a scroll down like any list. Four rows end above the viewport's bottom here;
        // the padding below them makes the list scrollable by less than the padding itself.
        launch(rows = 4)
        assertTrue("precondition: the list can scroll", listMaxScroll() > 0f)
        val lastRowBottom = rule.onNodeWithText("tarea 4").fetchSemanticsNode().boundsInRoot.bottom
        assertTrue("precondition: every row is inside the viewport, so only the padding scrolls", lastRowBottom <= window().bottom)
        dragHeld(dy = -40f)
        assertControlsHidden()
        release()
        assertControlsShown()
    }

    @Test
    fun theBottomPaddingClearsOnlyThePlus() {
        // ADR-225 (modifies ADR-170): the "+" (56), its `space.lg` margin and a `space.lg` gap, plus the navigation bar.
        assertEquals(56f + 16f + 16f + 24f, listBottomPadding(24.dp).value, 0.01f)
        assertEquals(56f + 16f + 16f, listBottomPadding(0.dp).value, 0.01f)
    }

    @Test
    fun theLastRowEndsAboveThePlusSoItIsNeverCovered() {
        // Spec 14 section 4, ADR-225: the bottom padding clears the "+"; the capsule floats over the rows' end side.
        launch(rows = 60)
        // The title is item 0 and the 60 rows follow it, so index 60 is the last row.
        rule.onNodeWithTag(SHELL_LIST_TAG).performScrollToIndex(60)
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Agregar").assertIsDisplayed()

        val lastRowBottom = rule.onNodeWithText("tarea 60").fetchSemanticsNode().boundsInRoot.bottom
        val plusTop = top("Agregar")

        assertTrue("last row bottom $lastRowBottom must not pass the + top $plusTop", lastRowBottom <= plusTop)
    }

    @Test
    @Config(qualifiers = "w411dp-h800dp")
    fun aReadOnlyFileShowsTheCapsuleAndTheCirclesDisablesThePlusAndMasOpensAPopoverWhoseRitualOnlyClosesIt() {
        // Spec 17 §3.8, ADR-177: "café" in ISO-8859-1 is not valid UTF-8, so the file is read-only. The permanent read-only
        // banner lowers `listTop`, so the window is a phone-height one where the circles still fit under the title.
        val bytes = ("# 2026\n\n" + dayHeading(LocalDate.of(2026, 12, 1)) + "\n- [ ] caf").toByteArray(Charsets.UTF_8) +
            byteArrayOf(0xE9.toByte(), '\n'.code.toByte())
        val viewModel = launchBytes(bytes)
        rule.waitUntil(5_000) { viewModel.repositoryState.value is RepositoryState.ReadOnly }
        rule.waitForIdle()
        controls.forEach { rule.onNodeWithContentDescription(it).assertIsDisplayed() }
        rule.onNodeWithContentDescription("Agregar").assertIsNotEnabled()
        openMore()
        popoverRows().assertCountEquals(3)
        rule.onNode(hasTestTag(MORE_ENTRY_TAG) and hasText("Ritual de migración")).performClick()
        rule.waitForIdle()
        popoverRows().assertCountEquals(0)
        assertFalse("the popover is closed", viewModel.menuOpen.value)
        assertEquals("the ritual did not open", Screen.Home, viewModel.screen.value)
        assertArrayEquals("nothing was written", bytes, file.readBytes())
    }
}
