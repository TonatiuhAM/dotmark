package dev.tonatiuham.dotmark.domain.projection

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.TaskState
import java.time.LocalDate

/** Pure view projections over a [JournalModel] (spec 05); no Android, no I/O. */
object Projections {
    /**
     * Every Task with state PENDING or UNKNOWN that has an original date, newest date first and file order within
     * a day. Tracer rule set; the full spec 05 rules extend this function in a later plan.
     */
    fun pendientes(model: JournalModel, options: ListOptions = ListOptions()): ProjectedList {
        val picked = ArrayList<Pair<LocalDate, Int>>()
        for (i in 0 until model.size) {
            val kind = model.kindAt(i)
            if (kind !is LineKind.Task) continue
            if (kind.state != TaskState.PENDING && kind.state != TaskState.UNKNOWN) continue
            val date = model.dateOf(i) ?: continue
            picked += date to i
        }
        picked.sortWith(compareByDescending<Pair<LocalDate, Int>> { it.first }.thenBy { it.second })
        val seen = HashMap<String, Int>()
        val rows = picked.map { (date, i) ->
            val kind = model.kindAt(i) as LineKind.Task
            val depth = model.depthOf(i)
            val base = "${date.toEpochDay()}|$depth|${kind.rawText}"
            val occurrence = seen.merge(base, 1, Int::plus)!! - 1
            EntryRow(
                key = "$base|$occurrence",
                index = i,
                depth = depth,
                kind = RowKind.Task(kind.state),
                text = kind.text,
                tags = model.effectiveTagsOf(i),
                date = date,
                isContext = false,
                firstLevel = model.isFirstLevel(i),
            )
        }
        return ProjectedList(model, rows)
    }

    /** RED skeleton: replaced by the real block in the GREEN commit. */
    fun recentDone(model: JournalModel, count: Int): ProjectedList = ProjectedList(model, emptyList())
}
