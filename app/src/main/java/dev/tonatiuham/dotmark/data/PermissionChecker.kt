package dev.tonatiuham.dotmark.data

/**
 * Seam over the All files access state (ADR-008, spec 04 section 3.1). It has no
 * platform import so JVM tests can use a lambda over a mutable flag.
 */
fun interface PermissionChecker {
    /** True when the app currently has All files access; asked anew on every call. */
    fun hasAllFilesAccess(): Boolean
}
