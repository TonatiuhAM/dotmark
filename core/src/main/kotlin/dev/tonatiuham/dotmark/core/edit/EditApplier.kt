package dev.tonatiuham.dotmark.core.edit

import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.RawLine

sealed interface EditError {
    /** The op at `opIndex` found different content (text or eol) at `lineIndex` than it expected. */
    data class Mismatch(val opIndex: Int, val lineIndex: Int) : EditError

    /** The op at `opIndex` targets a line outside the document as it was at that point. */
    data class OutOfRange(val opIndex: Int, val lineIndex: Int) : EditError

    /** The result would not be well-formed (it could merge or split lines on write). */
    data object InvalidResult : EditError
}

sealed interface ApplyResult {
    data class Applied(val document: Document, val inverse: Edit) : ApplyResult

    data class Rejected(val error: EditError) : ApplyResult
}

/**
 * Verified, all-or-nothing application of an [Edit] (EDIT-05, 04 3.4). Works on a copy of the lines:
 * the input document is never mutated and a rejection returns before any result exists.
 */
object EditApplier {
    fun apply(document: Document, edit: Edit): ApplyResult {
        val working = ArrayList(document.lines)
        for ((opIndex, op) in edit.ops.withIndex()) {
            val error = applyOp(working, op, opIndex)
            if (error != null) return ApplyResult.Rejected(error)
        }
        val result = Document(document.bom, working)
        if (!result.isWellFormed()) return ApplyResult.Rejected(EditError.InvalidResult)
        return ApplyResult.Applied(result, edit.inverse())
    }

    private fun applyOp(working: MutableList<RawLine>, op: LineOp, opIndex: Int): EditError? {
        when (op) {
            is LineOp.ReplaceStateChar -> {
                checkLine(working, op.index, op.expected, opIndex)?.let { return it }
                val written = try {
                    op.written()
                } catch (e: IllegalArgumentException) {
                    // `to` would break a RawLine invariant (e.g. LF, or CR before an LF eol).
                    return EditError.InvalidResult
                }
                working[op.index] = written
            }
            is LineOp.ReplaceLine -> {
                checkLine(working, op.index, op.expected, opIndex)?.let { return it }
                working[op.index] = op.replacement
            }
            is LineOp.InsertLines -> {
                if (op.index < 0 || op.index > working.size) return EditError.OutOfRange(opIndex, op.index)
                working.addAll(op.index, op.lines)
            }
            is LineOp.DeleteLines -> {
                if (op.index < 0 || op.index + op.expected.size > working.size) {
                    return EditError.OutOfRange(opIndex, op.index)
                }
                for (k in op.expected.indices) {
                    if (working[op.index + k] != op.expected[k]) return EditError.Mismatch(opIndex, op.index + k)
                }
                working.subList(op.index, op.index + op.expected.size).clear()
            }
        }
        return null
    }

    private fun checkLine(working: List<RawLine>, index: Int, expected: RawLine, opIndex: Int): EditError? {
        if (index < 0 || index >= working.size) return EditError.OutOfRange(opIndex, index)
        if (working[index] != expected) return EditError.Mismatch(opIndex, index)
        return null
    }
}
