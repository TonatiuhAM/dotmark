package dev.tonatiuham.dotmark.ui

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.projection.ProjectedList
import dev.tonatiuham.dotmark.domain.projection.RowKind

/**
 * The optimistic state of one row while its write is in flight (spec 06 section 6): the row shows [kind] at once. It
 * is bound to the [model] the row was projected from and applies only to a projection of that same model instance, so
 * once the write publishes a new model the projection of that model replaces the override without a flicker back to
 * the old state. A class, not a data class: equality is identity, so comparing maps of overrides never walks a model.
 */
class RowOverride(val kind: RowKind, internal val model: JournalModel)

/**
 * Applies [overrides] to [list]. A row whose override [stays] on this list shows the overridden kind; a row whose
 * overridden kind no longer belongs on the list leaves it at once together with the rows nested under it (a done
 * parent takes its pending children with it, ADR-089). Context rows never leave (a descendant still needs them).
 * Overrides built from another model are ignored.
 */
internal fun applyOverrides(
    list: ProjectedList,
    overrides: Map<String, RowOverride>,
    stays: (RowKind) -> Boolean,
): ProjectedList {
    if (overrides.isEmpty()) return list
    if (overrides.values.none { it.model === list.model }) return list
    val rows = ArrayList<EntryRow>(list.rows.size)
    var skipBelowDepth = -1
    for (row in list.rows) {
        if (skipBelowDepth >= 0) {
            if (row.depth > skipBelowDepth) continue
            skipBelowDepth = -1
        }
        val override = overrides[row.key]?.takeIf { it.model === list.model }
        when {
            override == null -> rows += row
            !row.isContext && !stays(override.kind) -> skipBelowDepth = row.depth
            else -> rows += row.copy(kind = override.kind)
        }
    }
    return ProjectedList(list.model, rows)
}

/**
 * Which row kinds belong on the view [key]: the qualifying rule of each list (spec 05, ADR-155c); the day view lists every
 * state, so no kind ever leaves it (D-01).
 */
internal fun staysOn(key: ViewKey): (RowKind) -> Boolean = when (key) {
    is ViewKey.OfList -> staysOnList(key.screen)
    ViewKey.OfDay -> { _ -> true }
}

private fun staysOnList(screen: ListScreen): (RowKind) -> Boolean = when (screen) {
    // A migrated task is never in Pendientes (ADR-264 D-06): on a right swipe the original leaves at once, with no row in
    // the migrated state in between, and the pending copy shows when the write ends.
    ListScreen.PENDIENTES -> { kind ->
        !(kind is RowKind.Task && (kind.state == TaskState.DONE || kind.state == TaskState.CANCELLED || kind.state == TaskState.MIGRATED))
    }
    ListScreen.TERMINADAS -> { kind -> kind == RowKind.Task(TaskState.DONE) }
    ListScreen.MIGRADAS -> { kind -> kind == RowKind.Task(TaskState.MIGRATED) }
    ListScreen.CANCELADAS -> { kind -> kind == RowKind.Task(TaskState.CANCELLED) }
    ListScreen.NOTAS -> { _ -> true }
}

/** The recent-done block of Pendientes only holds done tasks. */
internal val staysInRecentDone: (RowKind) -> Boolean = { kind -> kind == RowKind.Task(TaskState.DONE) }
