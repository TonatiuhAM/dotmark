package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.testsupport.LineDiff
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import dev.tonatiuham.dotmark.core.writer.FixEdits
import dev.tonatiuham.dotmark.core.writer.HeadingFixOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FixTest {

    @Test
    fun specExampleWrongWeekday() {
        val before = fixtureDoc("spec-example.md")
        val model = JournalParser.parse(before)
        assertTrue(model.kindAt(16) is LineKind.MalformedDayHeading)
        assertEquals(LocalDate.of(2026, 11, 30), model.dateOf(17))

        val outcome = FixEdits.fixDayHeading(model, 16)
        assertTrue("expected Ready but was $outcome", outcome is HeadingFixOutcome.Ready)
        outcome as HeadingFixOutcome.Ready
        assertEquals("## 27.Nov.Vie", outcome.preview)

        val applied = EditApplier.apply(before, outcome.edit) as ApplyResult.Applied
        LineDiff.assertLines(LineDiff.expect(before).replace(16, "## 27.Nov.Vie").lines(), applied.document, redact = false)

        val after = JournalParser.parse(applied.document)
        assertEquals(LineKind.DayHeading(LocalDate.of(2026, 11, 27)), after.kindAt(16))
        assertEquals(LocalDate.of(2026, 11, 27), after.dateOf(17))
        LineDiff.assertInverseRestores(before, outcome.edit)
    }
}
