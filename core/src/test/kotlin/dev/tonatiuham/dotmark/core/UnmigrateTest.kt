package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.LineOp
import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.migrate.MigrationEdits
import dev.tonatiuham.dotmark.core.migrate.MigrationOutcome
import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.findMigrationCopy
import dev.tonatiuham.dotmark.core.parse.LosslessCodec
import dev.tonatiuham.dotmark.core.testsupport.LineDiff
import dev.tonatiuham.dotmark.core.testsupport.heading
import dev.tonatiuham.dotmark.core.testsupport.lf
import dev.tonatiuham.dotmark.core.testsupport.modelOf
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Un-migrate as one compound edit (spec 06 section 3.2, spec 03 section 3.9.1, INS-05, D-03, ADR-087, SC-02). */
class UnmigrateTest {
    private val tomorrow = LocalDate.of(2026, 12, 2)

    private fun text(document: Document): String = String(LosslessCodec.write(document), Charsets.UTF_8)

    private val d0 = heading(2026, 11, 30)
    private val d1 = heading(2026, 12, 1)
    private val d2 = heading(2026, 12, 2)
    private val d3 = heading(2026, 12, 3)
    private val d5 = heading(2026, 12, 5)

    private class Done(val outcome: MigrationOutcome.Ready, val before: JournalModel, val after: Document) {
        val lines: List<String> get() = after.lines.map { it.text }
    }

    /** Un-migrates line [index] of [lines] (LF document), requires Ready and the inverse to restore the bytes. */
    private fun run(lines: List<String>, index: Int): Done {
        val m = modelOf(lf(*lines.toTypedArray()))
        val outcome = MigrationEdits.unmigrate(m, index)
        assertTrue("expected Ready but was $outcome", outcome is MigrationOutcome.Ready)
        outcome as MigrationOutcome.Ready
        return Done(outcome, m, LineDiff.assertInverseRestores(m.document, outcome.edit))
    }

    private fun rejected(lines: List<String>, index: Int): RejectReason {
        val outcome = MigrationEdits.unmigrate(modelOf(lf(*lines.toTypedArray())), index)
        assertTrue("expected Rejected but was $outcome", outcome is MigrationOutcome.Rejected)
        return (outcome as MigrationOutcome.Rejected).reason
    }

    private fun linesOf(document: Document): List<String> = document.lines.map { it.text }

    /** [lines] with the entries at [replaced] (index -> new text) changed. */
    private fun List<String>.with(vararg replaced: Pair<Int, String>): List<String> =
        toMutableList().also { for ((i, t) in replaced) it[i] = t }

    // ---- Task 1 (tracer): 03 section 3.12.5 reversed ----------------------------------------------------------

    @Test
    fun specExampleReversed() {
        val before = lf(
            "TAGS: #bujo",
            "",
            "# 2026",
            "",
            heading(2026, 12, 1),
            "- [ ] Pagar luz",
            "",
            heading(2026, 11, 30),
            "- [ ] \$PSICO: Tarea 1 de psico",
            "\t- [ ] Subtarea de psico",
            "\t- [x] Subtarea hecha",
            "- [x] Comprar pan",
        )
        val original = modelOf(before)
        val migrated = MigrationEdits.migrate(original, 8, tomorrow)
        assertTrue("expected Ready but was $migrated", migrated is MigrationOutcome.Ready)
        val afterMigrate = LineDiff.assertInverseRestores(original.document, (migrated as MigrationOutcome.Ready).edit)
        val m = modelOf(text(afterMigrate))
        // The original now sits below the created heading, copy and blank (4 lines inserted at index 4).
        assertEquals("- [>] \$PSICO: Tarea 1 de psico", m.document.lines[12].text)

        val outcome = MigrationEdits.unmigrate(m, 12)
        assertTrue("expected Ready but was $outcome", outcome is MigrationOutcome.Ready)
        outcome as MigrationOutcome.Ready
        assertEquals(false, outcome.copyKept)
        val after = LineDiff.assertInverseRestores(m.document, outcome.edit)

        // Only the copy lines are deleted: the heading migrate created and its trailing blank stay (03 section 3.1).
        val expected = lf(
            "TAGS: #bujo",
            "",
            "# 2026",
            "",
            heading(2026, 12, 2),
            "",
            heading(2026, 12, 1),
            "- [ ] Pagar luz",
            "",
            heading(2026, 11, 30),
            "- [ ] \$PSICO: Tarea 1 de psico",
            "\t- [ ] Subtarea de psico",
            "\t- [x] Subtarea hecha",
            "- [x] Comprar pan",
        )
        assertEquals(expected, text(after))
    }

