package dev.tonatiuham.dotmark.core.edit

/**
 * A list of line operations applied in order; each op's index refers to the document at that point.
 * The inverse is the reversed list of each op's inverse (the basis of undo).
 */
data class Edit(val ops: List<LineOp>) {
    val isEmpty: Boolean get() = ops.isEmpty()

    fun inverse(): Edit = Edit(ops.asReversed().map { it.inverse() })

    companion object {
        val NONE = Edit(emptyList())
    }
}
