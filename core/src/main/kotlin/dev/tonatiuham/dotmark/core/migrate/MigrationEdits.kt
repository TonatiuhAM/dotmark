package dev.tonatiuham.dotmark.core.migrate

import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.edit.LineOp
import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.insertion.InsertionPlan
import dev.tonatiuham.dotmark.core.insertion.InsertionPlanner
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.RawLine
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.core.model.findMigrationCopy
import dev.tonatiuham.dotmark.core.parse.JournalParser
import java.time.LocalDate

/**
 * Result of planning a migration. [Ready.copyKept] is false for migrate; it exists so un-migrate (plan 03-06) can
 * share the type and report that the copy was left in place (ADR-087).
 */
sealed interface MigrationOutcome {
    data class Ready(val edit: Edit, val copyKept: Boolean = false) : MigrationOutcome

    data class Rejected(val reason: RejectReason) : MigrationOutcome
}

/**
 * Migrate as one compound edit (spec 03 section 3.8.1, spec 06 section 3.2, INS-05): the task and every copied task
 * descendant go to `[>]`, and the copy block is inserted under the target date with the section 3.8 algorithm.
 * Pure: the target date is a parameter captured by the caller (tomorrow, at confirm time); no clock is read here.
 */
object MigrationEdits {
    private const val MIGRATED = ">"
    private const val PENDING = " "

    fun migrate(model: JournalModel, index: Int, targetDate: LocalDate): MigrationOutcome {
        if (index !in 0 until model.size) return MigrationOutcome.Rejected(RejectReason.INDEX_OUT_OF_RANGE)
        val task = model.kindAt(index) as? LineKind.Task
            ?: return MigrationOutcome.Rejected(RejectReason.NOT_A_TASK)
        if (!isOpen(task)) return MigrationOutcome.Rejected(RejectReason.TRANSITION_NOT_SUPPORTED)

        val set = CopyBlock.copySet(model, index) { isOpen(model.kindAt(it) as LineKind.Task) }
        val tasks = set.filter { model.kindAt(it) is LineKind.Task }
        val stateOps: List<LineOp> = tasks.map { j ->
            val t = model.kindAt(j) as LineKind.Task
            LineOp.ReplaceStateChar(j, model.document.lines[j], t.stateOffset, t.stateChar, MIGRATED)
        }

        // The insertion is planned on the document AFTER the state change: when the original is the file's last
        // line, the separator fix (03 section 3.10) is a ReplaceLine that expects the changed line.
        val intermediate = (EditApplier.apply(model.document, Edit(stateOps)) as? ApplyResult.Applied)
            ?.let { JournalParser.parse(it.document) }
            ?: return MigrationOutcome.Rejected(RejectReason.REPARSE_MISMATCH)
        val plan = try {
            InsertionPlanner.underDate(intermediate, targetDate, CopyBlock.copyLines(model, set))
        } catch (e: IllegalArgumentException) {
            // A last line ending in a lone CR cannot take an LF separator without being altered (03 section 3.1).
            return MigrationOutcome.Rejected(RejectReason.REPARSE_MISMATCH)
        }

        val edit = Edit(stateOps + plan.edit.ops)
        if (!readsBackAsIntended(model, set, tasks, plan, edit, targetDate)) {
            return MigrationOutcome.Rejected(RejectReason.REPARSE_MISMATCH)
        }
        return MigrationOutcome.Ready(edit)
    }

    /**
     * Un-migrate as one compound edit (spec 06 section 3.2, INS-05, D-03, ADR-087). Every MIGRATED task of the
     * original block, at any depth, goes back to `[ ]` (RESEARCH A12, OQ6 open). The copy found by
     * [findMigrationCopy] is deleted only when its whole block is exactly what [CopyBlock.copyLines] produces from the
     * original block now; otherwise it is kept and the outcome says so ([MigrationOutcome.Ready.copyKept]). With no
     * copy only the original side is reverted. Heading and year lines migrate may have created are not touched.
     */
    fun unmigrate(model: JournalModel, index: Int): MigrationOutcome {
        if (index !in 0 until model.size) return MigrationOutcome.Rejected(RejectReason.INDEX_OUT_OF_RANGE)
        val task = model.kindAt(index) as? LineKind.Task
            ?: return MigrationOutcome.Rejected(RejectReason.NOT_A_TASK)
        if (task.state != TaskState.MIGRATED) return MigrationOutcome.Rejected(RejectReason.TRANSITION_NOT_SUPPORTED)

        val set = CopyBlock.copySet(model, index) { (model.kindAt(it) as LineKind.Task).state == TaskState.MIGRATED }
        val tasks = set.filter { model.kindAt(it) is LineKind.Task }
        val stateOps: List<LineOp> = tasks.map { j ->
            val t = model.kindAt(j) as LineKind.Task
            LineOp.ReplaceStateChar(j, model.document.lines[j], t.stateOffset, t.stateChar, PENDING)
        }

        val copy = model.findMigrationCopy(index)
        var copyKept = false
        val deletedRuns = ArrayList<IntRange>()
        if (copy != null) {
            val actual = listOf(copy) + model.descendantsOf(copy)
            val expected = CopyBlock.copyLines(model, set)
            val identical = actual.size == expected.size &&
                actual.indices.all { model.document.lines[actual[it]].text == expected[it] }
            if (identical) deletedRuns.addAll(runsOf(actual.sorted())) else copyKept = true
        }

        val lines = model.document.lines
        // Descending start: each index is still valid when its op applies; state ops do not shift indices.
        val deleteOps = deletedRuns.asReversed().map { run ->
            LineOp.DeleteLines(run.first, lines.subList(run.first, run.last + 1).toList())
        }
        val edit = Edit(stateOps + deleteOps)
        if (!revertsOnlyItsOwnLines(model, tasks, deletedRuns, edit)) {
            return MigrationOutcome.Rejected(RejectReason.REPARSE_MISMATCH)
        }
        return MigrationOutcome.Ready(edit, copyKept)
    }

