package dev.tonatiuham.dotmark.core.action

import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.edit.LineOp
import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.RawLine

/**
 * Undo as an action (D-08): the recorded inverse [edit] of a write, with [base] the model that edit applies to
 * (the model after the write being undone). It follows the same rules as every other action when the file changed
 * (spec 06 section 3.5, spec 02 section 4).
 */
class EditAction(
    override val attempted: AttemptedAction,
    val base: JournalModel,
    val edit: Edit,
) : Action

/**
 * Re-targets the recorded edit of an [EditAction] on a fresh model (D-08): unchanged file -> the edit as is;
 * otherwise every line the edit touches is re-found with [Anchors] (D-05, D-06; plus the descendant block of
 * replaced and deleted lines when the edit touches more than one line, D-07) and the edit is rebuilt at the fresh
 * indices from the fresh lines, never by shifting the old indices.
 */
internal object EditRetargeter {
    private val unsupported = Resolution.Rejected(RejectReason.REPARSE_MISMATCH)

    private class Replace(val baseIndex: Int, val op: LineOp)

    private class Delete(val baseIndices: List<Int>)

    /** [anchor] is the nearest base index above the insertion point, -1 for the start of the file. */
    private class Insert(val anchor: Int, val op: LineOp.InsertLines, val order: Int)

    private class Positioned(val position: Int, val isInsert: Boolean, val order: Int, val op: LineOp)

    fun retarget(action: EditAction, fresh: JournalModel): Resolution {
        val base = action.base
        if (fresh.document == base.document) return Resolution.Ready(action.edit)

        val replaces = ArrayList<Replace>()
        val deletes = ArrayList<Delete>()
        val inserts = ArrayList<Insert>()
        if (!simulate(action.edit, base.size, replaces, deletes, inserts)) return unsupported
        val deleted = deletes.flatMap { it.baseIndices }.toSet()
        if (inserts.any { it.anchor in deleted }) return unsupported

        // Every base line the edit touches, with whether its descendant block must also be unchanged (D-07).
        val multiLine = replaces.size + deleted.size > 1
        val wanted = LinkedHashMap<Int, Boolean>()
        for (r in replaces) wanted[r.baseIndex] = multiLine
        for (i in deleted) wanted[i] = multiLine
        for (ins in inserts) if (ins.anchor >= 0) wanted.merge(ins.anchor, false) { a, b -> a || b }

        val freshIndex = HashMap<Int, Int>()
        for ((baseIndex, withDescendants) in wanted) {
            val anchor = Anchors.anchor(base, baseIndex, withDescendants)
            when (val match = Anchors.find(fresh, anchor)) {
                is AnchorMatch.Found -> freshIndex[baseIndex] = match.index
                is AnchorMatch.Missing -> return Resolution.Discarded(
                    DiscardInfo(action.attempted, anchor.block, match.lineNow, match.reason),
                )
            }
        }
        for (d in deletes) {
            val run = d.baseIndices.map { freshIndex.getValue(it) }
            if (run.zipWithNext().any { (a, b) -> b != a + 1 }) {
                return Resolution.Discarded(
                    DiscardInfo(
                        action.attempted,
                        d.baseIndices.map { text(base, it) },
                        run.map { text(fresh, it) },
                        DiscardReason.BLOCK_CHANGED,
                    ),
                )
            }
        }

        val rebuilt = try {
            rebuild(fresh, replaces, deletes, inserts, freshIndex)
        } catch (e: IllegalArgumentException) {
            return unsupported
        }
        // The rebuilt edit must still produce a valid document on this content (for example a restored missing
        // final newline when lines were appended after it); otherwise it is the file that changed (D-07).
        if (EditApplier.apply(fresh.document, rebuilt) is ApplyResult.Rejected) {
            val touched = wanted.keys.sorted()
            return Resolution.Discarded(
                DiscardInfo(
                    action.attempted,
                    touched.map { text(base, it) },
                    touched.map { text(fresh, freshIndex.getValue(it)) },
                    DiscardReason.BLOCK_CHANGED,
                ),
            )
        }
        return Resolution.Ready(rebuilt)
    }

