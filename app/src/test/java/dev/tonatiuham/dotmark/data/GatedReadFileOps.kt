package dev.tonatiuham.dotmark.data

import java.nio.file.Path
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Test double over a real [FileOps] whose [read] of one chosen file can be held: [hold] arms the gate for a path, the next
 * read of that path signals [awaitHeld] and then waits until [release]. It stands for a slow disk or a large file, so a
 * test can act while the repository is in the middle of loading that file (it holds its mutex meanwhile). Every other
 * call goes straight to [real].
 */
class GatedReadFileOps(private val real: FileOps = NioFileOps()) : FileOps {
    private class Gate(val path: Path) {
        val entered = CountDownLatch(1)
        val open = CountDownLatch(1)
    }

    @Volatile private var gate: Gate? = null

    private val readCounts = java.util.concurrent.ConcurrentHashMap<Path, Int>()

    /** How many times [path] was read. */
    fun reads(path: Path): Int = readCounts[path] ?: 0

    /** The next read of [path] waits for [release]. */
    fun hold(path: Path) {
        gate = Gate(path)
    }

    /** Waits until the held read has started; false when it did not start within [timeoutMillis]. */
    fun awaitHeld(timeoutMillis: Long = 5_000): Boolean =
        gate?.entered?.await(timeoutMillis, TimeUnit.MILLISECONDS) ?: false

    /** Lets the held read go on and disarms the gate. */
    fun release() {
        val held = gate
        gate = null
        held?.open?.countDown()
    }

    override fun read(path: Path): ByteArray {
        readCounts.merge(path, 1, Int::plus)
        val held = gate
        if (held != null && held.path == path) {
            held.entered.countDown()
            check(held.open.await(10, TimeUnit.SECONDS)) { "the held read was never released" }
        }
        return real.read(path)
    }

    override fun exists(path: Path): Boolean = real.exists(path)

    override fun writeNew(path: Path, bytes: ByteArray) = real.writeNew(path, bytes)

    override fun replace(source: Path, target: Path) = real.replace(source, target)

    override fun deleteIfExists(path: Path): Boolean = real.deleteIfExists(path)

    override fun list(directory: Path): List<String> = real.list(directory)
}
