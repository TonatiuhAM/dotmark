package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.edit.EditError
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

    // ---- Task 2: every heading fix case ---------------------------------------------------------------------

    @Test
    fun malformedHeadingsFixturePreviews() {
        val m = model("malformed-headings.md")
        val expected = mapOf(
            4 to "## 01.Dic.Mar",
            6 to "## 27.Nov.Vie",
            8 to "## 30.Nov.Lun",
            9 to "## 17.Sep.Jue",
            10 to "## 12.Oct.Lun",
            14 to "## 30.Nov.Lun", // trailing space dropped (plan 02-03 option A)
            15 to "## 03.Dic.Jue",
        )
        for ((index, preview) in expected) {
            val fixed = assertHeadingFix(m, index, preview)
            assertTrue("line $index is a valid heading after the fix", fixed.kindAt(index) is LineKind.DayHeading)
        }
    }

    @Test
    fun fixedHeadingDatesTheFollowingEntries() {
        val m = model("malformed-headings.md")
        // Before the fix the entry still belongs to the last valid heading above (2026-11-30).
        assertEquals(LocalDate.of(2026, 11, 30), m.dateOf(5))
        val fixed = assertHeadingFix(m, 4, "## 01.Dic.Mar")
        assertEquals(LocalDate.of(2026, 12, 1), fixed.dateOf(5))
    }

    @Test
    fun unreadableOrNonexistentDatesAreNotFixable() {
        val m = model("malformed-headings.md")
        for (index in listOf(7, 11, 12, 13)) {
            assertTrue("line $index stays malformed", m.kindAt(index) is LineKind.MalformedDayHeading)
            assertHeadingRejected(RejectReason.HEADING_NOT_FIXABLE, m, index)
        }
    }

    @Test
    fun nonMalformedTargetsAndBadIndicesAreRejected() {
        val m = model("malformed-headings.md")
        assertHeadingRejected(RejectReason.NOT_MALFORMED, m, 2) // valid DayHeading
        assertHeadingRejected(RejectReason.NOT_MALFORMED, m, 16) // opaque
        assertHeadingRejected(RejectReason.NOT_MALFORMED, m, 3) // task
        assertHeadingRejected(RejectReason.INDEX_OUT_OF_RANGE, m, -1)
        assertHeadingRejected(RejectReason.INDEX_OUT_OF_RANGE, m, m.size)
    }

    @Test
    fun unreadableWeekdayDoesNotBlockTheFix() {
        // FLAGGED ASSUMPTION: the weekday is recomputed (spec 03 section 3.9), so `Lum` is not an obstacle.
        val m = inline("# 2026\n## 12.Nov.Lum\n")
        assertHeadingFix(m, 1, "## 12.Nov.Jue")
    }

    @Test
    fun rewrittenHeadingKeepsCrlf() {
        val m = inline("# 2026\r\n## 1.Dic.Mar\r\n")
        val fix = ready(FixEdits.fixDayHeading(m, 1))
        assertEquals("## 01.Dic.Mar", fix.preview)
        val after = LineDiff.assertInverseRestores(m.document, fix.edit)
        assertEquals("\r\n", after.lines[1].eol)
        assertEquals("## 01.Dic.Mar", after.lines[1].text)
    }

    @Test
    fun fixAppliedAfterTheLineChangedIsRejectedAndLeavesTheDocument() {
        val m = model("malformed-headings.md")
        val fix = ready(FixEdits.fixDayHeading(m, 4))
        val changed = (EditApplier.apply(m.document, fix.edit) as ApplyResult.Applied).document
        // The same fix again, now that line 4 is already rewritten: expected content no longer matches.
        val result = EditApplier.apply(changed, fix.edit)
        assertTrue("expected Rejected but was $result", result is ApplyResult.Rejected)
        assertTrue((result as ApplyResult.Rejected).error is EditError.Mismatch)
        assertEquals("## 01.Dic.Mar", changed.lines[4].text)
    }
}
