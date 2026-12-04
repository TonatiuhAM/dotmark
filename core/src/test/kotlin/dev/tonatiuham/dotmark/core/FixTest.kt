package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.edit.EditError
import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.RawLine
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.testsupport.LineDiff
import dev.tonatiuham.dotmark.core.testsupport.bytes
import dev.tonatiuham.dotmark.core.testsupport.doc
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import dev.tonatiuham.dotmark.core.writer.FixEdits
import dev.tonatiuham.dotmark.core.writer.HeadingFixOutcome
import org.junit.Assert.assertArrayEquals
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

    private fun headingFix(document: Document, index: Int): HeadingFixOutcome =
        FixEdits.fixDayHeading(JournalParser.parse(document), index)

    private fun notFixable(document: Document, index: Int, reason: RejectReason) {
        assertEquals(HeadingFixOutcome.Rejected(reason), headingFix(document, index))
    }

    /** Fixes heading [index] of [before], requires [preview], and that only that line changed and the inverse restores. */
    private fun assertHeadingBecomes(before: Document, index: Int, preview: String) {
        val outcome = headingFix(before, index)
        assertTrue("expected Ready for line $index but was $outcome", outcome is HeadingFixOutcome.Ready)
        outcome as HeadingFixOutcome.Ready
        assertEquals(preview, outcome.preview)
        val applied = EditApplier.apply(before, outcome.edit) as ApplyResult.Applied
        LineDiff.assertLines(LineDiff.expect(before).replace(index, preview).lines(), applied.document, redact = false)
        LineDiff.assertInverseRestores(before, outcome.edit)
    }

    @Test
    fun malformedHeadingsFixturePreviews() {
        val before = fixtureDoc("malformed-headings.md")
        assertHeadingBecomes(before, 4, "## 01.Dic.Mar")
        assertHeadingBecomes(before, 6, "## 27.Nov.Vie")
        assertHeadingBecomes(before, 8, "## 30.Nov.Lun")
        assertHeadingBecomes(before, 9, "## 17.Sep.Jue")
        assertHeadingBecomes(before, 10, "## 12.Oct.Lun")
        assertHeadingBecomes(before, 15, "## 03.Dic.Jue")
    }

    @Test
    fun trailingWhitespaceHeadingFollowsOptionA() {
        // Plan 02-03 Task 2 decision: option A, the trailing whitespace is dropped by the fix.
        val before = fixtureDoc("malformed-headings.md")
        assertTrue(before.lines[14].text.endsWith(" "))
        assertHeadingBecomes(before, 14, "## 30.Nov.Lun")
    }

    @Test
    fun unreadableMonthOrNonexistentDateIsNotFixable() {
        val before = fixtureDoc("malformed-headings.md")
        for (index in listOf(7, 11, 12, 13)) {
            assertTrue(JournalParser.parse(before).kindAt(index) is LineKind.MalformedDayHeading)
            notFixable(before, index, RejectReason.HEADING_NOT_FIXABLE)
        }
    }

    @Test
    fun nonMalformedTargetsAndBadIndex() {
        val before = fixtureDoc("malformed-headings.md")
        notFixable(before, 2, RejectReason.NOT_MALFORMED) // valid DayHeading
        notFixable(before, 3, RejectReason.NOT_MALFORMED) // Task
        notFixable(before, 16, RejectReason.NOT_MALFORMED) // opaque free-text heading
        notFixable(before, -1, RejectReason.INDEX_OUT_OF_RANGE)
        notFixable(before, before.lines.size, RejectReason.INDEX_OUT_OF_RANGE)
    }

    @Test
    fun unreadableWeekdayDoesNotBlockTheFix() {
        // Flagged assumption: the weekday is recomputed, so a bad weekday token is fixed (03 3.9).
        assertHeadingBecomes(doc("# 2026\n## 12.Nov.Lum\n"), 1, "## 12.Nov.Jue")
    }

    @Test
    fun headingBeforeAnyYearIsOpaqueSoNotMalformed() {
        // Everything before the first year heading is opaque (03 3.2), so there is nothing to fix.
        notFixable(doc("## 1.Dic.Mar\n"), 0, RejectReason.NOT_MALFORMED)
    }

    @Test
    fun crlfSeparatorIsKept() {
        val before = doc("# 2026\r\n## 1.Dic.Mar\r\n")
        assertHeadingBecomes(before, 1, "## 01.Dic.Mar")
        val outcome = headingFix(before, 1) as HeadingFixOutcome.Ready
        val applied = EditApplier.apply(before, outcome.edit) as ApplyResult.Applied
        assertEquals(RawLine("## 01.Dic.Mar", "\r\n"), applied.document.lines[1])
    }

    @Test
    fun staleFixIsRejectedWithMismatchAndDocumentUntouched() {
        val before = fixtureDoc("malformed-headings.md")
        val outcome = headingFix(before, 9) as HeadingFixOutcome.Ready
        val changed = EditApplier.apply(before, outcome.edit) as ApplyResult.Applied
        val snapshot = changed.document.bytes()
        // The same fix applied again: the line is no longer the one the fix expected.
        val second = EditApplier.apply(changed.document, outcome.edit)
        assertEquals(ApplyResult.Rejected(EditError.Mismatch(0, 9)), second)
        assertArrayEquals(snapshot, changed.document.bytes())
    }
}
