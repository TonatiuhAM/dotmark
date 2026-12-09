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
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.settings.ThemeMode
import dev.tonatiuham.dotmark.ui.layout.SELECTION_MARKER_TAG
import dev.tonatiuham.dotmark.ui.layout.ThumbSide
import dev.tonatiuham.dotmark.ui.nav.MORE_ENTRY_TAG
import dev.tonatiuham.dotmark.ui.nav.MoreIconActive
import dev.tonatiuham.dotmark.ui.nav.MorePopover
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * The "Más" popover (spec 17 §3.2 "Flujo «Más»", §4.4, §4.5, §6; D8, D9; ADR-167, ADR-177, ADR-223, ADR-226, ADR-230 R-8;
 * NAV-09, NAV-16, NAV-17, NAV-19, NAV-21). The component cases compose the popover alone in a full-size box: three rows,
 * Migradas, Canceladas and "Ritual de migración", each a button of at least 48 dp under the pane title "Más"; 200 to 280 dp
 * wide; beside the "Más" segment on the content side (the capsule is 52 dp at 8 dp from the edge, the gap 8 dp, so 68 dp
 * from the thumb-side edge), its bottom at the segment's bottom (the "+" 56 dp at 16 dp, the capsule 12 dp above it), its top
 * never above the status bar + 8 dp (UI-SPEC P-2); the full-window scrim "Cerrar" only dismisses. The default Robolectric
 * window has no system-bar insets.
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
        assertEquals("8 dp left of a 52 dp capsule at 8 dp from the edge", window.right - dp(68f), pane.right, 0.5f)
        assertEquals("its bottom is the Más segment's: 16 + 56 + 12 dp above the bottom", window.bottom - dp(84f), pane.bottom, 0.5f)
    }

    @Test
    fun leftHandedThePopoverMirrorsToTheRightOfTheCapsule() {
        launchPopover(thumbSide = ThumbSide.Start)
        val window = window()
        val pane = pane()
        assertEquals("8 dp right of a 52 dp capsule at 8 dp from the left edge", window.left + dp(68f), pane.left, 0.5f)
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
}
