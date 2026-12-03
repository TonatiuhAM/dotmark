package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.edit.LineOp
import dev.tonatiuham.dotmark.core.model.ParseResult
import dev.tonatiuham.dotmark.core.model.RawLine
import dev.tonatiuham.dotmark.core.parse.LosslessCodec
import dev.tonatiuham.dotmark.core.testsupport.Fixtures
import dev.tonatiuham.dotmark.core.testsupport.LineDiff
import dev.tonatiuham.dotmark.core.testsupport.bytes
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test

class EditInverseTest {
    @Test
    fun specExampleToggleTask1() {
        val before = fixtureDoc("spec-example.md")
        val line5 = before.lines[5]
        assertEquals("- [ ] \$PSICO: Tarea 1 de psico", line5.text)
        val edit = Edit(listOf(LineOp.ReplaceStateChar(5, line5, offset = 3, from = " ", to = "x")))

        val applied = EditApplier.apply(before, edit) as ApplyResult.Applied
        val expected = LineDiff.expect(before).replace(5, "- [x] \$PSICO: Tarea 1 de psico").lines()
        LineDiff.assertLines(expected, applied.document, redact = false)
        assertEquals(RawLine("- [x] \$PSICO: Tarea 1 de psico", "\n"), applied.document.lines[5])

        LineDiff.assertInverseRestores(before, edit)
    }

    @Test
    fun realFixtureFirstPendingTaskToggle() {
        val bytes = Fixtures.private("bullet-journal.md")
        assumeTrue("real fixture absent", bytes != null)
        val parsed = LosslessCodec.read(bytes!!)
        assumeTrue("real fixture not valid UTF-8", parsed is ParseResult.Ok)
        val before = (parsed as ParseResult.Ok).document
        val index = before.lines.indexOfFirst { it.text.startsWith("- [ ] ") }
        assumeTrue("no pending task in the real fixture", index >= 0)

        val edit = Edit(listOf(LineOp.ReplaceStateChar(index, before.lines[index], offset = 3, from = " ", to = "x")))
        val applied = EditApplier.apply(before, edit) as ApplyResult.Applied
        val oldLine = before.lines[index]
        val newText = oldLine.text.substring(0, 3) + "x" + oldLine.text.substring(4)
        val expected = LineDiff.expect(before).replace(index, newText).lines()
        LineDiff.assertLines(expected, applied.document, redact = true)

        LineDiff.assertInverseRestores(before, edit)
        assertEquals(before.lines.size, applied.document.lines.size)
        // Bytes outside the targeted line are untouched: only the length-preserving state char differs.
        assertEquals(before.bytes().size, applied.document.bytes().size)
    }
}
