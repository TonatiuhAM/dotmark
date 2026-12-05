package dev.tonatiuham.dotmark.domain.ritual

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.domain.projection.Projections
import java.time.LocalDate

/**
 * One card of the migration ritual (spec 10 section 3). [index] is a line index into [model]; [key] is stable
 * across writes like every [EntryRow.key]. [children] are all the child entries of the task, each with its own
 * state and read-only (ADR-150); they are not cards of their own.
 */
data class RitualCard(
    val model: JournalModel,
    val index: Int,
    val key: String,
    val text: String,
    val tags: List<String>,
    val date: LocalDate,
    val children: List<EntryRow>,
)

/**
 * The ritual queue (spec 10 section 3, ADR-059): every first-level `[ ]` task, and every first-level UNKNOWN task
 * (ADR-152), whose heading date is strictly before [today], newest date first and file order within a day.
 * Dates are the `LocalDate` of `model.dateOf`, never heading text. Always recomputed from [model] and never
 * stored, so leaving midway keeps the decisions in the file and the next call rebuilds the rest (ADR-093, ADR-149).
 */
fun ritualQueue(model: JournalModel, today: LocalDate): List<RitualCard> {
    val picked = ArrayList<Int>()
    for (i in 0 until model.size) {
        val kind = model.kindAt(i)
        if (kind !is LineKind.Task || !model.isFirstLevel(i)) continue
        if (kind.state != TaskState.PENDING && kind.state != TaskState.UNKNOWN) continue
        val date = model.dateOf(i) ?: continue
        if (date.isBefore(today)) picked += i
    }
    picked.sortWith(compareByDescending<Int> { model.dateOf(it)!! }.thenBy { it })

    // One factory for the whole queue keeps every card and child key unique among identical lines.
    val factory = Projections.RowFactory(model, keyPrefix = "ritual|")
    return picked.map { i ->
        val row = factory.row(i, depth = 0, isContext = false)
        val children = model.childrenOf(i).map { c -> factory.row(c, model.depthOf(c), isContext = false) }
        RitualCard(model, i, row.key, row.text, row.tags, row.date, children)
    }
}
