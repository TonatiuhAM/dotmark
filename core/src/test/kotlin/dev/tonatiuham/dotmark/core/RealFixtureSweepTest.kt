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
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Exhaustive sweep (SC-01, EDIT-05, ROADMAP criterion 3): every action the core offers on every line of
 * every fixture. Each Ready edit applies, touches only its own target lines, leaves the other lines and
 * their LineKind unchanged, and its inverse restores the original bytes.
 *
 * Messages carry the label, the action, the line index, the kind simple name and op types only. Nothing
 * content-derived is asserted or printed for the private fixture (ADR-079, D-02, Pitfall 5).
 */
class RealFixtureSweepTest {
    private enum class Family { STATE, OWN_TEXT, NEW_TEXT, CONVERT, DELETE, FIX }

    /** What one action answered on one line, whichever writer type produced it. */
    private sealed interface Out {
        data class Ready(val edit: Edit) : Out
        data object NoChange : Out
        data class Rejected(val reason: RejectReason) : Out
    }

    private class Action(val name: String, val family: Family, val run: (JournalModel, Int) -> Out?)

    private fun toOut(outcome: EditOutcome): Out = when (outcome) {
        is EditOutcome.Ready -> Out.Ready(outcome.edit)
        EditOutcome.NoChange -> Out.NoChange
        is EditOutcome.Rejected -> Out.Rejected(outcome.reason)
    }

    private fun entryAt(model: JournalModel, i: Int): LineKind.Entry? = model.kindAt(i) as? LineKind.Entry

    private val actions: List<Action> = listOf(
        Action("tapCircle", Family.STATE) { m, i -> toOut(StateEdits.tapCircle(m, i)) },
        Action("cancel", Family.STATE) { m, i -> toOut(StateEdits.cancel(m, i)) },
        Action("uncancel", Family.STATE) { m, i -> toOut(StateEdits.uncancel(m, i)) },
        Action("editEntryOwnText", Family.OWN_TEXT) { m, i ->
            entryAt(m, i)?.let { toOut(EntryEdits.editEntry(m, i, it.text, it.tags)) }
        },
        Action("editEntryNewText", Family.NEW_TEXT) { m, i ->
            entryAt(m, i)?.let { toOut(EntryEdits.editEntry(m, i, "texto de prueba", it.tags)) }
        },
        Action("convertNoteToTask", Family.CONVERT) { m, i -> toOut(EntryEdits.convertNoteToTask(m, i)) },
        Action("deleteEntry", Family.DELETE) { m, i -> toOut(EntryEdits.deleteEntry(m, i)) },
        Action("hoistMalformedEntry", Family.FIX) { m, i -> toOut(FixEdits.hoistMalformedEntry(m, i)) },
        Action("makeChildOfPrevious", Family.FIX) { m, i -> toOut(FixEdits.makeChildOfPrevious(m, i)) },
        Action("fixDayHeading", Family.FIX) { m, i ->
            when (val r = FixEdits.fixDayHeading(m, i)) {
                is HeadingFixOutcome.Ready -> Out.Ready(r.edit)
                is HeadingFixOutcome.Rejected -> Out.Rejected(r.reason)
            }
        },
    )

    @Test
    fun syntheticFixturesSweep() {
        var ready = 0
        for (name in Fixtures.SYNTHETIC.filter { it != "non-utf8.md" }) {
            ready += sweep(fixtureDoc(name), label = name, redact = false).values.sum()
        }
        assertTrue("the synthetic fixtures must produce Ready edits", ready > 0)
    }

    @Test
    fun realFixtureSweep() {
        val bytes = Fixtures.private("bullet-journal.md")
        assumeTrue("real fixture absent", bytes != null)
        val parsed = LosslessCodec.read(bytes!!)
        assumeTrue("real fixture not valid UTF-8", parsed is ParseResult.Ok)
        val counts = sweep((parsed as ParseResult.Ok).document, label = "real-fixture", redact = true)
        assertTrue("the real fixture must produce Ready edits (sweep is not vacuous)", counts.values.sum() > 0)
    }

    /** Runs every action on every line of [document]; returns the number of Ready outcomes per action. */
    private fun sweep(document: Document, label: String, redact: Boolean): Map<String, Int> {
        val model = JournalParser.parse(document)
        val original = document.bytes()
        val failures = ArrayList<String>()
        val readyCount = LinkedHashMap<String, Int>().also { m -> actions.forEach { m[it.name] = 0 } }

        for (i in 0 until model.size) {
            val kindName = model.kindAt(i)::class.simpleName
            for (action in actions) {
                val out = action.run(model, i) ?: continue
                val where = "$label ${action.name} index=$i kind=$kindName"
                when (out) {
                    is Out.NoChange -> Unit
                    is Out.Rejected -> {
                        if (action.family == Family.OWN_TEXT &&
                            out.reason != RejectReason.EMPTY_TEXT &&
                            out.reason != RejectReason.REPARSE_MISMATCH
                        ) {
                            failures += "$where: own-text edit rejected with ${out.reason}"
                        }
                    }
                    is Out.Ready -> {
                        readyCount[action.name] = readyCount.getValue(action.name) + 1
                        checkReady(document, model, original, i, action, out.edit, where, redact, failures)
                    }
                }
            }
        }
        if (failures.isNotEmpty()) {
            fail("${failures.size} sweep failure(s):\n" + failures.take(25).joinToString("\n"))
        }
        return readyCount
    }