    // ---- Task 2: D-03 identity --------------------------------------------------------------------------------

    private val block = listOf("# 2026", d2, "- [ ] a", "\t- [ ] b", d0, "- [>] a", "\t- [>] b")

    @Test
    fun modifiedCopyTextKept() {
        val lines = block.with(3 to "\t- [ ] b editado")
        val done = run(lines, 5)
        assertEquals(true, done.outcome.copyKept)
        // Copy untouched, original side reverted.
        assertEquals(lines.with(5 to "- [ ] a", 6 to "\t- [ ] b"), done.lines)
    }

    @Test
    fun copyMarkedDoneKept() {
        val lines = block.with(2 to "- [x] a")
        val done = run(lines, 5)
        assertEquals(true, done.outcome.copyKept)
        assertEquals(lines.with(5 to "- [ ] a", 6 to "\t- [ ] b"), done.lines)
    }

    @Test
    fun copyChildAddedKept() {
        val lines = block.toMutableList().also { it.add(4, "\t- [ ] agregado") }
        val done = run(lines, 6)
        assertEquals(true, done.outcome.copyKept)
        assertEquals(lines.with(6 to "- [ ] a", 7 to "\t- [ ] b"), done.lines)
    }

    @Test
    fun copyChildRemovedKept() {
        val lines = block.toMutableList().also { it.removeAt(3) }
        val done = run(lines, 4)
        assertEquals(true, done.outcome.copyKept)
        assertEquals(lines.with(4 to "- [ ] a", 5 to "\t- [ ] b"), done.lines)
    }

    @Test
    fun copyNoteChangedKept() {
        val lines = listOf("# 2026", d2, "- [ ] a", "\t- nota otra", d0, "- [>] a", "\t- nota")
        val done = run(lines, 5)
        assertEquals(true, done.outcome.copyKept)
        assertEquals(lines.with(5 to "- [ ] a"), done.lines)
    }

    @Test
    fun copyWithUnchangedNoteDeleted() {
        val lines = listOf("# 2026", d2, "- [ ] a", "\t- nota", d0, "- [>] a", "\t- nota")
        val done = run(lines, 5)
        assertEquals(false, done.outcome.copyKept)
        assertEquals(listOf("# 2026", d2, d0, "- [ ] a", "\t- nota"), done.lines)
    }

    @Test
    fun noCopyFound() {
        val lines = listOf("# 2026", d0, "- [>] a", "\t- [>] b")
        val done = run(lines, 2)
        assertEquals(false, done.outcome.copyKept)
        assertEquals(listOf("# 2026", d0, "- [ ] a", "\t- [ ] b"), done.lines)
        assertTrue(done.outcome.edit.ops.none { it is LineOp.DeleteLines })
    }

    @Test
    fun copyOnLaterDayNotTomorrow() {
        val lines = listOf("# 2026", d3, "- [ ] a", "\t- [ ] b", d0, "- [>] a", "\t- [>] b")
        val done = run(lines, 5)
        assertEquals(false, done.outcome.copyKept)
        assertEquals(listOf("# 2026", d3, d0, "- [ ] a", "\t- [ ] b"), done.lines)
    }

    @Test
    fun nonContiguousCopyBlockKeepsOpaque() {
        val lines = listOf(
            "# 2026", d2, "- [ ] a", "\t- [ ] b", "==X==", "\t- [ ] c",
            d0, "- [>] a", "\t- [>] b", "\t- [>] c",
        )
        val done = run(lines, 7)
        assertEquals(false, done.outcome.copyKept)
        assertEquals(listOf("# 2026", d2, "==X==", d0, "- [ ] a", "\t- [ ] b", "\t- [ ] c"), done.lines)
        // The runs are deleted in descending order (each index stays valid).
        val starts = done.outcome.edit.ops.filterIsInstance<LineOp.DeleteLines>().map { it.index }
        assertEquals(listOf(5, 2), starts)
    }

