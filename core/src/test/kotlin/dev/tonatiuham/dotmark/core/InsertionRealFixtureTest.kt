package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.edit.LineOp
import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.insertion.Insertions
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.core.migrate.CopyBlock
import dev.tonatiuham.dotmark.core.migrate.MigrationEdits
import dev.tonatiuham.dotmark.core.migrate.MigrationOutcome
import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.ParseResult
import dev.tonatiuham.dotmark.core.model.RawLine
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.core.model.findMigrationCopy
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.parse.LosslessCodec
import dev.tonatiuham.dotmark.core.testsupport.Fixtures
import dev.tonatiuham.dotmark.core.testsupport.LineDiff
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Assume
import org.junit.Test

/** Where an insertion landed: the document after the edit and the inserted [range] in its line numbers. */
internal class EditShape(val after: Document, val range: IntRange)

/**
 * Applies [edit] to [before] and requires that it only inserts one range of lines, optionally restates the lines of
 * [restated] (index of `before` -> new text, eol kept) and fixes the separator of a last line that had none (spec 03
 * sections 3.1 and 3.10). Every other line must be byte-identical and the inverse must restore the bytes (SC-02).
 * Messages carry [ctx] and indices only; line text appears only when [redact] is false.
 */
internal fun assertOnlyInserted(
    ctx: String,
    before: Document,
    edit: Edit,
    redact: Boolean,
    restated: Map<Int, String> = emptyMap(),
): EditShape {
    val inserts = edit.ops.filterIsInstance<LineOp.InsertLines>()
    assertTrue("$ctx: expected exactly one insert op, got ${inserts.size}", inserts.size == 1)
    var fixedEol: String? = null
    for (op in edit.ops) {
        when (op) {
            is LineOp.InsertLines, is LineOp.ReplaceStateChar -> Unit
            is LineOp.ReplaceLine -> {
                assertTrue(
                    "$ctx: a line replacement that is not the final separator at index ${op.index}",
                    op.index == before.lines.size - 1 && op.expected.eol.isEmpty() &&
                        op.replacement.eol.isNotEmpty() && op.replacement.text == op.expected.text,
                )
                fixedEol = op.replacement.eol
            }
            is LineOp.DeleteLines -> fail("$ctx: unexpected delete op")
        }
    }
    val after = LineDiff.assertInverseRestores(before, edit)
    val insert = inserts.single()
    val range = insert.index until insert.index + insert.lines.size
    val expected = before.lines.mapIndexed { i, line -> RawLine(restated[i] ?: line.text, line.eol) }.toMutableList()
    val separator = fixedEol
    if (separator != null) expected[expected.size - 1] = RawLine(expected.last().text, separator)
    assertTrue("$ctx: inserted range $range lies outside the result", range.last < after.lines.size)
    expected.addAll(range.first, after.lines.subList(range.first, range.last + 1))
    LineDiff.assertLines(expected, after, redact)
    return EditShape(after, range)
}

/**
 * Sweep of insertion and of migrate / un-migrate over every synthetic fixture and the private real journal (testing
 * section 4.4, INS-01..05, SC-02, ADR-079). Messages carry the label, step, index, date and kind class name only;
 * with `redact` never any line text, so the private journal cannot leak through test output.
 */
class InsertionRealFixtureTest {
    @Test
    fun syntheticFixturesSweep() {
        var inserted = 0
        var migrated = 0
        for (name in Fixtures.SYNTHETIC) {
            if (name == Fixtures.NON_UTF8) continue
            val counts = sweep(fixtureDoc(name), name, redact = false)
            inserted += counts.insertions
            migrated += counts.migrations
        }
        assertTrue("the synthetic sweep produced no Ready insertion", inserted > 0)
        assertTrue("the synthetic sweep produced no Ready migration", migrated > 0)
    }

    @Test
    fun realFixtureSweep() {
        val bytes = Fixtures.private("bullet-journal.md")
        Assume.assumeTrue("private real fixture is absent", bytes != null)
        val read = LosslessCodec.read(bytes!!)
        assertTrue("the real fixture is not valid UTF-8", read is ParseResult.Ok)
        // Non-vacuous only: no specific figure is asserted (RESEARCH Pitfall 5).
        val counts = sweep((read as ParseResult.Ok).document, "real", redact = true)
        assertTrue("the real sweep produced no Ready insertion", counts.insertions > 0)
        assertTrue("the real sweep produced no Ready migration", counts.migrations > 0)
    }

    private class Counts(val insertions: Int, val migrations: Int)