    private fun checkReady(
        document: Document,
        model: JournalModel,
        original: ByteArray,
        i: Int,
        action: Action,
        edit: Edit,
        where: String,
        redact: Boolean,
        failures: MutableList<String>,
    ) {
        val opTypes = edit.ops.map { it::class.simpleName }
        fun problem(text: String) {
            failures += "$where ops=$opTypes: $text"
        }
        fun guard(step: String, block: () -> Unit) {
            try {
                block()
            } catch (e: AssertionError) {
                problem("$step: ${e.message}")
            }
        }

        if (edit.isEmpty) return problem("Ready edit has no ops")
        val applied = when (val r = EditApplier.apply(document, edit)) {
            is ApplyResult.Applied -> r
            is ApplyResult.Rejected -> return problem("edit not applied (${r.error::class.simpleName})")
        }
        val after = applied.document
        val lines = document.lines
        val opIndices = edit.ops.map { it.index }.toSet()
        val own = setOf(i) + model.descendantsOf(i)

        if (action.family == Family.DELETE) {
            if (!edit.ops.all { it is LineOp.DeleteLines }) return problem("delete uses an op other than DeleteLines")
            val deletes = edit.ops.filterIsInstance<LineOp.DeleteLines>()
            // Descending, non-overlapping runs keep every op index in original coordinates.
            if (!deletes.zipWithNext().all { (a, b) -> b.index + b.expected.size <= a.index }) {
                return problem("DeleteLines are not in descending order")
            }
            val removed = deletes.flatMap { it.index until it.index + it.expected.size }.toSet()
            if (removed != own) problem("removed set differs from target plus descendants")
            val kept = lines.indices.filter { it !in removed }
            guard("remaining lines") {
                LineDiff.assertLines(kept.map { lines[it] }, after, redact)
            }
            guard("kinds of remaining lines") {
                val newModel = JournalParser.parse(after)
                for ((newIndex, oldIndex) in kept.withIndex()) {
                    assertTrue("kind changed at original index $oldIndex", newModel.kindAt(newIndex) == model.kindAt(oldIndex))
                }
            }
        } else {
            when (action.family) {
                Family.STATE -> {
                    if (!edit.ops.all { it is LineOp.ReplaceStateChar }) return problem("state edit uses an op other than ReplaceStateChar")
                    if (i !in opIndices || !own.containsAll(opIndices)) problem("state edit targets lines outside the entry and its descendants")
                }
                else -> {
                    if (!edit.ops.all { it is LineOp.ReplaceLine }) return problem("edit uses an op other than ReplaceLine")
                    if (opIndices != setOf(i)) problem("edit targets lines other than the line itself")
                }
            }
            if (after.lines.size != lines.size) return problem("line count changed")
            val expected = lines.toMutableList()
            for (index in opIndices) expected[index] = after.lines[index]
            guard("other lines") { LineDiff.assertLines(expected, after, redact) }
            for (index in opIndices) {
                if (after.lines[index] == lines[index]) problem("target index $index was not changed")
            }
            for (op in edit.ops.filterIsInstance<LineOp.ReplaceStateChar>()) {
                val old = lines[op.index]
                val new = after.lines[op.index]
                val from = op.offset + op.from.length
                val sameOutside = new.eol == old.eol &&
                    new.text.length == old.text.length - op.from.length + op.to.length &&
                    new.text.startsWith(old.text.substring(0, op.offset)) &&
                    new.text.endsWith(old.text.substring(from))
                if (!sameOutside) problem("state edit changed more than the state code point at index ${op.index}")
            }
            guard("kinds of other lines") {
                val newModel = JournalParser.parse(after)
                for (j in lines.indices) {
                    if (j in opIndices) continue
                    assertTrue("kind changed at index $j", newModel.kindAt(j) == model.kindAt(j))
                }
            }
        }

        val back = when (val r = EditApplier.apply(after, applied.inverse)) {
            is ApplyResult.Applied -> r
            is ApplyResult.Rejected -> return problem("inverse not applied (${r.error::class.simpleName})")
        }
        if (!back.document.bytes().contentEquals(original)) problem("inverse did not restore the original bytes")
    }
}
