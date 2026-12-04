package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.edit.EditError
import dev.tonatiuham.dotmark.core.edit.EditOutcome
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

    // ---- Task 3: MalformedEntry fixes -----------------------------------------------------------------------

    private enum class EntryFix { HOIST, CHILD }

    private fun fixEntry(fix: EntryFix, m: JournalModel, index: Int): EditOutcome = when (fix) {
        EntryFix.HOIST -> FixEdits.hoistMalformedEntry(m, index)
        EntryFix.CHILD -> FixEdits.makeChildOfPrevious(m, index)
    }

    /**
     * Applies the fix on [index], checks only that line changed to [text], that the inverse restores and that the
     * result re-parses as an entry at [level] with the same class, state and rawText as the malformed one's inner.
     */
    private fun assertEntryFix(fix: EntryFix, m: JournalModel, index: Int, text: String, level: Int) {
        val outcome = fixEntry(fix, m, index)
        assertTrue("expected Ready but was $outcome", outcome is EditOutcome.Ready)
        val edit = (outcome as EditOutcome.Ready).edit
        assertEquals(1, edit.ops.size)
        val after = LineDiff.assertInverseRestores(m.document, edit)
        LineDiff.assertLines(LineDiff.expect(m.document).replace(index, text).lines(), after, redact = false)

        val inner = (m.kindAt(index) as LineKind.MalformedEntry).inner
        val result = JournalParser.parse(after).kindAt(index)
        assertTrue("fixed line must be an entry", result is LineKind.Entry)
        result as LineKind.Entry
        assertEquals(level, result.level)
        assertEquals(inner.rawText, result.rawText)
        assertEquals(inner::class, result::class)
        if (inner is LineKind.Task) assertEquals(inner.stateChar, (result as LineKind.Task).stateChar)
    }

    private fun assertEntryRejected(fix: EntryFix, reason: RejectReason, m: JournalModel, index: Int) {
        assertEquals(EditOutcome.Rejected(reason), fixEntry(fix, m, index))
    }

    @Test
    fun hoistRemovesTheWholeIndentation() {
        val m = model("indent-invalid.md")
        assertEntryFix(EntryFix.HOIST, m, 4, "- [ ] un espacio", 0)
        assertEntryFix(EntryFix.HOIST, m, 5, "- nota dos espacios", 0) // Note kept
        assertEntryFix(EntryFix.HOIST, m, 9, "- [ ] espacios y tab", 0)
    }

    @Test
    fun makeChildUsesTabWhenNoValidIndentedEntryExists() {
        val m = model("indent-invalid.md")
        assertEntryFix(EntryFix.CHILD, m, 4, "\t- [ ] un espacio", 1)
    }

    @Test
    fun makeChildInTabFileKeepsTheFollowingSiblingUntouched() {
        val m = model("children.md")
        assertEntryFix(EntryFix.CHILD, m, 10, "\t- [ ] mal indentada", 1)
    }

    @Test
    fun makeChildUsesFourSpacesWhenSpacesDominate() {
        val m = inline("# 2026\n## 30.Nov.Lun\n- [ ] a\n    - [ ] b\n    - [ ] c\n\t- [ ] d\n - [ ] mal\n")
        assertEntryFix(EntryFix.CHILD, m, 6, "    - [ ] mal", 1)
    }

    @Test
    fun makeChildNeedsAPreviousEntryInTheDay() {
        val first = inline("# 2026\n## 30.Nov.Lun\n - [ ] primera mal\n")
        assertEntryFix(EntryFix.HOIST, first, 2, "- [ ] primera mal", 0)
        assertEntryRejected(EntryFix.CHILD, RejectReason.NO_PREVIOUS_ENTRY, first, 2)

        val afterValidHeading = inline("# 2026\n## 01.Dic.Mar\n- [ ] a\n## 30.Nov.Lun\n - [ ] mal\n")
        assertEntryRejected(EntryFix.CHILD, RejectReason.NO_PREVIOUS_ENTRY, afterValidHeading, 4)

        // A malformed entry is not a previous entry (D-10).
        val afterMalformedEntry = inline("# 2026\n## 30.Nov.Lun\n - [ ] uno mal\n  - [ ] dos mal\n")
        assertEntryRejected(EntryFix.CHILD, RejectReason.NO_PREVIOUS_ENTRY, afterMalformedEntry, 3)
    }

    @Test
    fun malformedHeadingDoesNotEndTheScopeOfThePreviousEntry() {
        val m = inline("# 2026\n## 01.Dic.Mar\n- [ ] a\n## 1.Dic.Mar\n - [ ] mal\n")
        assertEntryFix(EntryFix.CHILD, m, 4, "\t- [ ] mal", 1)
    }

    @Test
    fun entryFixesRejectNonMalformedTargets() {
        val m = model("children.md")
        for (fix in EntryFix.values()) {
            assertEntryRejected(fix, RejectReason.NOT_MALFORMED, m, 3) // Task
            assertEntryRejected(fix, RejectReason.NOT_MALFORMED, m, 7) // Note
            assertEntryRejected(fix, RejectReason.NOT_MALFORMED, m, 2) // heading
            assertEntryRejected(fix, RejectReason.INDEX_OUT_OF_RANGE, m, -1)
            assertEntryRejected(fix, RejectReason.INDEX_OUT_OF_RANGE, m, m.size)
        }
    }

    @Test
    fun entryFixKeepsCrlfAndRejectsStaleApply() {
        val m = inline("# 2026\r\n## 30.Nov.Lun\r\n- [ ] a\r\n - [ ] mal\r\n")
        val edit = (FixEdits.hoistMalformedEntry(m, 3) as EditOutcome.Ready).edit
        val after = LineDiff.assertInverseRestores(m.document, edit)
        assertEquals("\r\n", after.lines[3].eol)
        val applied = (EditApplier.apply(m.document, edit) as ApplyResult.Applied).document
        val again = EditApplier.apply(applied, edit)
        assertTrue((again as ApplyResult.Rejected).error is EditError.Mismatch)
    }
}