    private fun sweep(document: Document, label: String, redact: Boolean): Counts {
        val model = JournalParser.parse(document)
        var insertions = 0
        for (date in insertionDates(model)) {
            sweepInsertion(model, label, date, redact)
            insertions++
        }
        return Counts(insertions, sweepMigrations(model, label, redact))
    }

    // ---- insertion ------------------------------------------------------------------------------------------

    private fun insertionDates(model: JournalModel): List<LocalDate> {
        val headings = (0 until model.size).mapNotNull { (model.kindAt(it) as? LineKind.DayHeading)?.date }
        if (headings.isEmpty()) {
            return listOf(
                LocalDate.of(2025, 6, 15),
                LocalDate.of(2026, 11, 30),
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 31),
                LocalDate.of(2027, 1, 1),
            )
        }
        val first = headings.min().minusDays(3)
        val last = headings.max().plusDays(3)
        val dates = LinkedHashSet<LocalDate>()
        var d = first
        while (!d.isAfter(last)) {
            dates.add(d)
            d = d.plusDays(1)
        }
        dates.add(LocalDate.of(headings.max().year, 12, 31).plusDays(1))
        return dates.toList()
    }

    private fun sweepInsertion(model: JournalModel, label: String, date: LocalDate, redact: Boolean) {
        val ctx = "$label step=create date=$date"
        val outcome = Insertions.createEntry(model, date, NewEntryKind.TASK, "prueba", emptyList())
        assertTrue("$ctx: expected Ready but was ${outcome::class.simpleName}", outcome is EditOutcome.Ready)
        val shape = assertOnlyInserted(ctx, model.document, (outcome as EditOutcome.Ready).edit, redact)
        val after = JournalParser.parse(shape.after)

        val entries = shape.range.filter { r ->
            val kind = after.kindAt(r)
            kind is LineKind.Task && kind.rawText == "prueba" && after.isFirstLevel(r)
        }
        assertEquals("$ctx: inserted entries", 1, entries.size)
        assertEquals("$ctx: date of the entry", date, after.dateOf(entries.single()))
        checkOrdering(ctx, after, shape.range, date)
    }

    /** D-10: a created day heading sits before the first older day of its year and after no older one. */
    private fun checkOrdering(ctx: String, after: JournalModel, range: IntRange, date: LocalDate) {
        val heading = range.firstOrNull { (after.kindAt(it) as? LineKind.DayHeading)?.date == date } ?: return
        var year = heading - 1
        while (year >= 0 && after.kindAt(year) !is LineKind.YearHeading) year--
        assertTrue("$ctx: created heading at $heading has no year heading above", year >= 0)
        assertEquals("$ctx: year of the heading", date.year, (after.kindAt(year) as LineKind.YearHeading).year)
        for (k in year + 1 until heading) {
            val other = (after.kindAt(k) as? LineKind.DayHeading)?.date ?: continue
            assertFalse("$ctx: heading at $k is older than the created one", other.isBefore(date))
        }
        var next = heading + 1
        while (next < after.size && after.kindAt(next) !is LineKind.YearHeading) {
            val other = (after.kindAt(next) as? LineKind.DayHeading)?.date
            if (other != null) {
                assertTrue("$ctx: next heading at $next is not older than the created one", other.isBefore(date))
                break
            }
            next++
        }
    }

    // ---- migrate and un-migrate -----------------------------------------------------------------------------

    private fun isOpen(state: TaskState) = state == TaskState.PENDING || state == TaskState.UNKNOWN

    /** [text] of a task line with its state code point replaced by [state]. */
    private fun withState(task: LineKind.Task, text: String, state: String): String =
        text.substring(0, task.stateOffset) + state + text.substring(task.stateOffset + task.stateChar.length)

    private fun assertTexts(ctx: String, expected: List<String>, actual: Document, redact: Boolean) {
        val got = actual.lines.map { it.text }
        val differing = (0 until maxOf(expected.size, got.size)).filter { expected.getOrNull(it) != got.getOrNull(it) }
        if (differing.isEmpty()) return
        val sb = StringBuilder("$ctx: lines differ at indices $differing (expected ${expected.size} lines, got ${got.size})")
        if (!redact) for (i in differing) sb.append("\n  [$i] expected=${expected.getOrNull(i)} actual=${got.getOrNull(i)}")
        fail(sb.toString())
    }

    /** Returns the number of Ready migrations. */
    private fun sweepMigrations(model: JournalModel, label: String, redact: Boolean): Int {
        var ready = 0
        for (i in 0 until model.size) {
            val task = model.kindAt(i) as? LineKind.Task ?: continue
            if (!isOpen(task.state)) continue
            val date = model.dateOf(i) ?: continue
            val target = date.plusDays(1)
            val ctx = "$label step=migrate index=$i date=$date kind=${task::class.simpleName}"

            val outcome = MigrationEdits.migrate(model, i, target)
            if (outcome is MigrationOutcome.Rejected) {
                assertEquals("$ctx: rejection", RejectReason.REPARSE_MISMATCH, outcome.reason)
                continue
            }
            outcome as MigrationOutcome.Ready
            ready++

            val set = CopyBlock.copySet(model, i) { j -> isOpen((model.kindAt(j) as LineKind.Task).state) }
            val tasks = set.filter { model.kindAt(it) is LineKind.Task }
            val restated = tasks.associateWith { j ->
                withState(model.kindAt(j) as LineKind.Task, model.document.lines[j].text, ">")
            }
            val shape = assertOnlyInserted(ctx, model.document, outcome.edit, redact, restated)
            val after = JournalParser.parse(shape.after)
            val count = shape.range.count()
            val moved = if (i >= shape.range.first) i + count else i

            val copyRoot = shape.range.firstOrNull { r ->
                val kind = after.kindAt(r)
                kind is LineKind.Task && after.isFirstLevel(r) && kind.rawText == task.rawText
            }
            assertNotNull("$ctx: the copy root is not in the inserted range", copyRoot)
            val found = after.findMigrationCopy(moved)
            assertNotNull("$ctx: findMigrationCopy found no copy", found)
            checkUnmigrate(ctx, model, after, i, moved, copyRoot!!, found!!, set, shape.range, target, redact)
        }
        return ready
    }

    private fun checkUnmigrate(
        ctx: String,
        before: JournalModel,
        after: JournalModel,
        original: Int,
        moved: Int,
        copyRoot: Int,
        found: Int,
        set: List<Int>,
        range: IntRange,
        target: LocalDate,
        redact: Boolean,
    ) {
        val unCtx = "$ctx then=unmigrate"
        val outcome = MigrationEdits.unmigrate(after, moved)
        assertTrue("$unCtx: expected Ready but was ${outcome::class.simpleName}", outcome is MigrationOutcome.Ready)
        outcome as MigrationOutcome.Ready
        val final = LineDiff.assertInverseRestores(after.document, outcome.edit)

        // An identical first-level line that comes earlier (same day after the original, or already on the target
        // day) is taken as the copy (OQ1; flagged INS-05 adjacency): only its bounds are checked.
        if (found != copyRoot) {
            assertTrue("$unCtx: another copy was found on a date after the target", !after.dateOf(found)!!.isAfter(target))
            return
        }
        // A `[>]` descendant that was already migrated before is reverted too (RESEARCH A12, OQ6 open): the expected
        // copy then has more lines than the inserted one, so the copy is kept.
        val preMigrated = before.descendantsOf(original).any { (before.kindAt(it) as? LineKind.Task)?.state == TaskState.MIGRATED }
        if (preMigrated) {
            assertTrue("$unCtx: a copy that differs from the expected block was not kept", outcome.copyKept)
            return
        }
        assertFalse("$unCtx: the untouched copy was kept", outcome.copyKept)

        val copyBlock = copyRoot until copyRoot + set.size
        val restoredAt = set.filter { before.kindAt(it) is LineKind.Task }
            .associate { j -> (if (j >= range.first) j + range.count() else j) to j }
        val expectedLines = ArrayList<RawLine>()
        for ((k, line) in after.document.lines.withIndex()) {
            if (k in copyBlock) continue
            val j = restoredAt[k]
            expectedLines.add(
                if (j == null) line else RawLine(withState(before.kindAt(j) as LineKind.Task, before.document.lines[j].text, " "), line.eol),
            )
        }
        LineDiff.assertLines(expectedLines, final, redact)

        // Equal to the original lines except the day / year block lines migrate created (03 section 3.1).
        val created = range.filter { it !in copyBlock }.map { after.document.lines[it].text }
        val expectedTexts = before.document.lines.indices.map { k ->
            val text = before.document.lines[k].text
            if (k in set) withState(before.kindAt(k) as? LineKind.Task ?: return@map text, text, " ") else text
        }.toMutableList()
        expectedTexts.addAll(range.first, created)
        assertTexts(unCtx, expectedTexts, final, redact)
    }
}
