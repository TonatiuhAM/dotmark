package dev.tonatiuham.dotmark.ui.nav

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.settings.ThemeMode
import dev.tonatiuham.dotmark.ui.Screen
import dev.tonatiuham.dotmark.ui.layout.ThumbSide
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The capsule's names and its "Más" apart (spec 17 §3.2, §4.3, §4.5, §6; ADR-247): a long press on a segment shows its name
 * in a tooltip beside the capsule, on the content side, and changes nothing, and a drag after it still changes the section;
 * after a section change the name shows an instant beside the pill and goes, never at launch; with reduce motion it only
 * fades; it says nothing new to TalkBack; a thin divider parts "Más" from the three sections without changing the
 * capsule's 52 x 208 dp; the pill never rests on "Más" unless the section is in it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class CapsuleNameTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private var screen: Screen by mutableStateOf(Screen.Entries(ListScreen.PENDIENTES))
    private val sections = mutableListOf<ListScreen>()
    private var mores = 0
    private lateinit var indicator: SectionIndicatorState

    private fun launch(
        start: Screen = Screen.Entries(ListScreen.PENDIENTES),
        side: ThumbSide = ThumbSide.End,
        reduce: Boolean = false,
    ) {
        screen = start
        rule.setContent {
            CompositionLocalProvider(LocalReduceMotion provides reduce) {
                DotmarkTheme(themeMode = ThemeMode.DARK) {
                    indicator = rememberSectionIndicatorState(screen, NavForm.ONE_PANE)
                    Box(Modifier.fillMaxSize()) {
                        SectionCapsule(
                            shown = screen,
                            indicator = indicator,
                            onSection = {
                                sections += it
                                screen = Screen.Entries(it)
                            },
                            onMore = { mores++ },
                            thumbSide = side,
                            modifier = Modifier.align(if (side == ThumbSide.End) Alignment.CenterEnd else Alignment.CenterStart),
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
    }

    /** Shows [to] and runs one frame: waiting for idle would also run out the instant the name shows for. */
    private fun show(to: Screen) {
        rule.runOnUiThread {
            screen = to
            Snapshot.sendApplyNotifications()
        }
        rule.mainClock.advanceTimeByFrame()
    }

    private fun dp(value: Float): Float = with(rule.density) { value.dp.toPx() }

    private val inCapsule = hasAnyAncestor(hasTestTag(SECTION_CAPSULE_TAG))

    private fun segment(name: String) = rule.onNode(hasContentDescription(name) and inCapsule)

    private fun bounds(name: String): Rect = segment(name).fetchSemanticsNode().boundsInRoot

    private fun capsule(): Rect = rule.onNode(hasTestTag(SECTION_CAPSULE_TAG)).fetchSemanticsNode().boundsInRoot

    private fun labels() = rule.onAllNodes(hasTestTag(SECTION_NAME_TAG), useUnmergedTree = true).fetchSemanticsNodes()

    /** The label's bounds, with the text it shows. */
    private fun label(): Pair<Rect, String> {
        val node = labels().single()
        val text = rule.onAllNodes(hasAnyAncestor(hasTestTag(SECTION_NAME_TAG)) and hasText("", substring = true), useUnmergedTree = true)
            .fetchSemanticsNodes().single().config[SemanticsProperties.Text].joinToString("") { it.text }
        return node.boundsInRoot to text
    }

    /** The label is beside the capsule on the content side, vertically centred on the segment [name]. */
    private fun assertBeside(name: String, side: ThumbSide) {
        val (box, _) = label()
        val capsule = capsule()
        if (side == ThumbSide.End) {
            assertTrue("right-handed the name is left of the capsule: $box vs $capsule", box.right <= capsule.left - dp(4f))
        } else {
            assertTrue("left-handed the name is right of the capsule: $box vs $capsule", box.left >= capsule.right + dp(4f))
        }
        assertEquals("the name is centred on $name", bounds(name).center.y, box.center.y, dp(1f))
    }

    private fun waitGone(maxMs: Long = 3_000) {
        var waited = 0L
        while (labels().isNotEmpty() && waited < maxMs) {
            rule.mainClock.advanceTimeBy(100)
            waited += 100
        }
    }

    // ---- The name after a section change ----

    @Test
    fun noNameShowsAtLaunch() {
        launch()
        rule.mainClock.advanceTimeBy(300)
        assertTrue("nothing changed, so no name", labels().isEmpty())
    }

    @Test
    fun afterASectionChangeTheNameShowsBesideThePillAnInstantThenGoes() {
        launch()
        segment("Notas").performClick()
        rule.mainClock.advanceTimeBy(400)
        assertEquals("Notas", label().second)
        assertBeside("Notas", ThumbSide.End)
        waitGone()
        assertTrue("the name went after an instant", labels().isEmpty())
    }

    @Test
    fun leftHandedTheNameShowsOnTheRightOfTheCapsule() {
        launch(side = ThumbSide.Start)
        segment("Terminadas").performClick()
        rule.mainClock.advanceTimeBy(400)
        assertEquals("Terminadas", label().second)
        assertBeside("Terminadas", ThumbSide.Start)
    }

    @Test
    fun aSectionInMasShowsItsNameBesideMas() {
        launch()
        show(Screen.Entries(ListScreen.MIGRADAS))
        rule.mainClock.advanceTimeBy(400)
        assertEquals("Migradas", label().second)
        assertBeside("Más", ThumbSide.End)
    }

    @Test
    fun aDayViewHasNoPillSoNoName() {
        launch()
        show(Screen.Day(java.time.LocalDate.of(2026, 12, 1)))
        rule.mainClock.advanceTimeBy(400)
        assertTrue(labels().isEmpty())
    }

    @Test
    fun theNameSaysNothingNewToTalkBack() {
        launch()
        segment("Notas").performClick()
        rule.mainClock.advanceTimeBy(400)
        val node = labels().single()
        assertTrue("the name is hidden from accessibility", SemanticsProperties.HideFromAccessibility in node.config)
    }

    // ---- Motion ----

    /** The label's left edge on each of [count] frames from now, on the paused clock. */
    private fun lefts(count: Int): List<Float> {
        rule.mainClock.autoAdvance = false
        return List(count) {
            rule.mainClock.advanceTimeByFrame()
            labels().singleOrNull()?.boundsInRoot?.left ?: Float.NaN
        }.filter { !it.isNaN() }
    }

    @Test
    fun theNameComesOutOfTheCapsuleWithAShortShift() {
        launch()
        rule.mainClock.autoAdvance = false
        segment("Notas").performClick()
        val seen = lefts(20)
        assertTrue("it is on screen", seen.isNotEmpty())
        assertTrue("it moves away from the capsule as it appears: $seen", seen.first() - seen.last() > dp(2f))
    }

    @Test
    fun withReduceMotionTheNameOnlyFades() {
        launch(reduce = true)
        rule.mainClock.autoAdvance = false
        segment("Notas").performClick()
        val seen = lefts(20)
        assertTrue("it is on screen", seen.isNotEmpty())
        seen.forEach { assertEquals("it never moves: $seen", seen.first(), it, 0.5f) }
        assertEquals("no shift with reduce motion", 0f, nameLabelStartShiftDp(reduceMotion = true), 0f)
        assertTrue("a short shift without it", nameLabelStartShiftDp(reduceMotion = false) > 0f)
    }

    // ---- Long press ----

    @Test
    fun aLongPressShowsTheSegmentsNameAndChangesNothing() {
        launch()
        segment("Terminadas").performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(1_000)
        assertEquals("Terminadas", label().second)
        assertBeside("Terminadas", ThumbSide.End)
        segment("Terminadas").performTouchInput { up() }
        rule.mainClock.advanceTimeBy(300)
        assertTrue("a long press changes no section", sections.isEmpty())
        assertEquals("and opens nothing", 0, mores)
        waitGone()
        assertTrue("the tooltip goes after an instant", labels().isEmpty())
    }

    @Test
    fun aLongPressOnMasSaysMasAndDoesNotOpenIt() {
        launch()
        segment("Más").performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(1_000)
        assertEquals("Más", label().second)
        segment("Más").performTouchInput { up() }
        rule.mainClock.advanceTimeBy(300)
        assertEquals("the menu does not open", 0, mores)
    }

    @Test
    fun aLongPressOnMasWithASectionInItSaysThatSection() {
        launch(start = Screen.Entries(ListScreen.CANCELADAS))
        segment("Más").performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(1_000)
        assertEquals("Canceladas", label().second)
        segment("Más").performTouchInput { up() }
    }

    @Test
    fun aDragAfterALongPressStillChangesTheSectionAndTheTooltipGoes() {
        launch()
        segment("Pendientes").performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(1_000)
        assertEquals("Pendientes", label().second)
        val step = dp(52f) / 8
        segment("Pendientes").performTouchInput {
            moveBy(Offset(0f, viewConfiguration.touchSlop + 1f))
            repeat(16) { moveBy(Offset(0f, step)) }
        }
        rule.mainClock.advanceTimeBy(100)
        assertTrue("the drag took over", indicator.dragging)
        assertTrue("the tooltip went when the drag started", labels().isEmpty())
        segment("Pendientes").performTouchInput { up() }
        rule.waitForIdle()
        assertEquals("released on Terminadas", listOf(ListScreen.TERMINADAS), sections)
    }

    @Test
    fun aShortTapStillChangesTheSectionOnce() {
        launch()
        segment("Notas").performClick()
        rule.waitForIdle()
        assertEquals(listOf(ListScreen.NOTAS), sections)
    }

    // ---- "Más" apart ----

    @Test
    fun aThinDividerPartsMasFromTheSectionsAndTheCapsuleKeepsItsSize() {
        launch()
        val divider = rule.onNode(hasTestTag(MORE_DIVIDER_TAG), useUnmergedTree = true).fetchSemanticsNode()
        val line = divider.boundsInRoot
        val capsule = capsule()
        assertEquals("the capsule is still 52 dp wide", dp(52f), capsule.width, 0.5f)
        assertEquals("the capsule is still 208 dp tall", dp(208f), capsule.height, 0.5f)
        assertEquals("on the edge between Terminadas and Más", bounds("Más").top, line.center.y, dp(1f))
        assertEquals("Terminadas ends where Más starts", bounds("Terminadas").bottom, bounds("Más").top, 0.5f)
        assertTrue("thin: ${line.height}", line.height in 0.5f..dp(1.5f))
        assertTrue("narrower than the capsule, inside it", line.left > capsule.left && line.right < capsule.right)
        assertTrue("it says nothing to TalkBack", SemanticsProperties.HideFromAccessibility in divider.config)
    }

    @Test
    fun thePillNeverRestsOnMasAfterATapOnIt() {
        launch()
        segment("Más").performClick()
        rule.mainClock.advanceTimeBy(1_000)
        assertEquals("the menu opens", 1, mores)
        assertEquals("the pill stays on Pendientes", 0f, indicator.position.value, 1e-3f)
        assertFalse("Más is not selected", segment("Más").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Selected) == true)
    }

    @Test
    fun withASectionInMasThePillRestsOnMas() {
        launch(start = Screen.Entries(ListScreen.MIGRADAS))
        rule.mainClock.advanceTimeBy(1_000)
        assertEquals(3f, indicator.position.value, 1e-3f)
        assertNull("no name at launch", labels().singleOrNull())
    }
}
