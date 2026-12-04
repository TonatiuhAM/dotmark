package dev.tonatiuham.dotmark.core.edit

import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.RawLine

/** Why an [Edit] was not applied. Carries indices only, never line text. */
sealed interface EditError {
    /** Op [opIndex] expected content that line [lineIndex] does not have (text or eol differs). */
    data class Mismatch(val opIndex: Int, val lineIndex: Int) : EditError

    /** Op [opIndex] targets [lineIndex], outside the document at that point. */
    data class OutOfRange(val opIndex: Int, val lineIndex: Int) : EditError

    /** The edited document would not be well-formed, so it could merge or split lines on write. */
    data object InvalidResult : EditError
}

sealed interface ApplyResult {
    /** [document] is the new document; applying [inverse] to it gives back the input. */
    data class Applied(val document: Document, val inverse: Edit) : ApplyResult

    /** Nothing was changed. */
    data class Rejected(val error: EditError) : ApplyResult
}

/**
 * Verified, all-or-nothing application of an [Edit] (spec 02 sections 4 and 6.2, spec 04 section 3.4).
 * Every op is checked against a working copy of the lines as they evolve; the input [Document] is never
 * mutated and a rejection returns before any result exists.
 */
object EditApplier {
    fun apply(document: Document, edit: Edit): ApplyResult {
        val working = ArrayList(document.lines)
        for ((opIndex, op) in edit.ops.withIndex()) {
            val error = try {
                applyOp(working, op, opIndex)
            } catch (e: IllegalArgumentException) {
                // A RawLine invariant (LF in text, CR before an LF eol) would be violated by this op.
                return ApplyResult.Rejected(EditError.InvalidResult)
            }
            if (error != null) return ApplyResult.Rejected(error)
        }
        val result = Document(document.bom, working)
        if (!result.isWellFormed()) return ApplyResult.Rejected(EditError.InvalidResult)
        return ApplyResult.Applied(result, edit.inverse())
    }

    /** Mutates [working] and returns null, or returns the error without having changed [working]. */
    private fun applyOp(working: MutableList<RawLine>, op: LineOp, opIndex: Int): EditError? {
        when (op) {
            is LineOp.ReplaceStateChar -> {
                if (op.index !in working.indices) return EditError.OutOfRange(opIndex, op.index)
                if (working[op.index] != op.expected || !op.expected.text.startsWith(op.from, op.offset)) {
                    return EditError.Mismatch(opIndex, op.index)
                }
                working[op.index] = op.written()
            }
            is LineOp.ReplaceLine -> {
                if (op.index !in working.indices) return EditError.OutOfRange(opIndex, op.index)
                if (working[op.index] != op.expected) return EditError.Mismatch(opIndex, op.index)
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
                repeat(op.expected.size) { working.removeAt(op.index) }
            }
        }
        return null
    }
}
