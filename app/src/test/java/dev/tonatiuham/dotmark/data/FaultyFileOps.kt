package dev.tonatiuham.dotmark.data

import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Path

/**
 * Test double over a real [FileOps] that fails at a chosen step ([failAt]). [beforeWriteNew] and
 * [beforeReplace] are hooks for later plans (they run before the delegate call, e.g. to change the file
 * between the re-read and the rename).
 */
class FaultyFileOps(private val real: FileOps = NioFileOps()) : FileOps {
    enum class FailPoint { TEMP_WRITE, TEMP_WRITE_PARTIAL, REPLACE }

    var failAt: FailPoint? = null

    /** When set, [read] throws it instead of reading (a file that exists but cannot be read, plan 04-18). */
    var failRead: IOException? = null

    /** How many times [read] was called, and how many times a temp file was created or a file replaced (plan 04-18). */
    var reads = 0
        private set
    var writes = 0
        private set
    var beforeWriteNew: (Path) -> Unit = {}
    var beforeReplace: (Path, Path) -> Unit = { _, _ -> }

    override fun read(path: Path): ByteArray {
        reads++
        failRead?.let { throw it }
        return real.read(path)
    }

    override fun exists(path: Path): Boolean = real.exists(path)

    override fun writeNew(path: Path, bytes: ByteArray) {
        writes++
        beforeWriteNew(path)
        when (failAt) {
            FailPoint.TEMP_WRITE -> throw IOException("injected: temp write")
            FailPoint.TEMP_WRITE_PARTIAL -> {
                real.writeNew(path, bytes.copyOfRange(0, bytes.size / 2))
                throw IOException("injected: partial temp write")
            }
            else -> real.writeNew(path, bytes)
        }
    }

    override fun replace(source: Path, target: Path) {
        writes++
        beforeReplace(source, target)
        if (failAt == FailPoint.REPLACE) {
            throw AtomicMoveNotSupportedException(source.toString(), target.toString(), "injected")
        }
        real.replace(source, target)
    }

    override fun deleteIfExists(path: Path): Boolean = real.deleteIfExists(path)

    override fun list(directory: Path): List<String> = real.list(directory)
}
