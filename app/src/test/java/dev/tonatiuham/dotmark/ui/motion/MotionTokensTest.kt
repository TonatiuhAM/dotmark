package dev.tonatiuham.dotmark.ui.motion

import android.view.HapticFeedbackConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Spec 01 section 8 tokens (ADR-106, ADR-107) checked by value on the JVM. */
class MotionTokensTest {
    private fun assertSpring(token: SpringToken, damping: Float, stiffness: Float) {
        assertEquals(damping, token.dampingRatio, 0f)
        assertEquals(stiffness, token.stiffness, 0f)
    }

    @Test
    fun springsEqualSpecSection8() {
        assertSpring(Springs.smooth, 1.00f, 157.9f)
        assertSpring(Springs.snappy, 0.85f, 157.9f)
        assertSpring(Springs.bouncy, 0.70f, 157.9f)
        assertSpring(Springs.press, 0.90f, 987.0f)
        assertSpring(Springs.reduced, 1.00f, 322.3f)
    }

    @Test
    fun timingAndPressTokensEqualSpecSection8() {
        assertEquals(180, MotionTokens.FADE_MS)
        assertEquals(150, MotionTokens.FADE_REDUCED_MS)
        assertEquals(0.96f, MotionTokens.PRESS_SCALE, 0f)
        assertEquals(0.10f, MotionTokens.PRESS_BRIGHTEN, 0f)
        assertEquals(0.55f, MotionTokens.OVERSCROLL_RESISTANCE, 0f)
    }

    @Test
    fun reduceMotionIsOnlyAnimatorScaleZero() {
        assertTrue(isReduceMotion(0f))
        assertFalse(isReduceMotion(1f))
        assertFalse(isReduceMotion(0.5f))
    }

    @Test
    fun checkIsKeyboardTapOnEveryApiLevel() {
        assertEquals(HapticFeedbackConstants.KEYBOARD_TAP, hapticConstantFor(HapticMoment.CHECK, 31))
        assertEquals(HapticFeedbackConstants.KEYBOARD_TAP, hapticConstantFor(HapticMoment.CHECK, 34))
    }

    @Test
    fun swipeThresholdUsesGestureThresholdOnApi34AndContextClickBefore() {
        assertEquals(HapticFeedbackConstants.CONTEXT_CLICK, hapticConstantFor(HapticMoment.SWIPE_THRESHOLD, 33))
        assertEquals(
            HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE,
            hapticConstantFor(HapticMoment.SWIPE_THRESHOLD, 34),
        )
    }

    @Test
    fun migrateIsContextClickOnEveryApiLevel() {
        assertEquals(HapticFeedbackConstants.CONTEXT_CLICK, hapticConstantFor(HapticMoment.MIGRATE, 31))
        assertEquals(HapticFeedbackConstants.CONTEXT_CLICK, hapticConstantFor(HapticMoment.MIGRATE, 36))
    }

    @Test
    fun ritualDecisionUsesSegmentTickOnApi34AndContextClickBefore() {
        assertEquals(HapticFeedbackConstants.CONTEXT_CLICK, hapticConstantFor(HapticMoment.RITUAL_DECISION, 33))
        assertEquals(HapticFeedbackConstants.SEGMENT_TICK, hapticConstantFor(HapticMoment.RITUAL_DECISION, 34))
    }
}
