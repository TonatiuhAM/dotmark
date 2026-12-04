package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.edit.LineOp
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.testsupport.LineDiff
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import dev.tonatiuham.dotmark.core.writer.StateEdits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StateEditTest {

    private fun ready(outcome: EditOutcome): EditOutcome.Ready {
        assertTrue("expected Ready but was $outcome", outcome is EditOutcome.Ready)
        return outcome as EditOutcome.Ready
    }

    @Test
    fun specExampleTapCircleTask1() {
        val before = fixtureDoc("spec-example.md")
        val model = JournalParser.parse(before)

        val edit = ready(StateEdits.tapCircle(model, 5)).edit
        assertEquals(2, edit.ops.size)

        val applied = EditApplier.apply(before, edit) as ApplyResult.Applied
        val expected = LineDiff.expect(before)
            .replace(5, "- [x] \$PSICO: Tarea 1 de psico")
            .replace(6, "\t- [x] Subtarea de psico")
            .lines()
        LineDiff.assertLines(expected, applied.document, redact = false)
        // line 7 was already [x] and stays untouched
        assertEquals(before.lines[7], applied.document.lines[7])

        LineDiff.assertInverseRestores(before, edit)
    }
}
