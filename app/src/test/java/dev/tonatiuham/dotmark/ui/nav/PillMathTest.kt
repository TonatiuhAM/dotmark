package dev.tonatiuham.dotmark.ui.nav

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The pure geometry of the pill (UI-SPEC P-12, P-13, P-6; spec 17 §4.3): the "gota" stretch, the slot a drag settles on
 * and the span of the pill between two "Pantallas" rows of different height.
 */
class PillMathTest {
    private val eps = 1e-4f

    @Test
    fun atRestThePillDoesNotStretch() {
        assertEquals(1.0f, stretchFactor(0f, reduceMotion = false), eps)
    }

    @Test
    fun atHalfTheFullSpeedThePillStretchesByTwentyPercent() {
        assertEquals(1.2f, stretchFactor(300f, reduceMotion = false), eps)
    }

    @Test
    fun theStretchIsCappedAtOnePointFourFromTheFullSpeedOn() {
        assertEquals(1.4f, stretchFactor(600f, reduceMotion = false), eps)
        assertEquals(1.4f, stretchFactor(5000f, reduceMotion = false), eps)
    }

    @Test
    fun withReduceMotionThePillNeverStretches() {
        listOf(0f, 300f, 600f, 5000f, -900f).forEach { speed ->
            assertEquals(1.0f, stretchFactor(speed, reduceMotion = true), eps)
        }
    }

    @Test
    fun aNegativeSpeedCountsByItsAbsoluteValue() {
        assertEquals(1.2f, stretchFactor(-300f, reduceMotion = false), eps)
        assertEquals(1.4f, stretchFactor(-5000f, reduceMotion = false), eps)
    }

    @Test
    fun theNearestSlotRoundsHalfUp() {
        assertEquals(1, nearestSlot(1.49f, lastSlot = 3))
        assertEquals(2, nearestSlot(1.5f, lastSlot = 3))
    }

    @Test
    fun theNearestSlotIsClampedToTheSlots() {
        assertEquals(0, nearestSlot(-0.4f, lastSlot = 3))
        assertEquals(3, nearestSlot(3.7f, lastSlot = 3))
    }

    private val tops = floatArrayOf(0f, 40f, 104f)
    private val heights = floatArrayOf(40f, 64f, 40f)

    @Test
    fun atAnIntegerPositionTheSpanIsThatRow() {
        assertEquals(0f to 40f, rowSpan(0f, tops, heights))
        assertEquals(40f to 64f, rowSpan(1f, tops, heights))
        assertEquals(104f to 40f, rowSpan(2f, tops, heights))
    }

    @Test
    fun betweenTwoRowsTheSpanIsInterpolated() {
        // Half way from the 40 dp row 0 to the 64 dp row 1: the top is the midpoint of the two tops, the height 52 dp.
        val (top, height) = rowSpan(0.5f, tops, heights)
        assertEquals(20f, top, eps)
        assertEquals(52f, height, eps)
        val (top2, height2) = rowSpan(1.5f, floatArrayOf(0f, 40f, 104f), floatArrayOf(40f, 40f, 64f))
        assertEquals(72f, top2, eps)
        assertEquals(52f, height2, eps)
    }

    @Test
    fun aPositionOutsideTheRowsClampsToTheFirstOrLastRow() {
        assertEquals(0f to 40f, rowSpan(-0.6f, tops, heights))
        assertEquals(104f to 40f, rowSpan(2.8f, tops, heights))
    }
}
