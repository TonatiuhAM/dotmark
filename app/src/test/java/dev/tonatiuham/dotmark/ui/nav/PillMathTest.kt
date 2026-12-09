package dev.tonatiuham.dotmark.ui.nav

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The pure geometry of the pill (UI-SPEC P-12, P-13, P-6; spec 17 §3.2, §4.3): the "gota" stretch, the slot a drag
 * settles on, the span of the pill between two "Pantallas" rows of different height, and the capsule drag's speed (an
 * EMA of dy/dt, because `snapTo` zeroes the animation velocity during a drag) and clamped position.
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

    @Test
    fun theFirstSpeedSampleIsWeightedByTheFactor() {
        // 6 dp in 10 ms is 600 dp/s; from rest with the factor 0,5 the estimate is half of it.
        assertEquals(300f, emaSpeed(previous = 0f, deltaDp = 6f, deltaMillis = 10L, factor = 0.5f), eps)
    }

    @Test
    fun repeatedSpeedSamplesConvergeWithinTenSteps() {
        var speed = 0f
        repeat(10) { speed = emaSpeed(previous = speed, deltaDp = 6f, deltaMillis = 10L) }
        assertEquals(600f, speed, 1f)
    }

    @Test
    fun theSpeedIsAbsoluteSoAnUpwardDragCountsTheSame() {
        assertEquals(300f, emaSpeed(previous = 0f, deltaDp = -6f, deltaMillis = 10L), eps)
    }

    @Test
    fun aZeroTimeDeltaLeavesThePreviousSpeed() {
        assertEquals(250f, emaSpeed(previous = 250f, deltaDp = 6f, deltaMillis = 0L), eps)
    }

    @Test
    fun aDragOfOneAndAHalfSlotsFromSlotOneIsAtTwoAndAHalf() {
        val slotPx = 52f * 2.625f
        assertEquals(2.5f, dragPosition(start = 1f, deltaPx = 1.5f * slotPx, slotPx = slotPx, lastSlot = 3), eps)
        assertEquals(0.25f, dragPosition(start = 1f, deltaPx = -0.75f * slotPx, slotPx = slotPx, lastSlot = 3), eps)
    }

    @Test
    fun theDragPositionClampsBetweenTheFirstAndTheLastSegment() {
        val slotPx = 52f * 2.625f
        assertEquals(0f, dragPosition(start = 1f, deltaPx = -4f * slotPx, slotPx = slotPx, lastSlot = 3), eps)
        assertEquals(3f, dragPosition(start = 1f, deltaPx = 9f * slotPx, slotPx = slotPx, lastSlot = 3), eps)
    }

    @Test
    fun aOneSegmentHopDragAtThreeHundredDpPerSecondStretchesTwentyPercent() {
        // 3 dp every 10 ms is 300 dp/s; once the EMA has settled the stretch is that of a one-segment hop (P-13).
        var speed = 0f
        repeat(20) { speed = emaSpeed(previous = speed, deltaDp = 3f, deltaMillis = 10L) }
        assertEquals(1.2f, stretchFactor(speed, reduceMotion = false), 1e-3f)
    }
}
