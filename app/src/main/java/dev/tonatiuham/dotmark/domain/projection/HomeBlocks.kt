package dev.tonatiuham.dotmark.domain.projection

import dev.tonatiuham.dotmark.core.model.TaskState

/**
 * Pendientes split into the blocks of the home (spec 05 section 3.1.1, ADR-248): [pending] and [notes], each in the order of
 * the projection it comes from. The recent-done block is `Projections.recentDone`, apart.
 */
class HomeBlocks(val pending: ProjectedList, val notes: ProjectedList) {
    /** The count of the Pendientes header: its visible first-level entries. */
    val pendingCount: Int get() = pending.rows.topLevelCount()

    /** The count of the Notas header: its visible first-level notes. */
    val notesCount: Int get() = notes.rows.topLevelCount()
}

/**
 * The blocks of [list], the Pendientes projection after the filter: every first-level note with nothing pending or unknown
 * under it, with the rows under it, goes to the notes block; every other row stays in the pending block. A first-level note
 * with a pending or unknown-state task anywhere under it stays in the pending block with all it has under it, whatever its
 * day, since what is pending is always seen in Pendientes (ADR-249 (b), ADR-264 R-7); so the notes block only holds the notes
 * of today (D-01). Nothing is added, dropped or reordered: the notes are the ones the projection shows, in file order, and a
 * note child of a task is under its task, so it stays in the pending block.
 */
fun homeBlocks(list: ProjectedList): HomeBlocks {
    val pending = ArrayList<EntryRow>(list.rows.size)
    val notes = ArrayList<EntryRow>()
    var start = 0
    while (start < list.rows.size) {
        // One first-level entry and the rows under it, up to the next first-level row.
        var end = start + 1
        while (end < list.rows.size && list.rows[end].depth != 0) end++
        val group = list.rows.subList(start, end)
        val toNotes = group.first().kind == RowKind.Note && group.none { it.kind == RowKind.Task(TaskState.PENDING) || it.kind == RowKind.Task(TaskState.UNKNOWN) }
        if (toNotes) notes += group else pending += group
        start = end
    }
    return HomeBlocks(ProjectedList(list.model, pending), ProjectedList(list.model, notes))
}

/** How many of these rows are first-level entries of the list they are in: the count of a block header. */
fun List<EntryRow>.topLevelCount(): Int = count { it.depth == 0 }
