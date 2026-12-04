package dev.tonatiuham.dotmark.data

import java.nio.file.Path

/**
 * Atomic replacement of the journal (spec 04 sections 3.4 to 3.6, ADR-011, ADR-071): the new bytes go to a
 * hidden temporary file in the same directory, are forced to storage, and then replace the original with one
 * atomic move. Any failure leaves the original untouched and removes the temporary.
 */
class AtomicWriter(private val ops: FileOps) {
    /** `.<name>.dotmark-tmp` in the target's directory; derived from the target's file name only. */
    fun tempFor(target: Path): Path =
        target.resolveSibling("." + target.fileName + ".dotmark-tmp")

    /** Writes [bytes] exactly as given (no charset round trip) over [target]; rethrows the first failure. */
    fun write(target: Path, bytes: ByteArray) {
        val temp = tempFor(target)
        try {
            // A leftover (or planted link) is deleted first so CREATE_NEW never follows or reuses it.
            ops.deleteIfExists(temp)
            ops.writeNew(temp, bytes)
            ops.replace(temp, target)
        } catch (failure: Throwable) {
            try {
                ops.deleteIfExists(temp)
            } catch (_: Throwable) {
                // the original failure is the one to report
            }
            throw failure
        }
    }

    /** Deletes this target's own orphan temporary, nothing else (D-14). True when one was deleted. */
    fun cleanupOrphan(target: Path): Boolean = ops.deleteIfExists(tempFor(target))
}
