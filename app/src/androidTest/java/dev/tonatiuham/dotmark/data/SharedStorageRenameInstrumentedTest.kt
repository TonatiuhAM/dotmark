package dev.tonatiuham.dotmark.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tonatiuham.dotmark.core.action.Actions
import dev.tonatiuham.dotmark.core.dates.SpanishDates
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDate
import java.util.concurrent.CopyOnWriteArrayList

/** Records the targets of `writeNew` and `replace` while delegating to the real [FileOps]. */
private class RecordingFileOps(private val real: FileOps = NioFileOps()) : FileOps by real {
    val writeNewTargets = CopyOnWriteArrayList<Path>()
    val replaces = CopyOnWriteArrayList<Pair<Path, Path>>()

    override fun writeNew(path: Path, bytes: ByteArray) {
        writeNewTargets.add(path)
        real.writeNew(path, bytes)
    }

    override fun replace(source: Path, target: Path) {
        replaces.add(source to target)
        real.replace(source, target)
    }
}

/** A [FileOps] whose `replace` always fails, as an atomic move refused by the file system would. */
private class FailingReplaceFileOps(private val real: FileOps = NioFileOps()) : FileOps by real {
    override fun replace(source: Path, target: Path) {
        throw IOException("simulated rename failure")
    }
}

/** SYNC-03 on the Z Fold's shared storage: hidden temp in the same directory and one atomic rename (A2, A3). */
@RunWith(AndroidJUnit4::class)
class SharedStorageRenameInstrumentedTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var dir: Path

    private val day = LocalDate.of(2026, 12, 1)
    private val original = "# 2026\n\n${SpanishDates.formatDayHeading(day)}\n- [ ] a\n"

    @Before
    fun setUp() {
        dir = InstrumentedFiles.newDir()
    }

    @After
    fun tearDown() {
        scope.cancel()
        InstrumentedFiles.deleteDir(dir)
    }

    @Test
    fun writeUsesHiddenTempAndRename() = runBlocking {
        val file = dir.resolve("bujo.md")
        Files.write(file, original.toByteArray(Charsets.UTF_8))
        val ops = RecordingFileOps()
        val repo = InstrumentedFiles.repository(scope, ops = ops)

        repo.setActiveFile(file.toString())
        assertTrue("state was ${repo.state.value}", repo.state.value is RepositoryState.Loaded)

        val outcome = repo.write(Actions.createEntry(day, NewEntryKind.TASK, "b", emptyList()), file.toString())
        assertTrue("outcome was $outcome", outcome is WriteOutcome.Written)

        assertEquals(listOf(dir.resolve(".bujo.md.dotmark-tmp")), ops.writeNewTargets.toList())
        assertEquals(listOf(dir.resolve(".bujo.md.dotmark-tmp") to file), ops.replaces.toList())
        assertArrayEquals((original + "- [ ] b\n").toByteArray(Charsets.UTF_8), Files.readAllBytes(file))
        assertEquals(listOf("bujo.md"), NioFileOps().list(dir))
    }

    @Test
    fun failedRenameLeavesOriginal() = runBlocking {
        val file = dir.resolve("bujo.md")
        val originalBytes = original.toByteArray(Charsets.UTF_8)
        Files.write(file, originalBytes)
        val repo = InstrumentedFiles.repository(scope, ops = FailingReplaceFileOps())

        repo.setActiveFile(file.toString())
        val outcome = repo.write(Actions.createEntry(day, NewEntryKind.TASK, "b", emptyList()), file.toString())

        assertTrue("outcome was $outcome", outcome is WriteOutcome.Failed)
        assertArrayEquals(originalBytes, Files.readAllBytes(file))
        assertEquals(listOf("bujo.md"), NioFileOps().list(dir))
    }
}
