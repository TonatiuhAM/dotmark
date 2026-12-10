package dev.tonatiuham.dotmark.ui.motion

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Spec 01 section 8 tokens (ADR-106, ADR-107, ADR-229) checked by value, and the press feedback read under
 * Robolectric SDK 36.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MotionTokensTest {
    @get:Rule val rule = createComposeRule()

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

    /** `spring.morph.*` (ADR-236): reduce motion replaces them like every other spring. */
    @Test
    fun theMorphSpringsEqualSpecSection8AndGiveWayToReduceMotion() {
        assertSpring(Springs.morphOpen, 0.80f, 247f)
        assertSpring(Springs.morphClose, 1.00f, 504f)
        for (token in listOf(Springs.morphOpen, Springs.morphClose)) {
            val moving = token.spec<Float>(reduce = false)
            assertEquals(token.dampingRatio, moving.dampingRatio, 0f)
            assertEquals(token.stiffness, moving.stiffness, 0f)
            val reduced = token.spec<Float>(reduce = true)
            assertEquals(Springs.reduced.dampingRatio, reduced.dampingRatio, 0f)
            assertEquals(Springs.reduced.stiffness, reduced.stiffness, 0f)
        }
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
    fun pressScaleControlIs092AndPressScaleStays096() {
        assertEquals(0.92f, MotionTokens.PRESS_SCALE_CONTROL, 0f)
        assertEquals(0.96f, MotionTokens.PRESS_SCALE, 0f)
    }

    /**
     * Holds a finger on a Box whose press drives [rememberPressFeedback] (with [scale], or the default when null),
     * lets the main clock run well past `spring.press`, and returns the feedback read while still pressed.
     */
    private fun pressedFeedback(scale: Float?): PressFeedback {
        var feedback: PressFeedback? = null
        rule.setContent {
            val source = remember { MutableInteractionSource() }
            feedback = if (scale == null) rememberPressFeedback(source) else rememberPressFeedback(source, scale)
            Box(
                Modifier
                    .size(52.dp)
                    .testTag("pressed")
                    .clickable(interactionSource = source, indication = null) {},
            )
        }
        rule.onNodeWithTag("pressed").performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(1_000)
        rule.waitForIdle()
        return checkNotNull(feedback)
    }

    @Test
    fun aControlPressSettlesAtPressScaleControl() {
        val feedback = pressedFeedback(MotionTokens.PRESS_SCALE_CONTROL)
        assertEquals(0.92f, feedback.scale, 0.001f)
        assertEquals(MotionTokens.PRESS_BRIGHTEN, feedback.brighten, 0.001f)
    }

    @Test
    fun theDefaultPressStillSettlesAtPressScale() {
        val feedback = pressedFeedback(null)
        assertEquals(0.96f, feedback.scale, 0.001f)
        assertEquals(MotionTokens.PRESS_BRIGHTEN, feedback.brighten, 0.001f)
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
