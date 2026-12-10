package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.edit.LineOp
import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.ParseResult
import dev.tonatiuham.dotmark.core.model.RawLine
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.parse.LosslessCodec
import dev.tonatiuham.dotmark.core.testsupport.Fixtures
import dev.tonatiuham.dotmark.core.testsupport.LineDiff
import dev.tonatiuham.dotmark.core.testsupport.bytes
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import dev.tonatiuham.dotmark.core.writer.EntryEdits
import dev.tonatiuham.dotmark.core.writer.FixEdits
import dev.tonatiuham.dotmark.core.writer.HeadingFixOutcome
import dev.tonatiuham.dotmark.core.writer.StateEdits
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Assume
import org.junit.Test

/**
 * Exhaustive action sweep (SC-01, EDIT-05, ROADMAP Phase 2 criterion 3): every action the core offers is tried on
 * every line of every synthetic fixture and of the private real journal. Each Ready edit must apply, change only
 * its own lines, leave every other line byte-identical with the same [LineKind], and be undone byte-exact by its
 * inverse.
 *
 * Failure messages carry the label, action, line index, kind class name and op types only. Never line text, so the
 * private journal cannot leak through test output (ADR-079, D-02).
 */
class RealFixtureSweepTest {
    @Test
    fun syntheticFixturesSweep() {
        var ready = 0
        for (name in Fixtures.SYNTHETIC) {
            if (name == Fixtures.NON_UTF8) continue
            ready += sweep(fixtureDoc(name), name, redact = false).values.sum()
        }
        assertTrue("the synthetic sweep produced no Ready outcome", ready > 0)
    }

    @Test
    fun realFixtureSweep() {
        val bytes = Fixtures.private("bullet-journal.md")
        Assume.assumeTrue("private real fixture is absent", bytes != null)
        val read = LosslessCodec.read(bytes!!)
        assertTrue("the real fixture is not valid UTF-8", read is ParseResult.Ok)
        val ready = sweep((read as ParseResult.Ok).document, "real", redact = true)
        // Non-vacuous only: no specific figure is asserted (RESEARCH Pitfall 5).
        assertTrue("the real sweep produced no Ready outcome", ready.values.sum() > 0)
    }

    private enum class Action { TAP_CIRCLE, CANCEL, UNCANCEL, EDIT_OWN, EDIT_NEW, CONVERT, CONVERT_NEW, TO_NOTE, TO_NOTE_NEW, DELETE, HOIST, MAKE_CHILD, FIX_HEADING }

    /** Parses [document] once and runs every action on every line; returns the Ready count per action. */
    private fun sweep(document: Document, label: String, redact: Boolean): Map<String, Int> {
        val model = JournalParser.parse(document)
        val readyPerAction = Action.entries.associate { it.name to 0 }.toMutableMap()
        for (i in 0 until model.size) {
            for (action in Action.entries) {
                val ctx = "$label action=${action.name} index=$i kind=${model.kindAt(i)::class.simpleName}"
                val outcome = run(action, model, i) ?: continue
                when (outcome) {
                    is EditOutcome.Ready -> {
                        checkReady(ctx, model, i, action, outcome.edit, redact)
                        readyPerAction[action.name] = readyPerAction.getValue(action.name) + 1
                    }
                    EditOutcome.NoChange -> Unit
                    is EditOutcome.Rejected -> {
                        if (action == Action.EDIT_OWN &&
                            outcome.reason != RejectReason.EMPTY_TEXT && outcome.reason != RejectReason.REPARSE_MISMATCH
                        ) {
                            fail("$ctx: own-text edit rejected with ${outcome.reason}")
                        }
                    }
                }
            }
        }
        return readyPerAction
    }

