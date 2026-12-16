package dev.tonatiuham.dotmark.domain.projection

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.TaskState
import java.time.LocalDate

/** Pure view projections over a [JournalModel] (spec 05); no Android, no I/O. */
object Projections {
    /**
     * Pendientes (spec 05 section 3.1, ADR-264 D-01, D-02, D-06, D-08): every `[ ]` and UNKNOWN task of every day, every
     * MalformedEntry and, with [ListOptions.showNotes] ("Notas de hoy"), the first-level notes of [ListOptions.today]
     * in file order, also when today has no task. A migrated `[>]` task never qualifies: the task is there once, as its
     * pending copy, and the original is listed only in Migradas; as the ancestor of a pending task it is a context row.
     * A first-level note of another day is there only as the context of a pending task under it (R-7). A note that
     * hangs from a shown entry stays under it; hierarchy per ADR-144. Entries without a date are never shown.
     */
    fun pendientes(model: JournalModel, options: ListOptions): ProjectedList =
        buildList(model, ListScreen.PENDIENTES, notesOf = options.today.takeIf { options.showNotes })

    /**
     * The recent-done block (ADR-048, ADR-145): the [count] first-level `[x]` tasks with the newest heading dates
     * (file order within a day), each followed by its done children. [count] <= 0 gives an empty list. With [days] only the
     * roots whose heading date is in it are looked at, and then the newest [count] of those are taken (ADR-264 D-19): the
     * block holds what was done on the chosen days, not what is left of the newest ones. The tag filter, if any, comes after.
     * The block stays a flat list with the date under each task (D-09).
     */
    fun recentDone(model: JournalModel, count: Int, days: ClosedRange<LocalDate>? = null): ProjectedList {
        if (count <= 0) return ProjectedList(model, emptyList())
        val roots = ArrayList<Int>()
        for (i in 0 until model.size) {
            val kind = model.kindAt(i)
            if (kind is LineKind.Task && kind.state == TaskState.DONE && model.isFirstLevel(i)) {
                val date = model.dateOf(i) ?: continue
                if (days == null || date in days) roots += i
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

    /**
     * Terminadas (spec 05 section 3.2, ADR-264 D-07): every `[x]` task, newest heading date first, hierarchy per ADR-144.
     * Only tasks: the notes that hang from a listed task and, as context, the note above it; no loose note, whatever its
     * day and whatever the "Notas de hoy" setting says (D-08).
     */
    fun terminadas(model: JournalModel): ProjectedList = buildList(model, ListScreen.TERMINADAS, notesOf = null)

    /** Migradas (spec 05 section 3.3, ADR-264 D-07): every `[>]` task, with or without a copy, as Terminadas holds tasks only. */
    fun migradas(model: JournalModel): ProjectedList = buildList(model, ListScreen.MIGRADAS, notesOf = null)

    /** Canceladas (spec 05 section 3.4, ADR-264 D-07): every `[-]` and `[/]` task, as Terminadas holds tasks only. */
    fun canceladas(model: JournalModel): ProjectedList = buildList(model, ListScreen.CANCELADAS, notesOf = null)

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
     * (Q5, spec 03); no context rows. Notes are always shown: the "Mostrar las notas de hoy en Pendientes" setting
     * (ADR-264 D-08) only turns today's first-level notes of Pendientes on or off (ADR-207 reading b), so there is no
     * [ListOptions] parameter. Rows come from the same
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

    /** Dispatches to the projection of [screen]; [options] only matters for Pendientes (D-08). */
    fun forScreen(screen: ListScreen, model: JournalModel, options: ListOptions): ProjectedList =
        when (screen) {
            ListScreen.PENDIENTES -> pendientes(model, options)
            ListScreen.TERMINADAS -> terminadas(model)
            ListScreen.MIGRADAS -> migradas(model)
            ListScreen.CANCELADAS -> canceladas(model)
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
     * day. [notesOf] is the one day whose first-level notes are roots of their own (Pendientes with the setting on, D-01);
     * null for every other list, where a first-level note is a root only as the context of a listed task.
     */
    private fun buildList(model: JournalModel, screen: ListScreen, notesOf: LocalDate?): ProjectedList {
        val size = model.size
        val qualifies = BooleanArray(size)
        for (i in 0 until size) {
            if (model.dateOf(i) == null) continue
            qualifies[i] = qualifiesFor(model, screen, i)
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
                is LineKind.Note -> model.isFirstLevel(i) && (needed[i] || date == notesOf)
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
                is LineKind.Note -> model.dateOf(r) != notesOf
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
                    // D-06: the pending copy is the one listed; the original is only in Migradas.
                    TaskState.MIGRATED, TaskState.DONE, TaskState.CANCELLED -> false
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