    @Test
    fun grandchildUnderDoneReverted() {
        // D-01 symmetric: the migrated grandchild under a done child is reverted, the done child stays done.
        val lines = listOf(
            "# 2026", d2, "- [ ] a", "\t- [ ] c",
            d0, "- [>] a", "\t- [x] b", "\t\t- [>] c",
        )
        val done = run(lines, 5)
        assertEquals(false, done.outcome.copyKept)
        assertEquals(listOf("# 2026", d2, d0, "- [ ] a", "\t- [x] b", "\t\t- [ ] c"), done.lines)
    }

    @Test
    fun indentDriftStillIdentical() {
        // The copy was inserted with the original's tab; the file's dominant unit is now four spaces (A11): the
        // expected block depends on the original block only, so the copy is still identical and deleted.
        val lines = listOf(
            "# 2026", d2, "- [ ] a", "\t- [ ] b",
            d1, "- [ ] p", "    - [ ] q", "    - [ ] r", "    - [ ] s",
            d0, "- [>] a", "\t- [>] b",
        )
        val done = run(lines, 10)
        assertEquals(false, done.outcome.copyKept)
        assertEquals(
            listOf("# 2026", d2, d1, "- [ ] p", "    - [ ] q", "    - [ ] r", "    - [ ] s", d0, "- [ ] a", "\t- [ ] b"),
            done.lines,
        )
    }

    // ---- Task 2: OQ1 and flagged assumptions ------------------------------------------------------------------

    @Test
    fun sameDayCopyDeleted() {
        // OQ1: a task migrated to its own day leaves its copy right after it; un-migrate deletes that same-day copy.
        val lines = listOf("# 2026", d2, "- [ ] a")
        val m = modelOf(lf(*lines.toTypedArray()))
        val migrated = MigrationEdits.migrate(m, 2, tomorrow) as MigrationOutcome.Ready
        val afterMigrate = LineDiff.assertInverseRestores(m.document, migrated.edit)
        assertEquals(listOf("# 2026", d2, "- [>] a", "- [ ] a"), linesOf(afterMigrate))

        val done = run(linesOf(afterMigrate), 2)
        assertEquals(false, done.outcome.copyKept)
        assertEquals(lines, done.lines)
    }

    @Test
    fun revertsSeparatelyMigratedDescendant() {
        // [FLAGGED ASSUMPTION] RESEARCH A12, open question OQ6: un-migrating the parent reverts EVERY `[>]`
        // descendant, also the one the user migrated on its own earlier (whose own copy stays on its day).
        val lines = listOf("# 2026", d2, "- [ ] a", "\t- [ ] b", d1, "- [ ] b", d0, "- [>] a", "\t- [>] b")
        val done = run(lines, 7)
        assertEquals(false, done.outcome.copyKept)
        assertEquals(listOf("# 2026", d2, d1, "- [ ] b", d0, "- [ ] a", "\t- [ ] b"), done.lines)
    }

    @Test
    fun afterTomorrowTaskCopyNotFound() {
        // [FLAGGED ASSUMPTION] 03 section 3.8.1 point 4: a task dated after tomorrow is copied under tomorrow, which
        // is EARLIER than the original, so findMigrationCopy does not find it (OQ1 wording "(or later)" to confirm
        // at the 03-10 review): only the original side is reverted and the copy stays.
        val m = modelOf(lf("# 2026", d5, "- [ ] a", d1, "- [ ] z"))
        val migrated = MigrationEdits.migrate(m, 2, tomorrow) as MigrationOutcome.Ready
        val afterMigrate = LineDiff.assertInverseRestores(m.document, migrated.edit)
        val lines = linesOf(afterMigrate)
        assertEquals("- [>] a", lines[2])
        assertNull(modelOf(lf(*lines.toTypedArray())).findMigrationCopy(2))

        val done = run(lines, 2)
        assertEquals(false, done.outcome.copyKept)
        assertEquals(lines.with(2 to "- [ ] a"), done.lines)
    }

