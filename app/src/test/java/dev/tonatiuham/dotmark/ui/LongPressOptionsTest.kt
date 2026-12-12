package dev.tonatiuham.dotmark.ui

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.ui.components.longPressOptions
import dev.tonatiuham.dotmark.ui.motion.HapticMoment
import dev.tonatiuham.dotmark.ui.motion.Haptics
import dev.tonatiuham.dotmark.ui.motion.LocalHaptics
import dev.tonatiuham.dotmark.ui.motion.hapticConstantFor
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The long press of a card (spec 06 §3.4.4, ADR-250 (c)): it fires after the system's long-press timeout with the system
 * long-press haptic and keeps the tap under it from firing; a tap still taps, and a finger that moves before the timeout
 * is a swipe or a scroll and opens nothing.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LongPressOptionsTest {
    @get:Rule val rule = createComposeRule()

    private val haptics = mutableListOf<HapticMoment>()
    private var longPresses = 0
    private var taps = 0

    private fun setUp(enabled: Boolean = true) {
        rule.setContent {
            CompositionLocalProvider(LocalHaptics provides Haptics { haptics += it }) {
                Box(Modifier.size(300.dp, 80.dp).testTag("card").longPressOptions(enabled) { longPresses++ }) {
                    Box(Modifier.size(300.dp, 80.dp).clickable { taps++ })
                }
            }
        }
    }

    @Test
    fun aLongPressFiresOnceWithTheLongPressHapticAndNoTap() {
        setUp()
        rule.onNodeWithTag("card").performTouchInput { longClick() }
        rule.waitForIdle()
        assertEquals(1, longPresses)
        assertEquals("the tap under it does not fire", 0, taps)
        assertEquals(listOf(HapticMoment.LONG_PRESS), haptics)
    }

    @Test
    fun aTapStillTapsAndIsNoLongPress() {
        setUp()
        rule.onNodeWithTag("card").performTouchInput { click() }
        rule.waitForIdle()
        assertEquals(1, taps)
        assertEquals(0, longPresses)
        assertEquals(emptyList<HapticMoment>(), haptics)
    }

    @Test
    fun aFingerThatMovesBeforeTheTimeoutIsNoLongPress() {
        setUp()
        rule.onNodeWithTag("card").performTouchInput {
            swipe(Offset(width * 0.8f, centerY), Offset(width * 0.1f, centerY), durationMillis = 1_000)
        }
        rule.onNodeWithTag("card").performTouchInput {
            swipe(Offset(centerX, height * 0.9f), Offset(centerX, height * 0.1f), durationMillis = 1_000)
        }
        rule.waitForIdle()
        assertEquals(0, longPresses)
        assertEquals(emptyList<HapticMoment>(), haptics)
    }

    @Test
    fun disabledItDoesNothingAndTheTapStillTaps() {
        setUp(enabled = false)
        rule.onNodeWithTag("card").performTouchInput { longClick() }
        rule.waitForIdle()
        assertEquals(0, longPresses)
        assertEquals(emptyList<HapticMoment>(), haptics)
    }

    @Test
    fun theLongPressHapticIsTheSystemOne() {
        assertEquals(HapticFeedbackConstants.LONG_PRESS, hapticConstantFor(HapticMoment.LONG_PRESS, 31))
        assertEquals(HapticFeedbackConstants.LONG_PRESS, hapticConstantFor(HapticMoment.LONG_PRESS, 34))
    }
}
