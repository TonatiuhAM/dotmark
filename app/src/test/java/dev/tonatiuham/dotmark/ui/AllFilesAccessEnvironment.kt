package dev.tonatiuham.dotmark.ui

import android.os.Environment
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowEnvironment

/**
 * The other side of [NoAllFilesAccessEnvironment]: Robolectric has no model of the "All files access" switch, so a test that
 * launches the real `MainActivity` over a journal registers this shadow in `@Config(shadows = ...)` and the access reads as
 * granted. It extends the stock shadow so the rest of `Environment` behaves as before.
 */
@Implements(Environment::class)
class AllFilesAccessEnvironment : ShadowEnvironment() {
    companion object {
        @JvmStatic
        @Implementation
        fun isExternalStorageManager(): Boolean = true
    }
}
