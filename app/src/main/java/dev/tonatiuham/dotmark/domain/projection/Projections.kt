package dev.tonatiuham.dotmark.domain.projection

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.core.model.findMigrationCopy
import java.time.LocalDate

/** Pure view projections over a [JournalModel] (spec 05); no Android, no I/O. */
object Projections {
    /**
     * Pendientes (spec 05 section 3.1): every `[ ]` and UNKNOWN task, every `[>]` original whose copy is still
     * `[ ]`, every MalformedEntry and, with [ListOptions.showNotes], each day's notes next to that day's visible
     * tasks; hierarchy per ADR-144. Entries without a date are never shown.
     */
    fun pendientes(model: JournalModel, options: ListOptions = ListOptions()): ProjectedList =
        buildList(model, ListScreen.PENDIENTES, options)

    /**
     * The recent-done block (ADR-048, ADR-145): the [count] first-level `[x]` tasks with the newest heading dates
     * (file order within a day), each followed by its done children. [count] <= 0 gives an empty list.
     */
    fun recentDone(model: JournalModel, count: Int): ProjectedList {
        if (count <= 0) return ProjectedList(model, emptyList())
        val roots = ArrayList<Int>()
        for (i in 0 until model.size) {
            val kind = model.kindAt(i)
            if (kind is LineKind.Task && kind.state == TaskState.DONE && model.isFirstLevel(i) && model.dateOf(i) != null) {
                roots += i
            }
        }
        val picked = newestFirst(model, roots).take(count)
        // The block is rendered in the same lazy list as Pendientes, where a done parent can already appear as a
        // context row; the prefix keeps the two key spaces disjoint.
        val factory = RowFactory(model, keyPrefix = "recent|")
        val rows = ArrayList<EntryRow>()
        fun emit(i: Int) {
            rows += factory.row(i, model.depthOf(i), isContext = false)
            for (c in model.childrenOf(i)) {
                val ck = model.kindAt(c)
                if (ck is LineKind.Task && ck.state == TaskState.DONE) emit(c)
            }
        }
        picked.forEach { emit(it) }
        return ProjectedList(model, rows)
    }

    /** Terminadas (spec 05 section 3.2): every `[x]` task, newest heading date first, hierarchy per ADR-144. */
    fun terminadas(model: JournalModel, options: ListOptions = ListOptions()): ProjectedList =
        buildList(model, ListScreen.TERMINADAS, options)

    /** Migradas (spec 05 section 3.3): every `[>]` task, with or without a copy. */
    fun migradas(model: JournalModel, options: ListOptions = ListOptions()): ProjectedList =
        buildList(model, ListScreen.MIGRADAS, options)

    /** Canceladas (spec 05 section 3.4): every `[-]` and `[/]` task. */
    fun canceladas(model: JournalModel, options: ListOptions = ListOptions()): ProjectedList =
        buildList(model, ListScreen.CANCELADAS, options)

    /**
     * Notas (spec 08 section 3): every dated note, first level and children, newest heading date first and file
     * order within a day. A child note is indented under its parent note; a note whose parent is a task is listed
     * at depth 0 because the task is not part of this list. No context rows, no day-notes setting.
     */
    fun notas(model: JournalModel): ProjectedList {
        val notes = ArrayList<Int>()
        for (i in 0 until model.size) {
            if (model.kindAt(i) is LineKind.Note && model.dateOf(i) != null) notes += i
        }
        val factory = RowFactory(model)
        val rows = newestFirst(model, notes).map { i -> factory.row(i, noteAncestors(model, i), isContext = false) }
        return ProjectedList(model, rows)
    }

    /**
     * The day view (D-01, spec 05): every valid Task and Note under the heading of [date], in file order as in the
     * `.md` (one day, so no newest-first), each followed by its children at depth + 1. A MalformedEntry is left out
     * (Q5, spec 03); no context rows. Notes are always shown: the "Mostrar notas en las listas" setting applies to
     * the five lists only (ADR-207 reading b), so there is no [ListOptions] parameter. Rows come from the same
     * [RowFactory] as the lists, so their keys match and the optimistic overrides apply.
     */
    fun day(model: JournalModel, date: LocalDate): ProjectedList {
        val factory = RowFactory(model)
        val rows = ArrayList<EntryRow>()
        fun emit(i: Int, depth: Int) {
            rows += factory.row(i, depth, isContext = false)
            for (c in model.childrenOf(i)) {
                if (model.kindAt(c) is LineKind.Entry) emit(c, depth + 1)
            }
        }
        for (i in 0 until model.size) {
            if (model.kindAt(i) is LineKind.Entry && model.isFirstLevel(i) && model.dateOf(i) == date) emit(i, 0)
        }
        return ProjectedList(model, rows)
    }

    /** Dispatches to the projection of [screen]; [options] only matters for the four task lists. */
    fun forScreen(screen: ListScreen, model: JournalModel, options: ListOptions = ListOptions()): ProjectedList =
        when (screen) {
            ListScreen.PENDIENTES -> pendientes(model, options)
            ListScreen.TERMINADAS -> terminadas(model, options)
            ListScreen.MIGRADAS -> migradas(model, options)
            ListScreen.CANCELADAS -> canceladas(model, options)
            ListScreen.NOTAS -> notas(model)
        }

