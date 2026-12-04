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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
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
}
