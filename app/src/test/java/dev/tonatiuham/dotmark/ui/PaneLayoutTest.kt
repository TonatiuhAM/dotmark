package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.layout.TWO_PANE_MIN_HEIGHT_DP
import dev.tonatiuham.dotmark.ui.layout.TWO_PANE_MIN_WIDTH_DP
import dev.tonatiuham.dotmark.ui.layout.paneLayoutFor
import dev.tonatiuham.dotmark.ui.layout.rememberPaneLayout
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The two-pane rule of ADR-195 (spec 14 section 6): a window of at least 600 x 600 dp is two panes, anything smaller in
 * width or in height is one pane. The table uses the real window sizes of the Galaxy Z Fold (`glass-motion.md`), so the
 * rule is pinned to the device and not to an abstract threshold.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PaneLayoutTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun theInnerScreenIsTwoPanesInBothOrientations() {
        assertEquals(PaneLayout.TWO, paneLayoutFor(932.6f, 704.0f))
        assertEquals(PaneLayout.TWO, paneLayoutFor(704.0f, 932.6f))
    }

    @Test
    fun theOuterScreenAndASplitScreenHalfAreOnePane() {
        assertEquals("outer screen, portrait", PaneLayout.ONE, paneLayoutFor(475.4f, 751.2f))
        assertEquals("outer screen, landscape", PaneLayout.ONE, paneLayoutFor(751.2f, 475.4f))
        assertEquals("a half of the split screen", PaneLayout.ONE, paneLayoutFor(466f, 704f))
    }

    @Test
    fun theThresholdsAreInclusiveOnBothSides() {
        assertEquals(600f, TWO_PANE_MIN_WIDTH_DP, 0f)
        assertEquals(600f, TWO_PANE_MIN_HEIGHT_DP, 0f)
        assertEquals(PaneLayout.TWO, paneLayoutFor(600f, 600f))
        assertEquals("one pane when the width falls short", PaneLayout.ONE, paneLayoutFor(599.9f, 700f))
        assertEquals("one pane when the height falls short", PaneLayout.ONE, paneLayoutFor(700f, 599.9f))
    }

    @Test
    @Config(qualifiers = "w933dp-h704dp")
    fun theWindowOfTheInnerScreenIsReadAsTwoPanes() {
        var layout: PaneLayout? = null
        rule.setContent { layout = rememberPaneLayout() }
        rule.waitForIdle()
        assertEquals(PaneLayout.TWO, layout)
    }

    @Test
    fun theDefaultNarrowWindowIsReadAsOnePane() {
        var layout: PaneLayout? = null
        rule.setContent { layout = rememberPaneLayout() }
        rule.waitForIdle()
        assertEquals(PaneLayout.ONE, layout)
    }
}
