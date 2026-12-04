package dev.tonatiuham.dotmark.core.edit

/**
 * An ordered list of [LineOp]s. Ops apply in list order and each op's index refers to the document at that
 * point. Writers that delete several non-contiguous runs emit them in descending index order so earlier
 * indices stay valid.
 */
data class Edit(val ops: List<LineOp>) {
    /** The reversed list of each op's inverse: applying it after this edit restores the previous document. */
    fun inverse(): Edit = Edit(ops.asReversed().map { it.inverse() })

    val isEmpty: Boolean get() = ops.isEmpty()

    companion object {
        val NONE: Edit = Edit(emptyList())
    }
}