    /**
     * Runs the ops in order on a list mapping current positions to base indices (null for a line the edit itself
     * inserted). False when an op touches such a line or lies outside the document: Phase 2 and 3 writers never
     * produce that.
     */
    private fun simulate(
        edit: Edit,
        baseSize: Int,
        replaces: MutableList<Replace>,
        deletes: MutableList<Delete>,
        inserts: MutableList<Insert>,
    ): Boolean {
        val pos = ArrayList<Int?>(baseSize)
        for (i in 0 until baseSize) pos.add(i)
        for (op in edit.ops) {
            when (op) {
                is LineOp.ReplaceStateChar, is LineOp.ReplaceLine -> {
                    val b = pos.getOrNull(op.index) ?: return false
                    replaces.add(Replace(b, op))
                }
                is LineOp.DeleteLines -> {
                    val run = ArrayList<Int>(op.expected.size)
                    for (k in op.expected.indices) run.add(pos.getOrNull(op.index + k) ?: return false)
                    deletes.add(Delete(run))
                    repeat(op.expected.size) { pos.removeAt(op.index) }
                }
                is LineOp.InsertLines -> {
                    if (op.index < 0 || op.index > pos.size) return false
                    var k = op.index - 1
                    while (k >= 0 && pos[k] == null) k--
                    inserts.add(Insert(if (k >= 0) pos[k]!! else -1, op, inserts.size))
                    pos.addAll(op.index, List(op.lines.size) { null })
                }
            }
        }
        return true
    }

    /**
     * Replaces first (they keep every index), then deletes and inserts by fresh position descending so earlier
     * positions stay valid; at one position a delete goes before an insert, and inserts sharing an anchor go in
     * reverse of their original order so they end up in it.
     */
    private fun rebuild(
        fresh: JournalModel,
        replaces: List<Replace>,
        deletes: List<Delete>,
        inserts: List<Insert>,
        freshIndex: Map<Int, Int>,
    ): Edit {
        val ops = ArrayList<LineOp>()
        for (r in replaces) {
            val at = freshIndex.getValue(r.baseIndex)
            val line = fresh.document.lines[at]
            ops.add(
                when (val op = r.op) {
                    is LineOp.ReplaceStateChar -> op.copy(index = at, expected = line)
                    is LineOp.ReplaceLine -> {
                        // An op that keeps the separator keeps the fresh one; one that changes it keeps its own.
                        val eol = if (op.replacement.eol == op.expected.eol) line.eol else op.replacement.eol
                        op.copy(index = at, expected = line, replacement = RawLine(op.replacement.text, eol))
                    }
                    else -> error("not a replace op")
                },
            )
        }
        val positioned = ArrayList<Positioned>()
        for ((n, d) in deletes.withIndex()) {
            val first = freshIndex.getValue(d.baseIndices.first())
            val lines = d.baseIndices.map { fresh.document.lines[freshIndex.getValue(it)] }
            positioned.add(Positioned(first, isInsert = false, order = n, op = LineOp.DeleteLines(first, lines)))
        }
        for (ins in inserts) {
            val at = if (ins.anchor < 0) 0 else freshIndex.getValue(ins.anchor) + 1
            positioned.add(Positioned(at, isInsert = true, order = ins.order, op = LineOp.InsertLines(at, ins.op.lines)))
        }
        positioned.sortWith(
            compareByDescending<Positioned> { it.position }
                .thenBy { it.isInsert }
                .thenByDescending { it.order },
        )
        positioned.mapTo(ops) { it.op }
        return Edit(ops)
    }

    private fun text(model: JournalModel, index: Int): String = model.document.lines[index].text
}
