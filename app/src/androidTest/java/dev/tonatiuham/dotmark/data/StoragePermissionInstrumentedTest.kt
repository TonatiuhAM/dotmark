package dev.tonatiuham.dotmark.data

import android.os.Environment
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.tonatiuham.dotmark.core.action.Actions
import dev.tonatiuham.dotmark.core.dates.SpanishDates
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicInteger

/**
 * Counts every call that reads, writes, moves, deletes or lists a file. `exists` is not counted: the recents list
 * asks it about each recent path (a stat, spec 04 section 3.2), which reads nothing of the file.
 */
private class CountingFileOps(private val real: FileOps = NioFileOps()) : FileOps by real {
    val calls = AtomicInteger()

    override fun read(path: Path): ByteArray {
        calls.incrementAndGet()
        return real.read(path)
    }

    override fun writeNew(path: Path, bytes: ByteArray) {
        calls.incrementAndGet()
        real.writeNew(path, bytes)
    }

    override fun replace(source: Path, target: Path) {
        calls.incrementAndGet()
        real.replace(source, target)
    }

    override fun deleteIfExists(path: Path): Boolean {
        calls.incrementAndGet()
        return real.deleteIfExists(path)
    }

    override fun list(directory: Path): List<String> {
        calls.incrementAndGet()
        return real.list(directory)
    }
}

/**
 * SYNC-01 on the Z Fold: the real All files access state. `grantedLoads` runs by default; `revokedReportsNoPermission`
 * runs only with `-e expectRevoked true` after the user turned the access off in system settings (plan 03-09 Task 3).
 */
@RunWith(AndroidJUnit4::class)
class StoragePermissionInstrumentedTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var dir: Path? = null

    private fun expectRevoked(): Boolean =
        InstrumentationRegistry.getArguments().getString("expectRevoked") == "true"

    @After
    fun tearDown() {
        scope.cancel()
        dir?.let { InstrumentedFiles.deleteDir(it) }
    }

    @Test
    fun grantedLoads() = runBlocking {
        assumeFalse(expectRevoked())
        assertTrue(AndroidPermissionChecker().hasAllFilesAccess())
        val created = InstrumentedFiles.newDir()
        dir = created
        val file = created.resolve("bujo.md")
        Files.write(file, "# 2026\n\n${SpanishDates.formatDayHeading(LocalDate.of(2026, 12, 1))}\n- [ ] a\n".toByteArray())
        val repo = InstrumentedFiles.repository(scope)

        repo.setActiveFile(file.toString())

        assertTrue("state was ${repo.state.value}", repo.state.value is RepositoryState.Loaded)
    }

    @Test
    fun revokedReportsNoPermission() = runBlocking {
        assumeTrue(expectRevoked())
        assertFalse(AndroidPermissionChecker().hasAllFilesAccess())
        val never = Environment.getExternalStorageDirectory().toPath()
            .resolve("dotmark-instrumented-revoked").resolve("bujo.md")
        val ops = CountingFileOps()
        val repo = InstrumentedFiles.repository(scope, ops = ops)

        repo.setActiveFile(never.toString())
        assertEquals(RepositoryState.NoPermission, repo.state.value)

        val outcome = repo.write(Actions.createEntry(LocalDate.of(2026, 12, 1), NewEntryKind.TASK, "x", emptyList()), never.toString())
        assertEquals(WriteOutcome.NotWritable(NotWritableReason.NO_PERMISSION), outcome)
        assertEquals(0, ops.calls.get())
    }
}
