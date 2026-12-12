package dev.tonatiuham.dotmark.ui.motion

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView

/** The moments of spec 01 section 8 that carry a haptic (ADR-107); [LONG_PRESS] opens the menu of a task (ADR-250 (c)). */
enum class HapticMoment { CHECK, SWIPE_THRESHOLD, MIGRATE, RITUAL_DECISION, LONG_PRESS }

/**
 * `haptic.*` tokens of spec 01 section 8 (ADR-107). API 34 added `GESTURE_THRESHOLD_ACTIVATE` and `SEGMENT_TICK`;
 * on API 31 to 33 those two moments fall back to `CONTEXT_CLICK`.
 */
fun hapticConstantFor(moment: HapticMoment, sdkInt: Int): Int {
    val hasApi34Constants = sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
    return when (moment) {
        HapticMoment.CHECK -> HapticFeedbackConstants.KEYBOARD_TAP
        HapticMoment.SWIPE_THRESHOLD ->
            if (hasApi34Constants) HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE else HapticFeedbackConstants.CONTEXT_CLICK
        HapticMoment.MIGRATE -> HapticFeedbackConstants.CONTEXT_CLICK
        HapticMoment.RITUAL_DECISION ->
            if (hasApi34Constants) HapticFeedbackConstants.SEGMENT_TICK else HapticFeedbackConstants.CONTEXT_CLICK
        HapticMoment.LONG_PRESS -> HapticFeedbackConstants.LONG_PRESS
    }
}

/** Plays the haptic of a [HapticMoment]. */
fun interface Haptics {
    fun perform(moment: HapticMoment)
}

/** A no-op by default so previews and tests need no view; the root provides [rememberViewHaptics]. */
val LocalHaptics = staticCompositionLocalOf { Haptics { } }

/** Haptics played through the current view with the constant for this device's API level. */
@Composable
fun rememberViewHaptics(): Haptics {
    val view = LocalView.current
    return remember(view) {
        Haptics { moment -> view.performHapticFeedback(hapticConstantFor(moment, Build.VERSION.SDK_INT)) }
    }
}
