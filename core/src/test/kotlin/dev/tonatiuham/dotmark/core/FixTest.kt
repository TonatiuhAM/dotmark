package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.edit.EditError
import dev.tonatiuham.dotmark.core.edit.EditOutcome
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

    // ---- MalformedEntry fixes (Task 3) ----

    private fun entryRejected(outcome: EditOutcome, reason: RejectReason) {
        assertEquals(EditOutcome.Rejected(reason), outcome)
    }

    /**
     * Applies an entry fix to line [index], requires only that line to change to [newText], the inverse to
     * restore the bytes and the result to re-parse as an entry of [level] with the same state and rawText,
     * and with [parent] as its parent (null when it has none, ADR-121).
     */
    private fun assertEntryFix(
        before: Document,
        index: Int,
        newText: String,
        level: Int,
        outcome: EditOutcome,
        parent: Int?,
    ) {
        assertTrue("expected Ready for line $index but was $outcome", outcome is EditOutcome.Ready)
        outcome as EditOutcome.Ready
        val applied = EditApplier.apply(before, outcome.edit) as ApplyResult.Applied
        LineDiff.assertLines(LineDiff.expect(before).replace(index, newText).lines(), applied.document, redact = false)
        LineDiff.assertInverseRestores(before, outcome.edit)

        val oldInner = (JournalParser.parse(before).kindAt(index) as LineKind.MalformedEntry).inner
        val newKind = JournalParser.parse(applied.document).kindAt(index)
        assertTrue("fixed line is not an entry: $newKind", newKind is LineKind.Entry)
        newKind as LineKind.Entry
        assertEquals(level, newKind.level)
        assertEquals(parent, JournalParser.parse(applied.document).parentOf(index))
        assertEquals(oldInner.rawText, newKind.rawText)
        assertEquals(oldInner::class, newKind::class)
        if (oldInner is LineKind.Task) assertEquals(oldInner.stateChar, (newKind as LineKind.Task).stateChar)
    }

    private fun hoist(d: Document, i: Int) = FixEdits.hoistMalformedEntry(JournalParser.parse(d), i)

    private fun child(d: Document, i: Int) = FixEdits.makeChildOfPrevious(JournalParser.parse(d), i)

    @Test
    fun indentInvalidWithNoValidIndentedEntryUsesTab() {
        val before = fixtureDoc("indent-invalid.md")
        assertEntryFix(before, 4, "- [ ] un espacio", 0, hoist(before, 4), parent = null)
        assertEntryFix(before, 4, "\t- [ ] un espacio", 1, child(before, 4), parent = 3)
        assertEntryFix(before, 5, "- nota dos espacios", 0, hoist(before, 5), parent = null)
        assertEntryFix(before, 9, "- [ ] espacios y tab", 0, hoist(before, 9), parent = null)
        // The MalformedEntry lines 4-8 above are skipped: the previous entry is the parent line 3 (ADR-112).
        assertEntryFix(before, 9, "\t- [ ] espacios y tab", 1, child(before, 9), parent = 3)
    }

    @Test
    fun childrenFixtureMakesTheLineAChildOfThePreviousEntryAtOneTab() {
        val before = fixtureDoc("children.md")
        // Line 9 is the previous entry, at one tab: the corrected line goes to two tabs and is its child (ADR-121).
        assertEntryFix(before, 10, "\t\t- [ ] mal indentada", 2, child(before, 10), parent = 9)
        assertEntryFix(before, 10, "- [ ] mal indentada", 0, hoist(before, 10), parent = null)

        val applied = EditApplier.apply(before, (child(before, 10) as EditOutcome.Ready).edit) as ApplyResult.Applied
        assertEquals(3, JournalParser.parse(applied.document).parentOf(11))
    }

    @Test
    fun dominantUnitIsFourSpacesWhenSpacesOutnumberTabs() {
        val before = doc("# 2026\n## 01.Dic.Mar\n- [ ] a\n    - [ ] b\n    - [ ] c\n\t- [ ] d\n - [ ] mal\n")
        // The previous entry (line 5) uses a tab at level 1; the dominant unit is 4 spaces, so level 2 is 8 spaces.
        assertEntryFix(before, 6, "        - [ ] mal", 2, child(before, 6), parent = 5)
    }

    @Test
    fun childNeedsAPreviousEntryInTheDay() {
        val first = doc("# 2026\n## 30.Nov.Lun\n - [ ] primera mal\n")
        entryRejected(child(first, 2), RejectReason.NO_PREVIOUS_ENTRY)
        assertEntryFix(first, 2, "- [ ] primera mal", 0, hoist(first, 2), parent = null)

        val afterValidHeading = doc("# 2026\n## 01.Dic.Mar\n- [ ] a\n## 30.Nov.Lun\n - [ ] mal\n")
        entryRejected(child(afterValidHeading, 4), RejectReason.NO_PREVIOUS_ENTRY)

        val afterYearHeading = doc("# 2026\n## 01.Dic.Mar\n- [ ] a\n# 2025\n - [ ] mal\n")
        entryRejected(child(afterYearHeading, 4), RejectReason.NO_PREVIOUS_ENTRY)
    }

    @Test
    fun malformedHeadingDoesNotEndTheScopeOfPreviousEntry() {
        val before = doc("# 2026\n## 01.Dic.Mar\n- [ ] a\n## 1.Dic.Mar\n - [ ] mal\n")
        assertEntryFix(before, 4, "\t- [ ] mal", 1, child(before, 4), parent = 2)
    }

    @Test
    fun entryFixesRejectNonMalformedTargets() {
        val before = fixtureDoc("spec-example.md")
        for (index in listOf(5, 10, 4, 16)) { // Task, Note, DayHeading, MalformedDayHeading
            entryRejected(hoist(before, index), RejectReason.NOT_MALFORMED)
            entryRejected(child(before, index), RejectReason.NOT_MALFORMED)
        }
        entryRejected(hoist(before, -1), RejectReason.INDEX_OUT_OF_RANGE)
        entryRejected(child(before, before.lines.size), RejectReason.INDEX_OUT_OF_RANGE)
    }

    @Test
    fun staleEntryFixIsRejectedWithMismatch() {
        val before = fixtureDoc("indent-invalid.md")
        val edit = (hoist(before, 4) as EditOutcome.Ready).edit
        val applied = EditApplier.apply(before, edit) as ApplyResult.Applied
        assertEquals(ApplyResult.Rejected(EditError.Mismatch(0, 4)), EditApplier.apply(applied.document, edit))
    }

    @Test
    fun crlfSeparatorIsKeptByEntryFixes() {
        val before = doc("# 2026\r\n## 01.Dic.Mar\r\n- [ ] a\r\n - [ ] mal\r\n")
        val applied = EditApplier.apply(before, (hoist(before, 3) as EditOutcome.Ready).edit) as ApplyResult.Applied
        assertEquals(RawLine("- [ ] mal", "\r\n"), applied.document.lines[3])
    }

    // ---- make-child pins the parent (ADR-121, G-02-1) ----

    @Test
    fun childGoesOneLevelBelowThePreviousEntryAtLevelZeroOneAndTwo() {
        val head = "# 2026\n## 30.Nov.Lun\n"
        val atZero = doc(head + "- [ ] A\n - [ ] M\n")
        assertEntryFix(atZero, 3, "\t- [ ] M", 1, child(atZero, 3), parent = 2)

        val atOne = doc(head + "- [ ] A\n\t- [ ] B\n - [ ] M\n")
        assertEntryFix(atOne, 4, "\t\t- [ ] M", 2, child(atOne, 4), parent = 3)

        val atTwo = doc(head + "- [ ] A\n\t- [ ] B\n\t\t- [ ] C\n - [ ] M\n")
        assertEntryFix(atTwo, 5, "\t\t\t- [ ] M", 3, child(atTwo, 5), parent = 4)
    }

    @Test
    fun childOfAnIndentedPreviousEntryThatHasNoParent() {
        // ADR-110: an indented entry first under the day heading has no parent, and it is still the previous entry.
        val before = doc("# 2026\n## 30.Nov.Lun\n\t- [ ] B\n - [ ] M\n")
        assertEquals(null, JournalParser.parse(before).parentOf(2))
        assertEntryFix(before, 3, "\t\t- [ ] M", 2, child(before, 3), parent = 2)
    }

    @Test
    fun childUsesTheDominantUnitForTheWholeIndentation() {
        // Dominant 4 spaces (two space lines, none with a tab): previous at level 0 gives 4 spaces.
        val spacesAtZero = doc("# 2026\n## 30.Nov.Lun\n- [ ] a\n    - [ ] b\n    - [ ] c\n## 01.Dic.Mar\n- [ ] x\n - [ ] M\n")
        assertEntryFix(spacesAtZero, 7, "    - [ ] M", 1, child(spacesAtZero, 7), parent = 6)

        // Dominant 4 spaces, previous at level 1 written with spaces: 8 spaces.
        val spacesAtOne = doc("# 2026\n## 01.Dic.Mar\n- [ ] a\n    - [ ] b\n    - [ ] c\n - [ ] M\n")
        assertEntryFix(spacesAtOne, 5, "        - [ ] M", 2, child(spacesAtOne, 5), parent = 4)

        // Dominant tab (two tab lines, one space line), previous entry at level 1 written as 4 spaces: two tabs.
        val tabOverSpacePrevious = doc("# 2026\n## 01.Dic.Mar\n- [ ] a\n\t- [ ] c\n\t- [ ] d\n    - [ ] b\n - [ ] M\n")
        assertEntryFix(tabOverSpacePrevious, 6, "\t\t- [ ] M", 2, child(tabOverSpacePrevious, 6), parent = 5)
    }

    @Test
    fun childDoesNotDependOnTheMalformedLinesOwnIndentation() {
        // 1, 2, 3 and 5 spaces, tab + spaces and spaces + tab are all malformed (03 3.5); 2 spaces is the UAT case.
        for (indent in listOf(" ", "  ", "   ", "     ", "\t    ", "    \t")) {
            val before = doc("# 2026\n## 01.Dic.Mar\n- [ ] a\n\t- [ ] b\n$indent- [ ] M\n")
            assertEntryFix(before, 4, "\t\t- [ ] M", 2, child(before, 4), parent = 3)
        }
    }

    @Test
    fun childSkipsOpaqueLinesBetween() {
        val before = doc("# 2026\n## 01.Dic.Mar\n- [ ] a\n\n==SECCION==\n - [ ] M\n")
        assertEntryFix(before, 5, "\t- [ ] M", 1, child(before, 5), parent = 2)
    }

    @Test
    fun childSkipsAMalformedDayHeadingBetween() {
        val before = doc("# 2026\n## 01.Dic.Mar\n- [ ] a\n\t- [ ] b\n## 1.Dic.Mar\n - [ ] M\n")
        assertEntryFix(before, 5, "\t\t- [ ] M", 2, child(before, 5), parent = 3)
    }

    @Test
    fun childSkipsOtherMalformedEntriesAndEachIsFixableAsChildOfTheSamePrevious() {
        val before = doc("# 2026\n## 01.Dic.Mar\n- [ ] a\n\t- [ ] b\n - [ ] X\n  - [ ] M\n")
        assertEntryFix(before, 4, "\t\t- [ ] X", 2, child(before, 4), parent = 3)
        assertEntryFix(before, 5, "\t\t- [ ] M", 2, child(before, 5), parent = 3)
    }

    @Test
    fun childOfANoteAndAMalformedNoteBecomeChildren() {
        val underNote = doc("# 2026\n## 01.Dic.Mar\n- nota\n - [ ] M\n")
        assertEntryFix(underNote, 3, "\t- [ ] M", 1, child(underNote, 3), parent = 2)

        val malformedNote = doc("# 2026\n## 01.Dic.Mar\n- [ ] A\n\t- [ ] B\n  - nota mal\n")
        assertEntryFix(malformedNote, 4, "\t\t- nota mal", 2, child(malformedNote, 4), parent = 3)
    }

    @Test
    fun specExampleBadlyIndentedLineBecomesAChildOfTheNoteAbove() {
        // 03 3.12.1: line 12 is the note `- $NAVIDAD: ...` at level 0 and line 13 is ` - [ ] Mal indentada`.
        val before = fixtureDoc("spec-example.md")
        assertEntryFix(before, 13, "\t- [ ] Mal indentada", 1, child(before, 13), parent = 12)
    }

    @Test
    fun childIsNotOfferedAfterAValidDayHeadingEvenWhenThePreviousDayHasIndentedEntries() {
        val before = doc("# 2026\n## 30.Nov.Lun\n- [ ] a\n\t- [ ] b\n## 01.Dic.Mar\n - [ ] M\n")
        entryRejected(child(before, 5), RejectReason.NO_PREVIOUS_ENTRY)
    }

    @Test
    fun childIsNotOfferedWhenOnlyMalformedEntriesAreAbove() {
        val before = doc("# 2026\n## 01.Dic.Mar\n - [ ] X\n  - [ ] M\n")
        entryRejected(child(before, 2), RejectReason.NO_PREVIOUS_ENTRY)
        entryRejected(child(before, 3), RejectReason.NO_PREVIOUS_ENTRY)
    }

    @Test
    fun crlfSeparatorIsKeptWhenMakingAChildOfAnIndentedPrevious() {
        val before = doc("# 2026\r\n## 01.Dic.Mar\r\n- [ ] a\r\n\t- [ ] b\r\n - [ ] mal\r\n")
        val applied = EditApplier.apply(before, (child(before, 4) as EditOutcome.Ready).edit) as ApplyResult.Applied
        assertEquals(RawLine("\t\t- [ ] mal", "\r\n"), applied.document.lines[4])
        assertEntryFix(before, 4, "\t\t- [ ] mal", 2, child(before, 4), parent = 3)
    }

    @Test
    fun makeChildEditAppliedTwiceIsRejectedWithMismatch() {
        val before = doc("# 2026\n## 01.Dic.Mar\n- [ ] a\n\t- [ ] b\n - [ ] M\n")
        val edit = (child(before, 4) as EditOutcome.Ready).edit
        val applied = EditApplier.apply(before, edit) as ApplyResult.Applied
        assertEquals(ApplyResult.Rejected(EditError.Mismatch(0, 4)), EditApplier.apply(applied.document, edit))
    }
}
