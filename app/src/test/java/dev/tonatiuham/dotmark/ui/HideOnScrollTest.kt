package dev.tonatiuham.dotmark.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import dev.tonatiuham.dotmark.ui.layout.HideOnScrollState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** LAY-03 (ADR-065, ADR-091): the hide-on-scroll rule, with the 8 px threshold of these tests. */
class HideOnScrollTest {
    private fun HideOnScrollState.scroll(dy: Float) {
        nestedScrollConnection.onPreScroll(Offset(0f, dy), NestedScrollSource.UserInput)
    }

    @Test
    fun startsVisible() {
        assertTrue(HideOnScrollState(thresholdPx = 8f).visible)
    }

    @Test
    fun accumulatedScrollBelowTheThresholdKeepsItVisible() {
        val state = HideOnScrollState(thresholdPx = 8f)
        state.scroll(-5f)
        state.scroll(-2f)
        assertTrue(state.visible)
    }

    @Test
    fun scrollingDownByTheThresholdHides() {
        val state = HideOnScrollState(thresholdPx = 8f)
        state.scroll(-5f)
        state.scroll(-2f)
        state.scroll(-1f)
        assertFalse(state.visible)
    }

    @Test
    fun scrollingUpByTheThresholdShowsAgain() {
        val state = HideOnScrollState(thresholdPx = 8f)
        state.scroll(-9f)
        assertFalse(state.visible)
        state.scroll(8f)
        assertTrue(state.visible)
    }

    @Test
    fun aDirectionChangeResetsTheAccumulator() {
        val state = HideOnScrollState(thresholdPx = 8f)
        state.scroll(-9f)
        assertFalse(state.visible)
        // 5 up, 5 down, 5 up: no run of 8 in one direction, so it stays hidden.
        state.scroll(5f)
        state.scroll(-5f)
        state.scroll(5f)
        assertFalse(state.visible)
    }

    @Test
    fun theEndOfAFlingReveals() {
        val state = HideOnScrollState(thresholdPx = 8f)
        state.scroll(-20f)
        assertFalse(state.visible)
        runBlocking { state.nestedScrollConnection.onPostFling(Velocity.Zero, Velocity.Zero) }
        assertTrue(state.visible)
    }

    @Test
    fun visibilityEndsInTheStateOfTheLastDirection() {
        val state = HideOnScrollState(thresholdPx = 8f)
        state.scroll(-20f)
        runBlocking { state.nestedScrollConnection.onPostFling(Velocity.Zero, Velocity.Zero) }
        assertTrue(state.visible)
        state.scroll(-20f)
        assertFalse(state.visible)
    }

    @Test
    fun aListThatCannotScrollKeepsItVisible() {
        val state = HideOnScrollState(thresholdPx = 8f, canScroll = { false })
        state.scroll(-50f)
        assertTrue(state.visible)
        state.scroll(50f)
        state.scroll(-50f)
        assertTrue(state.visible)
        assertTrue(state.shown)
    }

    @Test
    fun showMakesItVisibleAndRestartsTheAccumulatedScroll() {
        // Spec 17 §3.4, RESEARCH Pitfall 3: a section change reveals the controls, and the next run counts from zero.
        val state = HideOnScrollState(thresholdPx = 8f)
        state.scroll(-8f)
        assertFalse(state.visible)
        state.show()
        assertTrue(state.visible)
        state.scroll(-7f)
        assertTrue("7 px after show() is below the threshold", state.visible)
        state.scroll(-1f)
        assertFalse("the next 8 px downward hide it again", state.visible)
    }

    @Test
    fun aHiddenRailIsShownWhenTheListStopsBeingScrollable() {
        var scrollable = true
        val state = HideOnScrollState(thresholdPx = 8f, canScroll = { scrollable })
        state.scroll(-20f)
        assertFalse(state.shown)
        scrollable = false
        assertTrue(state.shown)
    }
}
