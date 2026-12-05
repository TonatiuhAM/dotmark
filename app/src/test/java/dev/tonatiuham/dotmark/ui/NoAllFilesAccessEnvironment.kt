package dev.tonatiuham.dotmark.ui

import android.os.Environment
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowEnvironment

/**
 * Robolectric has no model of the "All files access" switch: the real `Environment.isExternalStorageManager()` throws
 * `ArrayIndexOutOfBoundsException` in the sandbox. A test that launches the real `MainActivity` (so the real
 * `AndroidPermissionChecker`) registers this shadow in `@Config(shadows = ...)`; the access then reads as not granted, as
 * on a clean install. It extends the stock shadow so the rest of `Environment` behaves as before.
 */
@Implements(Environment::class)
class NoAllFilesAccessEnvironment : ShadowEnvironment() {
    companion object {
        @JvmStatic
        @Implementation
        fun isExternalStorageManager(): Boolean = false
    }
}