    /** The outcome of [action] on line [i], or null when the action is not offered for that kind of line. */
    private fun run(action: Action, model: JournalModel, i: Int): EditOutcome? {
        val entry = model.kindAt(i) as? LineKind.Entry
        return when (action) {
            Action.TAP_CIRCLE -> StateEdits.tapCircle(model, i)
            Action.CANCEL -> StateEdits.cancel(model, i)
            Action.UNCANCEL -> StateEdits.uncancel(model, i)
            Action.EDIT_OWN -> entry?.let { EntryEdits.editEntry(model, i, it.text, it.tags) }
            Action.EDIT_NEW -> entry?.let { EntryEdits.editEntry(model, i, "texto de prueba", it.tags) }
            Action.CONVERT -> EntryEdits.convertNoteToTask(model, i)
            Action.CONVERT_NEW -> EntryEdits.convertNoteToTask(model, i, "texto de prueba", entry?.tags)
            Action.TO_NOTE -> EntryEdits.convertTaskToNote(model, i)
            Action.TO_NOTE_NEW -> EntryEdits.convertTaskToNote(model, i, "texto de prueba", entry?.tags)
            Action.DELETE -> EntryEdits.deleteEntry(model, i)
            Action.HOIST -> FixEdits.hoistMalformedEntry(model, i)
            Action.MAKE_CHILD -> FixEdits.makeChildOfPrevious(model, i)
            Action.FIX_HEADING -> when (val o = FixEdits.fixDayHeading(model, i)) {
                is HeadingFixOutcome.Ready -> EditOutcome.Ready(o.edit)
                is HeadingFixOutcome.Rejected -> EditOutcome.Rejected(o.reason)
            }
        }
    }

    private fun checkReady(ctx: String, model: JournalModel, i: Int, action: Action, edit: Edit, redact: Boolean) {
        val before = model.document
        val opTypes = edit.ops.map { it::class.simpleName }
        val applied = EditApplier.apply(before, edit)
        if (applied !is ApplyResult.Applied) {
            fail("$ctx: Ready edit was not applied (${(applied as ApplyResult.Rejected).error}) ops=$opTypes")
        }
        applied as ApplyResult.Applied
        val after = applied.document

        if (action == Action.DELETE) {
            checkDelete(ctx, model, i, edit, after, redact)
        } else {
            checkInPlace(ctx, model, i, action, edit, after, redact)
        }

        val back = EditApplier.apply(after, applied.inverse)
        if (back !is ApplyResult.Applied) {
            fail("$ctx: inverse was not applied (${(back as ApplyResult.Rejected).error}) ops=$opTypes")
        }
        back as ApplyResult.Applied
        // contentEquals, not assertArrayEquals: a failure must not print bytes of the file.
        assertTrue("$ctx: inverse did not restore the original bytes", before.bytes().contentEquals(back.document.bytes()))
    }

    /** Lines are replaced in place: count unchanged, only the op indices change, every other kind is the same. */
    private fun checkInPlace(ctx: String, model: JournalModel, i: Int, action: Action, edit: Edit, after: Document, redact: Boolean) {
        val before = model.document
        val indices = ArrayList<Int>()
        for (op in edit.ops) {
            if (op !is LineOp.ReplaceStateChar && op !is LineOp.ReplaceLine) {
                fail("$ctx: unexpected op ${op::class.simpleName} for an in-place action")
            }
            indices.add(op.index)
        }
        val opSet = indices.toSet()
        assertTrue("$ctx: an op index appears twice", opSet.size == indices.size)
        assertTrue("$ctx: the target line is not edited", i in opSet)
        val allowed = when (action) {
            Action.TAP_CIRCLE, Action.CANCEL -> setOf(i) + model.descendantsOf(i)
            else -> setOf(i)
        }
        assertTrue("$ctx: edit touches indices $opSet outside the allowed $allowed", allowed.containsAll(opSet))
        assertTrue("$ctx: line count changed", after.lines.size == before.lines.size)

        val changed = before.lines.indices.filter { before.lines[it] != after.lines[it] }.toSet()
        assertTrue("$ctx: changed indices $changed differ from op indices $opSet", changed == opSet)

        val expected = before.lines.mapIndexed { idx, line -> if (idx in opSet) after.lines[idx] else line }
        LineDiff.assertLines(expected, after, redact)

        for (op in edit.ops) {
            if (op is LineOp.ReplaceStateChar) checkStateCharOnly(ctx, op, before.lines[op.index], after.lines[op.index])
        }

        val reparsed = JournalParser.parse(after)
        when (action) {
            Action.CONVERT, Action.CONVERT_NEW -> {
                assertTrue("$ctx: it is not a pending task now", (reparsed.kindAt(i) as? LineKind.Task)?.state == TaskState.PENDING)
                if (action == Action.CONVERT) checkCheckboxOnly(ctx, note = before.lines[i], task = after.lines[i])
            }
            Action.TO_NOTE, Action.TO_NOTE_NEW -> {
                assertTrue("$ctx: it was not a pending task", (model.kindAt(i) as? LineKind.Task)?.state == TaskState.PENDING)
                assertTrue("$ctx: it is not a note now", reparsed.kindAt(i) is LineKind.Note)
                if (action == Action.TO_NOTE) checkCheckboxOnly(ctx, note = after.lines[i], task = before.lines[i])
            }
            else -> Unit
        }
        for (j in before.lines.indices) {
            if (j in opSet) continue
            if (reparsed.kindAt(j) != model.kindAt(j)) {
                fail("$ctx: kind of untouched line $j changed from ${model.kindAt(j)::class.simpleName} to ${reparsed.kindAt(j)::class.simpleName}")
            }
        }
    }

