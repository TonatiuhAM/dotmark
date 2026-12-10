package dev.tonatiuham.dotmark.ui.motion

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.platform.LocalContext

/** Whether reduce motion is on. Provided once at the root; false by default so previews and tests need no setup. */
val LocalReduceMotion = staticCompositionLocalOf { false }

/**
 * Reduce motion is read as `ANIMATOR_DURATION_SCALE == 0` (best effort, assumption A6: the Samsung "remove
 * animations" switch is checked on the device in plan 04-19).
 */
fun isReduceMotion(animatorDurationScale: Float): Boolean = animatorDurationScale == 0f

/**
 * Reduce motion is the animations of the system turned off, and with them off Compose ends every animation at once; run in
 * this context, the fade of spec 18 section 4.3 lasts its 150 ms all the same.
 */
internal object FullSpeed : MotionDurationScale {
    override val scaleFactor: Float get() = 1f
}

/** Reads `Settings.Global.ANIMATOR_DURATION_SCALE`; any failure means motion on, never a crash (T-04-08). */
@Composable
fun rememberSystemReduceMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) {
        val scale = runCatching {
            Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
        isReduceMotion(scale)
    }
}
