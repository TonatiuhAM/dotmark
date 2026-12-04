package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.LineOp
import dev.tonatiuham.dotmark.core.model.ParseResult
import dev.tonatiuham.dotmark.core.model.RawLine
import dev.tonatiuham.dotmark.core.parse.LosslessCodec
import dev.tonatiuham.dotmark.core.testsupport.Fixtures
import dev.tonatiuham.dotmark.core.testsupport.LineDiff
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import org.junit.Assert.assertEquals
import org.junit.Assume
import org.junit.Test

class EditInverseTest {
    @Test
    fun specExampleToggleTask1() {
        val before = fixtureDoc("spec-example.md")
        val line5 = before.lines[5]
        val edit = Edit(listOf(LineOp.ReplaceStateChar(5, line5, offset = 3, from = " ", to = "x")))

        val after = LineDiff.assertInverseRestores(before, edit)

        // 03 section 3.12.2: only line 5 changes, and it keeps its LF.
        val expected = LineDiff.expect(before).replace(5, "- [x] \$PSICO: Tarea 1 de psico").lines()
        LineDiff.assertLines(expected, after, redact = false)
        assertEquals(RawLine("- [x] \$PSICO: Tarea 1 de psico", "\n"), after.lines[5])
    }

    @Test
    fun realFixtureFirstPendingTaskToggle() {
        val bytes = Fixtures.private("bullet-journal.md")
        Assume.assumeTrue("real fixture absent", bytes != null)
        val before = (LosslessCodec.read(bytes!!) as ParseResult.Ok).document
        val index = before.lines.indexOfFirst { it.text.startsWith("- [ ] ") }
        Assume.assumeTrue("real fixture has no pending task", index >= 0)
        val line = before.lines[index]

        val edit = Edit(listOf(LineOp.ReplaceStateChar(index, line, offset = 3, from = " ", to = "x")))
        val after = LineDiff.assertInverseRestores(before, edit)

        val expected = LineDiff.expect(before).replace(index, "- [x] " + line.text.substring(6)).lines()
        LineDiff.assertLines(expected, after, redact = true)
    }
}
