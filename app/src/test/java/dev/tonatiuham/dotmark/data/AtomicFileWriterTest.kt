package dev.tonatiuham.dotmark.data

import dev.tonatiuham.dotmark.core.dates.SpanishDates
import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.model.ParseResult
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.parse.LosslessCodec
import dev.tonatiuham.dotmark.core.writer.StateEdits
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.Path
import java.time.LocalDate

class AtomicFileWriterTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val ops = NioFileOps()

    @Test
    fun coreEditWrittenAtomically() {
        val dir = folder.root.toPath()
        val target = dir.resolve("bujo.md")
        val heading = SpanishDates.formatDayHeading(LocalDate.of(2026, 12, 1))
        val before = "# 2026\n\n$heading\n- [ ] Pagar luz\n"
        val expected = "# 2026\n\n$heading\n- [x] Pagar luz\n"
        java.nio.file.Files.write(target, before.toByteArray(Charsets.UTF_8))

        val document = (LosslessCodec.read(ops.read(target)) as ParseResult.Ok).document
        val model = JournalParser.parse(document)
        val outcome = StateEdits.tapCircle(model, 3)
        assertTrue(outcome is EditOutcome.Ready)
        val applied = EditApplier.apply(document, (outcome as EditOutcome.Ready).edit)
        assertTrue(applied is ApplyResult.Applied)
        val newBytes = LosslessCodec.write((applied as ApplyResult.Applied).document)

        val writer = AtomicWriter(ops)
        writer.write(target, newBytes)

        assertArrayEquals(expected.toByteArray(Charsets.UTF_8), ops.read(target))
        assertFalse(ops.exists(writer.tempFor(target)))
        assertEquals(listOf("bujo.md"), ops.list(dir))
    }

    @Test
    fun tempNameIsHiddenSibling() {
        val dir = folder.root.toPath()
        val writer = AtomicWriter(ops)
        assertEquals(dir.resolve(".bujo.md.dotmark-tmp"), writer.tempFor(dir.resolve("bujo.md")))
        assertEquals(dir.resolve("..bujo.md.dotmark-tmp"), writer.tempFor(dir.resolve(".bujo.md")))
    }

    private val original = "# 2026\n\n- [ ] original\n".toByteArray(Charsets.UTF_8)
    private val replacement = "# 2026\n\n- [x] replacement\n".toByteArray(Charsets.UTF_8)

    private fun journal(): Path {
        val target = folder.root.toPath().resolve("bujo.md")
        Files.write(target, original)
        return target
    }

    private fun assertFailureLeavesOriginal(point: FaultyFileOps.FailPoint) {
        val target = journal()
        val faulty = FaultyFileOps().also { it.failAt = point }
        val writer = AtomicWriter(faulty)
        var thrown: Exception? = null
        try {
            writer.write(target, replacement)
        } catch (e: IOException) {
            thrown = e
        }
        assertNotNull("the IOException must propagate", thrown)
        assertArrayEquals(original, Files.readAllBytes(target))
        assertFalse(Files.exists(writer.tempFor(target)))
        assertEquals(listOf("bujo.md"), ops.list(folder.root.toPath()))
    }

    @Test
    fun failWhileWritingTemp() {
        assertFailureLeavesOriginal(FaultyFileOps.FailPoint.TEMP_WRITE)
    }

    @Test
    fun failAfterPartialTemp() {
        assertFailureLeavesOriginal(FaultyFileOps.FailPoint.TEMP_WRITE_PARTIAL)
    }

    @Test
    fun failInMove() {
        val target = journal()
        val faulty = FaultyFileOps().also { it.failAt = FaultyFileOps.FailPoint.REPLACE }
        val writer = AtomicWriter(faulty)
        var thrown: Exception? = null
        try {
            writer.write(target, replacement)
        } catch (e: AtomicMoveNotSupportedException) {
            thrown = e
        }
        assertNotNull("the move exception must propagate", thrown)
        assertArrayEquals(original, Files.readAllBytes(target))
        assertFalse(Files.exists(writer.tempFor(target)))
        assertEquals(listOf("bujo.md"), ops.list(folder.root.toPath()))
    }

    @Test
    fun staleTempIsReplaced() {
        val target = journal()
        val writer = AtomicWriter(ops)
        Files.write(writer.tempFor(target), "garbage that is longer than the new bytes, left by a crash".toByteArray())

        writer.write(target, replacement)

        assertArrayEquals(replacement, Files.readAllBytes(target))
        assertFalse(Files.exists(writer.tempFor(target)))
        assertEquals(listOf("bujo.md"), ops.list(folder.root.toPath()))
    }

    @Test
    fun plantedSymlinkTempDoesNotRedirect() {
        val dir = folder.root.toPath()
        val target = journal()
        val other = dir.resolve("other.txt")
        val otherBytes = "not the journal".toByteArray(Charsets.UTF_8)
        Files.write(other, otherBytes)
        val writer = AtomicWriter(ops)
        Files.createSymbolicLink(writer.tempFor(target), other)

        writer.write(target, replacement)

        assertArrayEquals(otherBytes, Files.readAllBytes(other))
        assertArrayEquals(replacement, Files.readAllBytes(target))
        assertFalse(Files.exists(writer.tempFor(target), LinkOption.NOFOLLOW_LINKS))
        assertEquals(listOf("bujo.md", "other.txt"), ops.list(dir))
    }

    @Test
    fun bytesWrittenUnchanged() {
        val target = journal()
        val bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
        val body = "# 2026\r\n\r\n- [ ] Café ☕\n- [x] mixto\r\nsin final".toByteArray(Charsets.UTF_8)
        val bytes = bom + body

        AtomicWriter(ops).write(target, bytes)

        assertArrayEquals(bytes, Files.readAllBytes(target))
    }

    @Test
    fun cleanupOrphanDeletesOnlyOwnTemp() {
        val dir = folder.root.toPath()
        val target = journal()
        val own = dir.resolve(".bujo.md.dotmark-tmp")
        val foreign = dir.resolve(".otro.md.dotmark-tmp")
        val visible = dir.resolve("x.dotmark-tmp")
        listOf(own, foreign, visible).forEach { Files.write(it, "t".toByteArray()) }
        val writer = AtomicWriter(ops)

        assertTrue(writer.cleanupOrphan(target))

        assertFalse(Files.exists(own))
        assertTrue(Files.exists(foreign))
        assertTrue(Files.exists(visible))
        assertArrayEquals(original, Files.readAllBytes(target))
        assertFalse(writer.cleanupOrphan(target))
        assertEquals(listOf(".otro.md.dotmark-tmp", "bujo.md", "x.dotmark-tmp"), ops.list(dir))
    }
}
