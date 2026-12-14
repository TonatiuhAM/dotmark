package dev.tonatiuham.dotmark.domain.projection

import dev.tonatiuham.dotmark.core.action.LineAnchor
import dev.tonatiuham.dotmark.core.action.Region
import dev.tonatiuham.dotmark.core.model.JournalModel

/** RED stub (plan 06-02 Task 2): signatures only. */
data class WidgetTaskRef(
    val key: String,
    val epochDay: Long?,
    val year: Int?,
    val index: Int,
    val ordinal: Int,
    val identicalCount: Int,
    val block: List<String>,
) {
    fun toLineAnchor(): LineAnchor = LineAnchor(index, Region(null, null), false, block, ordinal, identicalCount)

    fun encode(): String = ""

    companion object {
        fun of(model: JournalModel, row: EntryRow): WidgetTaskRef = WidgetTaskRef(row.key, null, null, -1, 0, 0, listOf(""))

        fun decode(text: String): WidgetTaskRef? = null
    }
}
