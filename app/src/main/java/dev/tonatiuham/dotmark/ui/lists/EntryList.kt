package dev.tonatiuham.dotmark.ui.lists

import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.projection.ProjectedList
import dev.tonatiuham.dotmark.domain.projection.RowKind
import dev.tonatiuham.dotmark.ui.components.NoteRow
import dev.tonatiuham.dotmark.ui.components.ShowAllButton
import dev.tonatiuham.dotmark.ui.components.TaskRow
import dev.tonatiuham.dotmark.ui.motion.Springs
import dev.tonatiuham.dotmark.ui.motion.motionSpring
import java.time.LocalDate

/** Key of the "Ver todas" item; row keys start with a day number, so it never collides with one. */
private const val SHOW_ALL_KEY = "recent-show-all"

/** Key of the empty-state item. */
private const val EMPTY_KEY = "empty-state"

/**
 * One list item per row of [list], keyed by [EntryRow.key] so a write animates as an insert, a delete or a move
 * (`animateItem` with `spring.bouncy`, honouring reduce motion). A note renders as [NoteRow], every other entry as
 * [TaskRow]. The swipe of the task rows is attached in plan 04-13.
 */
fun LazyListScope.entryRows(
    list: ProjectedList,
    dateLabel: (LocalDate) -> String,
    tagColor: (String) -> Color,
    onCircleTap: (EntryRow) -> Unit,
    onBodyClick: (EntryRow) -> Unit,
) {
    items(list.rows, key = { it.key }) { row ->
        EntryItem(row, dateLabel, tagColor, onCircleTap, onBodyClick)
    }
}

/**
 * The recent-done block of Pendientes (spec 05 section 3.1): the rows of [list] (the done tasks of
 * `Projections.recentDone`) followed by "Ver todas". An empty [list] emits nothing, so neither the block nor the button
 * shows with N = 0 or without done tasks.
 */
fun LazyListScope.recentDoneBlock(
    list: ProjectedList,
    dateLabel: (LocalDate) -> String,
    tagColor: (String) -> Color,
    onCircleTap: (EntryRow) -> Unit,
    onBodyClick: (EntryRow) -> Unit,
    onShowAll: () -> Unit,
) {
    if (list.rows.isEmpty()) return
    entryRows(list, dateLabel, tagColor, onCircleTap, onBodyClick)
    item(key = SHOW_ALL_KEY) { ShowAllButton(onClick = onShowAll) }
}

/** The empty state as a list item, so the "+" and a recent-done block stay in the same scrolling layout. */
fun LazyListScope.emptyStateItem(screen: ListScreen) {
    item(key = EMPTY_KEY) { EmptyState(screen) }
}

@Composable
private fun LazyItemScope.EntryItem(
    row: EntryRow,
    dateLabel: (LocalDate) -> String,
    tagColor: (String) -> Color,
    onCircleTap: (EntryRow) -> Unit,
    onBodyClick: (EntryRow) -> Unit,
) {
    val modifier = Modifier.animateItem(placementSpec = motionSpring<IntOffset>(Springs.bouncy))
    val label = dateLabel(row.date)
    if (row.kind is RowKind.Note) {
        NoteRow(
            row = row,
            dateLabel = label,
            tagColor = tagColor,
            onBodyClick = { onBodyClick(row) },
            modifier = modifier,
        )
    } else {
        TaskRow(
            row = row,
            dateLabel = label,
            tagColor = tagColor,
            onCircleTap = { onCircleTap(row) },
            onBodyClick = { onBodyClick(row) },
            onFix = { onBodyClick(row) },
            modifier = modifier,
        )
    }
}