    private fun runsOf(sorted: List<Int>): List<IntRange> {
        val runs = ArrayList<IntRange>()
        var start = sorted[0]
        var previous = start
        for (t in sorted.drop(1)) {
            if (t != previous + 1) {
                runs.add(start..previous)
                start = t
            }
            previous = t
        }
        runs.add(start..previous)
        return runs
    }

    /**
     * Phase 2 D-14 on the whole result: every line outside the deleted runs equals its original with, for the reverted
     * tasks, only the state code point changed, and every reverted task reads back as PENDING.
     */
    private fun revertsOnlyItsOwnLines(
        model: JournalModel,
        tasks: List<Int>,
        deletedRuns: List<IntRange>,
        edit: Edit,
    ): Boolean {
        val applied = EditApplier.apply(model.document, edit) as? ApplyResult.Applied ?: return false
        val deleted = deletedRuns.flatMap { it.toList() }.toSet()
        val reverted = tasks.toSet()
        val expected = ArrayList<RawLine>()
        val newIndex = HashMap<Int, Int>()
        for ((i, line) in model.document.lines.withIndex()) {
            if (i in deleted) continue
            newIndex[i] = expected.size
            expected.add(
                if (i in reverted) {
                    val t = model.kindAt(i) as LineKind.Task
                    RawLine(line.text.substring(0, t.stateOffset) + PENDING + line.text.substring(t.stateOffset + t.stateChar.length), line.eol)
                } else {
                    line
                },
            )
        }
        if (applied.document.lines != expected) return false
        val after = JournalParser.parse(applied.document)
        return tasks.all { (after.kindAt(newIndex.getValue(it)) as? LineKind.Task)?.state == TaskState.PENDING }
    }

    private fun isOpen(task: LineKind.Task): Boolean =
        task.state == TaskState.PENDING || task.state == TaskState.UNKNOWN

    /**
     * Phase 2 D-14 on the whole result: the copy root is a first-level PENDING task of [targetDate] with the original
     * rawText, every copied line keeps kind and rawText and hangs from the copy of its nearest copied ancestor, and
     * every original-side task reads back as MIGRATED with its text unchanged. Anything else writes nothing.
     */
    private fun readsBackAsIntended(
        model: JournalModel,
        set: List<Int>,
        tasks: List<Int>,
        plan: InsertionPlan,
        edit: Edit,
        targetDate: LocalDate,
    ): Boolean {
        val after = (EditApplier.apply(model.document, edit) as? ApplyResult.Applied)
            ?.let { JournalParser.parse(it.document) }
            ?: return false

        val parents = CopyBlock.copyParents(model, set)
        val first = plan.entryIndex
        if (first + set.size > after.size) return false
        for ((k, original) in set.withIndex()) {
            val at = first + k
            val before = model.kindAt(original) as LineKind.Entry
            val now = after.kindAt(at)
            val kindOk = when (before) {
                is LineKind.Task -> now is LineKind.Task && now.state == TaskState.PENDING
                is LineKind.Note -> now is LineKind.Note
            }
            if (!kindOk || (now as LineKind.Entry).rawText != before.rawText) return false
            if (after.dateOf(at) != targetDate) return false
            val parentOk = if (k == 0) after.isFirstLevel(at) else after.parentOf(at) == first + parents[k]
            if (!parentOk) return false
        }

        // Original side: lines at or after the insertion point moved down by the inserted count.
        for (j in tasks) {
            val at = if (j >= plan.firstInserted) j + plan.insertedCount else j
            val before = model.kindAt(j) as LineKind.Task
            val now = after.kindAt(at) as? LineKind.Task ?: return false
            if (now.state != TaskState.MIGRATED || now.rawText != before.rawText) return false
        }
        return true
    }
}
