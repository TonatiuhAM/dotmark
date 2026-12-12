package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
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
import dev.tonatiuham.dotmark.domain.settings.ThemeMode
import dev.tonatiuham.dotmark.ui.layout.SELECTION_MARKER_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.layout.ThumbSide
import dev.tonatiuham.dotmark.ui.nav.MORE_ENTRY_TAG
import dev.tonatiuham.dotmark.ui.nav.MoreIconActive
import dev.tonatiuham.dotmark.ui.nav.MorePopover
import dev.tonatiuham.dotmark.ui.nav.PillSlot
import dev.tonatiuham.dotmark.ui.nav.SECTION_CAPSULE_TAG
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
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
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/**
 * The "Más" popover (spec 17 §3.2 "Flujo «Más»", §4.4, §4.5, §6; D8, D9; ADR-167, ADR-177, ADR-223, ADR-226, ADR-230 R-8;
 * NAV-09, NAV-16, NAV-17, NAV-19, NAV-21). The component cases compose the popover alone in a full-size box: three rows,
 * Migradas, Canceladas and "Ritual de migración", each a button of at least 48 dp under the pane title "Más"; 200 to 280 dp
 * wide; beside the "Más" segment on the content side (the capsule is 52 dp at 18 dp from the edge, the gap 8 dp, so 78 dp
 * from the thumb-side edge), its bottom at the segment's bottom (the "+" 56 dp at 16 dp, the capsule 12 dp above it), its top
 * never above the status bar + 8 dp (UI-SPEC P-2); the full-window scrim "Cerrar" only dismisses. The default Robolectric
 * window has no system-bar insets.
 *
 * The app-level cases run AppRoot on one pane: "Más" opens the popover beside the capsule; a choice navigates, closes it and
 * puts the pill on "Más"; a tap or a swipe over the scrim reaches no row and no control (T-05.1-02); everything under it is
 * hidden from accessibility (T-05.1-03); back closes it first; a scroll that hides the capsule closes it; a read-only file's
 * ritual row only closes it (T-05.1-18). The journal bytes never change.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MorePopoverTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val selects = mutableListOf<ListScreen>()
    private var rituals = 0
    private var dismisses = 0

    private fun launchPopover(
        shown: Screen = Screen.Home,
        ritualDoneToday: Boolean = false,
        ritualEnabled: Boolean = true,
        thumbSide: ThumbSide = ThumbSide.End,
        visible: Boolean = true,
    ) {
        rule.setContent {
            DotmarkTheme(themeMode = ThemeMode.DARK) {
                Box(Modifier.fillMaxSize()) {
                    MorePopover(
                        visible = visible,
                        shown = shown,
                        ritualDoneToday = ritualDoneToday,
                        ritualEnabled = ritualEnabled,
                        thumbSide = thumbSide,
                        onSelect = { selects += it },
                        onRitual = { rituals++ },
                        onDismiss = { dismisses++ },
                    )
                }
            }
        }
        rule.waitForIdle()
    }

    private fun dp(value: Float): Float = with(rule.density) { value.dp.toPx() }

    private fun window(): Rect = rule.onRoot().fetchSemanticsNode().boundsInRoot

    private val isMorePane = SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Más")

    /** A button whose click label is "Cerrar": the scrim. */
    private val isCloseScrim = SemanticsMatcher("is a scrim button labelled Cerrar") {
        it.config.getOrNull(SemanticsProperties.Role) == Role.Button &&
            it.config.getOrNull(SemanticsActions.OnClick)?.label == "Cerrar"
    }

    private fun pane(): Rect = rule.onNode(isMorePane).fetchSemanticsNode().boundsInRoot

    /** The popover's rows, top to bottom. */
    private fun rows(): List<SemanticsNode> = rule.onAllNodesWithTag(MORE_ENTRY_TAG).fetchSemanticsNodes().sortedBy { it.boundsInRoot.top }

    /** The texts a row says, its label first. */
    private fun texts(node: SemanticsNode): List<String> =
        node.config.getOrNull(SemanticsProperties.Text)?.map { it.text }.orEmpty()

    private fun row(label: String) = rule.onNode(hasTestTag(MORE_ENTRY_TAG) and hasText(label))

    private fun iconActive(label: String): Boolean? = row(label).fetchSemanticsNode().config.getOrNull(MoreIconActive)

    private val labels = listOf("Migradas", "Canceladas", "Ritual de migración")

    @Test
    fun theThreeRowsAreMigradasCanceladasAndTheRitualEachAButtonOfAtLeast48dpUnderThePaneTitleMas() {
        launchPopover()
        rule.onAllNodes(isMorePane).assertCountEquals(1)
        val rows = rows()
        assertEquals("Migradas, Canceladas, Ritual de migración from top to bottom", labels, rows.map { texts(it).first() })
        rows.forEach { node ->
            assertTrue("${texts(node)} is at least 48 dp tall", node.boundsInRoot.height >= dp(48f) - 0.5f)
            assertEquals("${texts(node)} is a button", Role.Button, node.config.getOrNull(SemanticsProperties.Role))
        }
        val width = pane().width
        assertTrue("the popover is at least 200 dp wide ($width px)", width >= dp(200f) - 0.5f)
        assertTrue("the popover is at most 280 dp wide ($width px)", width <= dp(280f) + 0.5f)
    }

    @Test
    fun rightHandedThePopoverSitsLeftOfTheCapsuleWithItsBottomAtTheMasSegmentsBottom() {
        launchPopover(thumbSide = ThumbSide.End)
        val window = window()
        val pane = pane()
        assertEquals("8 dp left of a 52 dp capsule at 18 dp from the edge", window.right - dp(78f), pane.right, 0.5f)
        assertEquals("its bottom is the Más segment's: 16 + 56 + 12 dp above the bottom", window.bottom - dp(84f), pane.bottom, 0.5f)
    }

    @Test
    fun leftHandedThePopoverMirrorsToTheRightOfTheCapsule() {
        launchPopover(thumbSide = ThumbSide.Start)
        val window = window()
        val pane = pane()
        assertEquals("8 dp right of a 52 dp capsule at 18 dp from the left edge", window.left + dp(78f), pane.left, 0.5f)
        assertEquals("its bottom is the Más segment's", window.bottom - dp(84f), pane.bottom, 0.5f)
    }

    @Test
    fun tappingMigradasSelectsItAndTappingTheRitualCallsOnRitual() {
        launchPopover()
        row("Migradas").performClick()
        rule.waitForIdle()
        assertEquals(listOf(ListScreen.MIGRADAS), selects)
        row("Canceladas").performClick()
        rule.waitForIdle()
        assertEquals(listOf(ListScreen.MIGRADAS, ListScreen.CANCELADAS), selects)
        row("Ritual de migración").performClick()
        rule.waitForIdle()
        assertEquals("the ritual row calls onRitual", 1, rituals)
        assertEquals("no choice dismisses on its own", 0, dismisses)
    }

    @Test
    fun theScrimCoversTheWholeWindowAndATapOnItOnlyDismisses() {
        launchPopover()
        rule.onAllNodes(isCloseScrim).assertCountEquals(1)
        val scrim = rule.onNode(isCloseScrim).fetchSemanticsNode().boundsInRoot
        assertEquals("the scrim covers the whole window", window(), scrim)
        // A tap outside the popover: the scrim's center can fall on the popover in a small window, so tap near its top start.
        rule.onNode(isCloseScrim).performTouchInput { click(Offset(dp(16f), dp(16f))) }
        rule.waitForIdle()
        assertEquals(1, dismisses)
        assertEquals("nothing was chosen", emptyList<ListScreen>(), selects)
        assertEquals("the ritual did not open", 0, rituals)
    }

    @Test
    fun readOnlyTheRitualRowOnlyDismisses() {
        // ADR-177: in a read-only file the ritual cannot run, so its row only closes the popover.
        launchPopover(ritualEnabled = false)
        row("Ritual de migración").performClick()
        rule.waitForIdle()
        assertEquals("the ritual did not open", 0, rituals)
        assertEquals("the popover was dismissed", 1, dismisses)
    }

    @Test
    fun theRitualRowShowsHechoHoyOnlyWhenTheRitualWasDoneToday() {
        launchPopover(ritualDoneToday = true)
        assertEquals(listOf("Ritual de migración", "✓ hecho hoy"), texts(row("Ritual de migración").fetchSemanticsNode()))
    }

    @Test
    fun theRitualRowHasNoMarkWhenTheRitualWasNotDoneToday() {
        launchPopover(ritualDoneToday = false)
        assertEquals(listOf("Ritual de migración"), texts(row("Ritual de migración").fetchSemanticsNode()))
    }

    @Test
    fun withCanceladasShownOnlyItsIconIsActiveAndNoRowIsSelectedOrMarked() {
        launchPopover(shown = Screen.Entries(ListScreen.CANCELADAS))
        assertEquals("Canceladas' icon is active", true, iconActive("Canceladas"))
        assertEquals("Migradas' icon is not", false, iconActive("Migradas"))
        assertEquals("the ritual's icon is not", false, iconActive("Ritual de migración"))
        rows().forEach { assertEquals("${texts(it)} carries no selection", null, it.config.getOrNull(SemanticsProperties.Selected)) }
        rule.onAllNodes(hasTestTag(SELECTION_MARKER_TAG), useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun onPendientesNoRowIconIsActive() {
        launchPopover(shown = Screen.Home)
        labels.forEach { assertEquals("$it's icon is inactive", false, iconActive(it)) }
    }

    private fun layoutOf(node: SemanticsNode): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        return results.first()
    }

    /**
     * No label is ellipsized or cut at the bottom and every label may wrap. As in InlineFilterTest, Robolectric lays glyphs
     * out about one pixel wide, so the real wrap of "Ritual de migración" plus "✓ hecho hoy" is checked on the device.
     */
    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun atFontScaleOnePointThreeTheLabelsWrapAndAreNeverCut() {
        RuntimeEnvironment.setFontScale(1.3f)
        launchPopover(ritualDoneToday = true)
        assertEquals("the composition uses the font scale", 1.3f, rule.density.fontScale, 0.001f)
        for (label in labels + "✓ hecho hoy") {
            val node = rule.onNode(hasText(label), useUnmergedTree = true).fetchSemanticsNode()
            val layout = layoutOf(node)
            for (line in 0 until layout.lineCount) assertFalse("$label line $line is not ellipsized", layout.isLineEllipsized(line))
            assertFalse("$label has no line cut at the bottom", layout.didOverflowHeight)
            assertEquals("$label may wrap", Int.MAX_VALUE, layout.layoutInput.maxLines)
            assertTrue("$label wraps instead of being cut", layout.layoutInput.softWrap && layout.layoutInput.overflow != TextOverflow.Ellipsis)
            val pane = pane()
            assertTrue("$label stays inside the popover", node.boundsInRoot.left >= pane.left && node.boundsInRoot.right <= pane.right)
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h200dp")
    fun inAShortWindowThePopoversTopIsClampedUnderTheStatusBar() {
        // 200 dp: below the 84 dp of the stack there are 116 dp, less than the 160 dp of the three rows, so the top clamps at
        // the status bar (0 here) + 8 dp and the bottom stays at the Más segment's.
        launchPopover()
        val window = window()
        val pane = pane()
        assertTrue("the top ${pane.top} is not above 8 dp", pane.top >= window.top + dp(8f) - 0.5f)
        assertEquals("the bottom stays at the Más segment's", window.bottom - dp(84f), pane.bottom, 0.5f)
    }

    @Test
    fun hiddenThePopoverDrawsNothing() {
        launchPopover(visible = false)
        rule.onAllNodes(isMorePane).assertCountEquals(0)
        rule.onAllNodes(isCloseScrim).assertCountEquals(0)
        rule.onAllNodesWithTag(MORE_ENTRY_TAG).assertCountEquals(0)
    }

    // ---- App level: one pane, the popover opened by "Más" of the capsule ----------------------------------------------

    @get:Rule val folder = TemporaryFolder()

    private lateinit var file: File

    private fun launchApp(rows: Int = 3, bytes: ByteArray? = null): AppViewModel {
        val lines = listOf("# 2026", "", dayHeading(LocalDate.of(2026, 12, 1))) + (1..rows).map { "- [ ] tarea $it" }
        file = folder.newFile("bujo.md")
        file.writeBytes(bytes ?: lines.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8))
        val preferences = InMemoryPreferencesStore()
        val repository = testRepository(prefs = preferences, watcher = FakeFileWatcher())
        runBlocking { repository.setActiveFile(file.absolutePath) }
        val container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { LocalDate.of(2026, 12, 2) })
        val viewModel = AppViewModel(container)
        rule.setContent { AppRoot(viewModel) }
        rule.waitUntil(5_000) { rule.onAllNodesWithTag(SHELL_TITLE_TAG).fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
        return viewModel
    }

    private val inCapsule = hasAnyAncestor(hasTestTag(SECTION_CAPSULE_TAG))

    private fun segment(name: String) = rule.onNode(hasContentDescription(name) and inCapsule)

    private fun capsule(): SemanticsNode = rule.onNodeWithTag(SECTION_CAPSULE_TAG).fetchSemanticsNode()

    private fun openMore() {
        segment("Más").performClick()
        rule.waitForIdle()
    }

    private fun back() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private fun title() = rule.onNodeWithTag(SHELL_TITLE_TAG)

    private fun paneCount(): Int = rule.onAllNodes(isMorePane).fetchSemanticsNodes().size

    /**
     * What TalkBack reaches, read from the nodes Compose gives it: an ancestor with `hideFromAccessibility` does not hide a node
     * (review WR-01).
     */
    private val reached = rule.reachedByTalkBack()

    /** TalkBack reaches nothing that [matcher] matches, nor anything inside it. */
    private fun assertHidden(matcher: SemanticsMatcher) = rule.assertNotReachedByTalkBack(matcher or hasAnyAncestor(matcher))

    @Test
    fun tappingMasOpensThePopoverBesideItAndChoosingMigradasShowsItClosesItAndPutsThePillOnMas() {
        val viewModel = launchApp()
        val before = file.readBytes()
        openMore()
        assertTrue("the popover is open", viewModel.menuOpen.value)
        assertEquals(1, paneCount())
        assertEquals(labels, rows().map { texts(it).first() })
        val more = segment("Más").fetchSemanticsNode().boundsInRoot
        val pane = pane()
        assertEquals("the popover ends 8 dp before the capsule", capsule().boundsInRoot.left - dp(8f), pane.right, 0.5f)
        assertEquals("its bottom is the Más segment's bottom", more.bottom, pane.bottom, 0.5f)
        row("Migradas").performClick()
        rule.waitForIdle()
        title().assertTextEquals("Migradas")
        assertEquals(Screen.Entries(ListScreen.MIGRADAS), viewModel.screen.value)
        assertFalse("choosing closes the popover", viewModel.menuOpen.value)
        assertEquals("no popover is drawn", 0, paneCount())
        assertEquals("the pill is on Más", 3, capsule().config.getOrNull(PillSlot))
        assertEquals("Más says the section", "Migradas", segment("Más").fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription))
        assertArrayEquals("navigating writes nothing", before, file.readBytes())
    }

    @Test
    // The Fold's outer screen: the first row, under the circles' room (ADR-247), is clear of the popover by "Más".
    @Config(qualifiers = "w411dp-h891dp")
    fun aTapOnTheScrimOverARowOnlyClosesThePopover() {
        val viewModel = launchApp()
        val before = file.readBytes()
        openMore()
        // The first task's "Marcar como hecha" circle and its text, under the scrim.
        val circle = rule.onAllNodesWithContentDescription("Marcar como hecha", useUnmergedTree = true)[0].fetchSemanticsNode().boundsInRoot
        rule.onRoot().performTouchInput { click(circle.center) }
        rule.waitForIdle()
        assertFalse("the tap closed the popover", viewModel.menuOpen.value)
        assertEquals(0, paneCount())
        openMore()
        val text = rule.onNodeWithText("tarea 1", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        rule.onRoot().performTouchInput { click(text.center) }
        rule.waitForIdle()
        assertFalse(viewModel.menuOpen.value)
        assertFalse("no edit sheet opened", viewModel.sheetOpen.value)
        assertEquals("the screen is unchanged", Screen.Home, viewModel.screen.value)
        assertArrayEquals("the tap reached no row: nothing was written", before, file.readBytes())
    }

    @Test
    fun aVerticalSwipeOverTheCapsuleAndTheListWithThePopoverOpenChangesNothing() {
        val viewModel = launchApp(rows = 60)
        val before = file.readBytes()
        val titleTop = title().fetchSemanticsNode().boundsInRoot.top
        openMore()
        val capsule = capsule().boundsInRoot
        rule.onRoot().performTouchInput { swipe(capsule.center, capsule.center + Offset(0f, -dp(150f)), durationMillis = 300) }
        rule.waitForIdle()
        rule.onRoot().performTouchInput { swipe(Offset(dp(100f), dp(300f)), Offset(dp(100f), dp(60f)), durationMillis = 300) }
        rule.waitForIdle()
        assertTrue("drags are consumed: the popover stays open", viewModel.menuOpen.value)
        assertEquals("the section is unchanged", Screen.Home, viewModel.screen.value)
        assertEquals("the list did not scroll", titleTop, title().fetchSemanticsNode().boundsInRoot.top, 0.5f)
        assertArrayEquals("nothing was written", before, file.readBytes())
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun whileThePopoverIsOpenTheListTheCapsuleTheCirclesAndThePlusAreHiddenFromAccessibility() {
        launchApp()
        rule.onNodeWithTag(SHELL_LIST_TAG).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.HideFromAccessibility))
        rule.onNodeWithTag(SHELL_LIST_TAG).assert(reached)
        openMore()
        assertHidden(hasTestTag(SHELL_LIST_TAG))
        assertHidden(hasTestTag(SECTION_CAPSULE_TAG))
        listOf("Configuración", "Filtros", "Agregar").forEach { assertHidden(hasContentDescription(it)) }
        rule.onNode(isMorePane).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.HideFromAccessibility))
        rule.onNode(isMorePane).assert(reached)
        rows().forEach { assertEquals(null, it.config.getOrNull(SemanticsProperties.HideFromAccessibility)) }
        rows().forEach { assertTrue("a row of the popover is reached", talkBackReaches(composeView(rule), it)) }
    }

    @Test
    fun backClosesThePopoverFirstAndASecondBackReturnsToPendientes() {
        val viewModel = launchApp()
        segment("Notas").performClick()
        rule.waitForIdle()
        openMore()
        assertEquals(1, paneCount())
        back()
        assertEquals("back closed the popover", 0, paneCount())
        assertFalse(viewModel.menuOpen.value)
        title().assertTextEquals("Notas")
        back()
        title().assertTextEquals("Pendientes")
    }

    @Test
    fun scrollingTheListDownHidesTheControlsAndClosesThePopover() {
        // The scrim blocks touch, so the list scrolls through its own scroll action, as from the keyboard (UI-SPEC: the
        // popover closes with the capsule, D8).
        val viewModel = launchApp(rows = 60)
        openMore()
        assertTrue(viewModel.menuOpen.value)
        rule.onNodeWithTag(SHELL_LIST_TAG).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, dp(300f)) }
        rule.waitForIdle()
        assertFalse("the popover closed with the capsule", viewModel.menuOpen.value)
        assertEquals(0, paneCount())
    }

    @Test
    @Config(qualifiers = "w411dp-h800dp")
    fun aReadOnlyFilesRitualRowOnlyClosesThePopover() {
        // ADR-177: "café" in ISO-8859-1 is not valid UTF-8, so the file is read-only.
        val bytes = ("# 2026\n\n" + dayHeading(LocalDate.of(2026, 12, 1)) + "\n- [ ] caf").toByteArray(Charsets.UTF_8) +
            byteArrayOf(0xE9.toByte(), '\n'.code.toByte())
        val viewModel = launchApp(bytes = bytes)
        rule.waitUntil(5_000) { viewModel.repositoryState.value is RepositoryState.ReadOnly }
        rule.waitForIdle()
        openMore()
        assertEquals(1, paneCount())
        row("Ritual de migración").performClick()
        rule.waitForIdle()
        assertFalse("the popover is closed", viewModel.menuOpen.value)
        assertEquals("the ritual did not open", Screen.Home, viewModel.screen.value)
        assertArrayEquals("nothing was written", bytes, file.readBytes())
    }
}
