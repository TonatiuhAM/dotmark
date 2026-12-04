package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.testsupport.LineDiff
import dev.tonatiuham.dotmark.core.testsupport.doc
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import dev.tonatiuham.dotmark.core.writer.FixEdits
import dev.tonatiuham.dotmark.core.writer.HeadingFixOutcome
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Format corrections of spec 03 section 3.9 (EDIT-04, D-14, D-15, D-18). */
class FixTest {

    private fun model(name: String): JournalModel = JournalParser.parse(fixtureDoc(name))

    private fun inline(text: String): JournalModel = JournalParser.parse(doc(text))

    private fun ready(outcome: HeadingFixOutcome): HeadingFixOutcome.Ready {
        assertTrue("expected Ready but was $outcome", outcome is HeadingFixOutcome.Ready)
        return outcome as HeadingFixOutcome.Ready
    }

    /** Fixes heading [index], checks the preview, that only that line changes and that the inverse restores. */
    private fun assertHeadingFix(m: JournalModel, index: Int, preview: String): JournalModel {
        val fix = ready(FixEdits.fixDayHeading(m, index))
        assertEquals(preview, fix.preview)
        assertEquals(1, fix.edit.ops.size)
        val after = LineDiff.assertInverseRestores(m.document, fix.edit)
        LineDiff.assertLines(LineDiff.expect(m.document).replace(index, preview).lines(), after, redact = false)
        return JournalParser.parse(after)
    }

    private fun assertHeadingRejected(reason: RejectReason, m: JournalModel, index: Int) {
        assertEquals(HeadingFixOutcome.Rejected(reason), FixEdits.fixDayHeading(m, index))
    }

    // ---- Task 1 (tracer) ------------------------------------------------------------------------------------

    @Test
    fun specExampleWrongWeekday() {
        val m = model("spec-example.md")
        assertEquals(LocalDate.of(2026, 11, 30), m.dateOf(17))
        val fixed = assertHeadingFix(m, 16, "## 27.Nov.Vie")
        assertEquals(LineKind.DayHeading(LocalDate.of(2026, 11, 27)), fixed.kindAt(16))
        assertEquals(LocalDate.of(2026, 11, 27), fixed.dateOf(17))
    }
}
