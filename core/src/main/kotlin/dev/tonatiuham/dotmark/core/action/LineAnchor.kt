package dev.tonatiuham.dotmark.core.action

import dev.tonatiuham.dotmark.core.model.JournalModel
import java.time.LocalDate

/**
 * The day section or year level a line belongs to (D-05): [date] is the valid day heading above it; for lines
 * without one, [year] is the year heading above (both null before the first year heading).
 */
data class Region(val date: LocalDate?, val year: Int?)

/**
 * Where the target of an action was and what must still be there to retry it (D-05, D-06, D-07).
 * [block] is the target text followed, when [withDescendants], by the texts of its descendant entries.
 * [ordinal] (0-based) and [identicalCount] say which of the identical lines of the region the target was.
 */
data class LineAnchor(
    val index: Int,
    val region: Region,
    val withDescendants: Boolean,
    val block: List<String>,
    val ordinal: Int,
    val identicalCount: Int,
)

sealed interface AnchorMatch {
    data class Found(val index: Int) : AnchorMatch

    /** [lineNow] is the "how it is now" of the notice; null means the line no longer exists. */
    data class Missing(val reason: DiscardReason, val lineNow: List<String>?) : AnchorMatch
}

object Anchors {
    fun regionOf(model: JournalModel, index: Int): Region {
        val date = model.dateOf(index)
        return Region(date, if (date == null) model.yearOf(index) else null)
    }

    fun anchor(model: JournalModel, index: Int, withDescendants: Boolean): LineAnchor {
        val region = regionOf(model, index)
        val text = textAt(model, index)
        val same = candidates(model, region, text)
        return LineAnchor(
            index = index,
            region = region,
            withDescendants = withDescendants,
            block = blockAt(model, index, withDescendants),
            ordinal = same.indexOf(index),
            identicalCount = same.size,
        )
    }

    /** Re-finds the anchor on [fresh]: by text inside the same region, the same ordinal, and the same block. */
    fun find(fresh: JournalModel, anchor: LineAnchor): AnchorMatch {
        val same = candidates(fresh, anchor.region, anchor.block[0])
        if (same.isEmpty()) {
            val now = lineNow(fresh, anchor)
            return AnchorMatch.Missing(if (now != null) DiscardReason.TARGET_CHANGED else DiscardReason.TARGET_GONE, now)
        }
        if (same.size != anchor.identicalCount) {
            return AnchorMatch.Missing(DiscardReason.DUPLICATES_CHANGED, lineNow(fresh, anchor))
        }
        val found = same[anchor.ordinal]
        if (anchor.withDescendants) {
            val now = blockAt(fresh, found, withDescendants = true)
            if (now != anchor.block) return AnchorMatch.Missing(DiscardReason.BLOCK_CHANGED, now)
        }
        return AnchorMatch.Found(found)
    }

    /**
     * The fresh line at the action's original index when that index exists and lies in the same region (with its
     * descendants for multi-line actions), else null = "ya no existe" (RESEARCH A14, OQ7 stays open).
     */
    private fun lineNow(fresh: JournalModel, anchor: LineAnchor): List<String>? {
        if (anchor.index !in 0 until fresh.size) return null
        if (regionOf(fresh, anchor.index) != anchor.region) return null
        return blockAt(fresh, anchor.index, anchor.withDescendants)
    }

    private fun candidates(model: JournalModel, region: Region, text: String): List<Int> {
        val out = ArrayList<Int>()
        for (i in 0 until model.size) {
            if (textAt(model, i) == text && regionOf(model, i) == region) out.add(i)
        }
        return out
    }

    private fun blockAt(model: JournalModel, index: Int, withDescendants: Boolean): List<String> {
        val out = ArrayList<String>()
        out.add(textAt(model, index))
        if (withDescendants) {
            for (d in model.descendantsOf(index)) out.add(textAt(model, d))
        }
        return out
    }

    private fun textAt(model: JournalModel, index: Int): String = model.document.lines[index].text
}
