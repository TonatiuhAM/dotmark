package dev.tonatiuham.dotmark.data

import android.os.Environment

/**
 * Real [PermissionChecker]. It stores nothing: every call asks the system, so a
 * revocation is detected by the next check (spec 04 section 3.1 step 5).
 * minSdk is 31, so no version guard is needed.
 */
class AndroidPermissionChecker : PermissionChecker {
    override fun hasAllFilesAccess(): Boolean = Environment.isExternalStorageManager()
}
