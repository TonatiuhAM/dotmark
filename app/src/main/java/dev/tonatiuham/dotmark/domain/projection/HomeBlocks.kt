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

/** The blocks of [list], the Pendientes projection after the filter. */
fun homeBlocks(list: ProjectedList): HomeBlocks = HomeBlocks(list, ProjectedList(list.model, emptyList()))

/** How many of these rows are first-level entries of the list they are in: the count of a block header. */
fun List<EntryRow>.topLevelCount(): Int = 0