    private fun noteAncestors(model: JournalModel, i: Int): Int {
        var depth = 0
        var p = model.parentOf(i)
        while (p != null) {
            if (model.kindAt(p) is LineKind.Note) depth++
            p = model.parentOf(p)
        }
        return depth
    }

    /**
     * One pass over the model for which lines qualify, a reverse pass that pulls the ancestors of every qualifying
     * task (ADR-144 context rows), then a block per first-level root, newest date first and file order within a
     * day. `findMigrationCopy` runs once per `[>]` task and only for Pendientes.
     */
    private fun buildList(model: JournalModel, screen: ListScreen, options: ListOptions): ProjectedList {
        val size = model.size
        val qualifies = BooleanArray(size)
        val visibleDays = HashSet<LocalDate>()
        for (i in 0 until size) {
            val date = model.dateOf(i) ?: continue
            val q = qualifiesFor(model, screen, i)
            qualifies[i] = q
            if (q && model.kindAt(i) is LineKind.Task) visibleDays += date
        }
        // A qualifying entry needs its whole ancestor chain; parents have a smaller index than their children.
        val needed = BooleanArray(size)
        for (i in size - 1 downTo 0) {
            if (qualifies[i]) needed[i] = true
            if (needed[i]) model.parentOf(i)?.let { needed[it] = true }
        }
        val roots = ArrayList<Int>()
        for (i in 0 until size) {
            val date = model.dateOf(i) ?: continue
            val show = when (model.kindAt(i)) {
                is LineKind.Task -> model.isFirstLevel(i) && needed[i]
                is LineKind.Note -> model.isFirstLevel(i) && (needed[i] || (options.showNotes && date in visibleDays))
                is LineKind.MalformedEntry -> qualifies[i]
                else -> false
            }
            if (show) roots += i
        }
        val factory = RowFactory(model)
        val rows = ArrayList<EntryRow>()
        fun emit(i: Int, depth: Int, context: Boolean) {
            rows += factory.row(i, depth, context)
            for (c in model.childrenOf(i)) {
                // Child notes of a shown entry are always shown; child tasks only when they (or a descendant) qualify.
                if (model.kindAt(c) is LineKind.Note) {
                    emit(c, depth + 1, context = false)
                } else if (needed[c]) {
                    emit(c, depth + 1, context = !qualifies[c])
                }
            }
        }
        for (r in newestFirst(model, roots)) {
            val context = when (model.kindAt(r)) {
                is LineKind.Task -> !qualifies[r]
                is LineKind.Note -> !(options.showNotes && model.dateOf(r)!! in visibleDays)
                else -> false
            }
            emit(r, depth = 0, context = context)
        }
        return ProjectedList(model, rows)
    }

    private fun qualifiesFor(model: JournalModel, screen: ListScreen, i: Int): Boolean {
        val kind = model.kindAt(i)
        return when (screen) {
            ListScreen.PENDIENTES -> when (kind) {
                is LineKind.Task -> when (kind.state) {
                    TaskState.PENDING, TaskState.UNKNOWN -> true
                    TaskState.MIGRATED -> copyIsPending(model, i)
                    TaskState.DONE, TaskState.CANCELLED -> false
                }
                is LineKind.MalformedEntry -> true
                else -> false
            }
            ListScreen.TERMINADAS -> kind is LineKind.Task && kind.state == TaskState.DONE
            ListScreen.MIGRADAS -> kind is LineKind.Task && kind.state == TaskState.MIGRATED
            ListScreen.CANCELADAS -> kind is LineKind.Task && kind.state == TaskState.CANCELLED
            ListScreen.NOTAS -> kind is LineKind.Note
        }
    }

    private fun copyIsPending(model: JournalModel, i: Int): Boolean {
        val copy = model.findMigrationCopy(i) ?: return false
        return (model.kindAt(copy) as? LineKind.Task)?.state == TaskState.PENDING
    }

    /** [indices] ordered by heading date descending, then line index ascending. */
    private fun newestFirst(model: JournalModel, indices: List<Int>): List<Int> =
        indices.sortedWith(compareByDescending<Int> { model.dateOf(it)!! }.thenBy { it })

    /**
     * Builds rows and their keys: `epochDay|depth|rawText|occurrence`, never the bare line index. Internal so the
     * ritual queue builds its card rows with the same key scheme.
     */
    internal class RowFactory(private val model: JournalModel, private val keyPrefix: String = "") {
        private val seen = HashMap<String, Int>()

        fun row(i: Int, depth: Int, isContext: Boolean): EntryRow {
            val date = model.dateOf(i)!!
            val kind = model.kindAt(i)
            val entry: LineKind.Entry = when (kind) {
                is LineKind.Entry -> kind
                is LineKind.MalformedEntry -> kind.inner
                else -> error("line $i is not an entry")
            }
            val base = "$keyPrefix${date.toEpochDay()}|$depth|${entry.rawText}"
            val occurrence = seen.merge(base, 1, Int::plus)!! - 1
            return EntryRow(
                key = "$base|$occurrence",
                index = i,
                depth = depth,
                kind = when (kind) {
                    is LineKind.Task -> RowKind.Task(kind.state)
                    is LineKind.MalformedEntry -> RowKind.Malformed
                    else -> RowKind.Note
                },
                text = entry.text,
                tags = model.effectiveTagsOf(i),
                date = date,
                isContext = isContext,
                firstLevel = model.isFirstLevel(i),
            )
        }
    }
}
