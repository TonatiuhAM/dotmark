package dev.tonatiuham.dotmark.domain.projection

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
 * The blocks of [list], the Pendientes projection after the filter: every first-level note, with the rows under it, goes to
 * the notes block; every other row stays in the pending block. Nothing is added, dropped or reordered: the notes are the
 * ones the projection shows (ADR-053, ADR-155), newest day first and in file order within a day, and a note child of a task
 * is under its task, so it stays in the pending block.
 */
fun homeBlocks(list: ProjectedList): HomeBlocks {
    val pending = ArrayList<EntryRow>(list.rows.size)
    val notes = ArrayList<EntryRow>()
    var inNote = false
    for (row in list.rows) {
        if (row.depth == 0) inNote = row.kind == RowKind.Note
        if (inNote) notes += row else pending += row
    }
    return HomeBlocks(ProjectedList(list.model, pending), ProjectedList(list.model, notes))
}

/** How many of these rows are first-level entries of the list they are in: the count of a block header. */
fun List<EntryRow>.topLevelCount(): Int = count { it.depth == 0 }