    @Test
    fun sameDayDuplicateTakenAsCopy() {
        // [FLAGGED ASSUMPTION] consequence of OQ1: an identical first-level line the user wrote right after the
        // original on the same day is taken as the copy before the real copy on a later day; if it equals the
        // expected block it is deleted and the real copy stays. Raised for the 03-10 review.
        val lines = listOf("# 2026", d2, "- [ ] a", d0, "- [>] a", "- [ ] a")
        val done = run(lines, 4)
        assertEquals(false, done.outcome.copyKept)
        assertEquals(listOf("# 2026", d2, "- [ ] a", d0, "- [ ] a"), done.lines)
    }

    @Test
    fun identicalLineAlreadyOnTarget() {
        // [FLAGGED ASSUMPTION][edge INS-05/adjacency] migrate inserts a second identical line on a day that already
        // has one (no merge); un-migrate then finds the EARLIEST match (date, then index), the pre-existing line,
        // and deletes it. The bytes end up equal to the file before migrating (deferred idea "tomorrow already has
        // an identical copy"; open question for the 03-10 review).
        val original = listOf("# 2026", d2, "- [ ] a", d0, "- [ ] a")
        val m = modelOf(lf(*original.toTypedArray()))
        val migrated = MigrationEdits.migrate(m, 4, tomorrow) as MigrationOutcome.Ready
        val afterMigrate = LineDiff.assertInverseRestores(m.document, migrated.edit)
        val lines = linesOf(afterMigrate)
        assertEquals(listOf("# 2026", d2, "- [ ] a", "- [ ] a", d0, "- [>] a"), lines)

        val done = run(lines, 5)
        assertEquals(false, done.outcome.copyKept)
        val deleted = done.outcome.edit.ops.filterIsInstance<LineOp.DeleteLines>().single()
        assertEquals(2, deleted.index) // the pre-existing line, not the one migrate inserted
        assertEquals(listOf("# 2026", d2, "- [ ] a", d0, "- [ ] a"), done.lines)
    }

    @Test
    fun migrateCreatedHeadingStays() {
        // Only the copy lines are the action's lines (03 section 3.1): the year and day headings migrate created stay.
        val m = modelOf(lf("# 2026", d0, "- [ ] a"))
        val target = LocalDate.of(2027, 1, 1)
        val migrated = MigrationEdits.migrate(m, 2, target) as MigrationOutcome.Ready
        val afterMigrate = LineDiff.assertInverseRestores(m.document, migrated.edit)
        val lines = linesOf(afterMigrate)
        val original = lines.indexOf("- [>] a")
        val copy = modelOf(lf(*lines.toTypedArray())).findMigrationCopy(original)!!

        val done = run(lines, original)
        assertEquals(false, done.outcome.copyKept)
        val expected = lines.with(original to "- [ ] a").toMutableList().also { it.removeAt(copy) }
        assertEquals(expected, done.lines)
        assertTrue(done.lines.contains("# 2027"))
        assertTrue(done.lines.contains(heading(2027, 1, 1)))
    }

    @Test
    fun rejections() {
        val lines = listOf("# 2026", d1, "- [ ] p", "- [x] d", "- [-] c", "- nota", "- [>] m")
        for (i in 2..4) assertEquals("line $i", RejectReason.TRANSITION_NOT_SUPPORTED, rejected(lines, i))
        assertEquals(RejectReason.NOT_A_TASK, rejected(lines, 5))
        assertEquals(RejectReason.NOT_A_TASK, rejected(lines, 1))
        assertEquals(RejectReason.INDEX_OUT_OF_RANGE, rejected(lines, -1))
        assertEquals(RejectReason.INDEX_OUT_OF_RANGE, rejected(lines, lines.size))
        // The migrated one is accepted.
        assertEquals(false, run(lines, 6).outcome.copyKept)
    }
}