    /** [task] is [note] with `[ ]`, and the space that may follow it, after its bullet. */
    private fun checkCheckboxOnly(ctx: String, note: RawLine, task: RawLine) {
        val at = note.text.indexOf("- ") + 2
        val head = note.text.substring(0, at)
        val rest = note.text.substring(at)
        assertTrue("$ctx: eol changed", note.eol == task.eol)
        assertTrue("$ctx: more than the checkbox changed", task.text == "$head[ ] $rest" || task.text == "$head[ ]$rest")
    }

    private fun checkStateCharOnly(ctx: String, op: LineOp.ReplaceStateChar, old: RawLine, new: RawLine) {
        val end = op.offset + op.from.length
        assertTrue("$ctx: eol changed", old.eol == new.eol)
        assertTrue("$ctx: the state edit moved bytes before the state code point", new.text.startsWith(old.text.substring(0, op.offset)))
        assertTrue("$ctx: the state edit moved bytes after the state code point", new.text.endsWith(old.text.substring(end)))
        assertTrue(
            "$ctx: the state edit changed the line length by more than the state code point",
            new.text.length - old.text.length == op.to.length - op.from.length,
        )
        assertTrue("$ctx: the replaced segment is not the written code point", new.text.startsWith(op.to, op.offset))
    }

    /** A delete removes exactly the target plus its descendants, in order, and nothing else. */
    private fun checkDelete(ctx: String, model: JournalModel, i: Int, edit: Edit, after: Document, redact: Boolean) {
        val before = model.document
        val removed = HashSet<Int>()
        for (op in edit.ops) {
            if (op !is LineOp.DeleteLines) fail("$ctx: unexpected op ${op::class.simpleName} for a delete")
            op as LineOp.DeleteLines
            for (k in op.expected.indices) removed.add(op.index + k)
        }
        val wanted = (listOf(i) + model.descendantsOf(i)).toSet()
        assertTrue("$ctx: removed indices $removed differ from the target and its descendants $wanted", removed == wanted)

        val keptIndices = before.lines.indices.filter { it !in removed }
        LineDiff.assertLines(keptIndices.map { before.lines[it] }, after, redact)

        val reparsed = JournalParser.parse(after)
        for ((newIndex, oldIndex) in keptIndices.withIndex()) {
            if (reparsed.kindAt(newIndex) != model.kindAt(oldIndex)) {
                fail("$ctx: kind of kept line $oldIndex changed from ${model.kindAt(oldIndex)::class.simpleName} to ${reparsed.kindAt(newIndex)::class.simpleName}")
            }
        }
    }
}
