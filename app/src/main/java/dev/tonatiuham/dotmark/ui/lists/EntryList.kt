package dev.tonatiuham.dotmark.ui.lists

import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.projection.ProjectedList
import dev.tonatiuham.dotmark.domain.projection.RowKind
import dev.tonatiuham.dotmark.domain.tags.TagSection
import dev.tonatiuham.dotmark.ui.components.NoteRow
import dev.tonatiuham.dotmark.ui.components.SectionHeader
import dev.tonatiuham.dotmark.ui.components.ShowAllButton
import dev.tonatiuham.dotmark.ui.components.SwipeAction
import dev.tonatiuham.dotmark.ui.components.SwipeRow
import dev.tonatiuham.dotmark.ui.components.TaskRow
import dev.tonatiuham.dotmark.ui.morph.LocalMorphHost
import dev.tonatiuham.dotmark.ui.morph.MorphEnd
import dev.tonatiuham.dotmark.ui.morph.morphSource
import dev.tonatiuham.dotmark.ui.motion.Springs
import dev.tonatiuham.dotmark.ui.motion.motionSpring
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing
import java.time.LocalDate

/** Key of the "Ver todas" item; row keys start with a day number, so it never collides with one. */
private const val SHOW_ALL_KEY = "recent-show-all"

/** Key of the empty-state item. */
private const val EMPTY_KEY = "empty-state"

/** Test tags of the headers of the home blocks (spec 05 section 3.1.1, ADR-248). */
internal const val HOME_PENDING_HEADER_TAG = "homeBlock|pending"
internal const val HOME_NOTES_HEADER_TAG = "homeBlock|notes"
internal const val HOME_DONE_HEADER_TAG = "homeBlock|done"

/** The small gap between two cards of a list, each a first-level entry with its children (ADR-248). */
internal val RowCardGap = Spacing.xs

/**
 * One list item per row of [list], keyed by [EntryRow.key] so a write animates as an insert, a delete or a move
 * (`animateItem` with `spring.bouncy`, honouring reduce motion). A note renders as [NoteRow], every other entry as
 * [TaskRow]; task rows are wrapped in a `SwipeRow` (D-06) that calls [onSwipe]. Every row takes [inset], the controls
 * inset of the one-pane list (spec 17 §3.6), inside its background and its swipe. With [opens] the card of the row tapped
 * becomes its edit panel (spec 18 §3.3); a list that is leaving the screen does not.
 */
fun LazyListScope.entryRows(
    list: ProjectedList,
    dateLabel: (LocalDate) -> String,
    tagColor: (String) -> Color,
    onCircleTap: (EntryRow) -> Unit,
    onSwipe: (EntryRow, SwipeAction) -> Unit,
    onBodyClick: (EntryRow) -> Unit,
    inset: ListInset = ListInset.None,
    opens: Boolean = true,
) {
    items(list.rows, key = { it.key }) { row ->
        EntryItem(row, dateLabel, tagColor, onCircleTap, onSwipe, onBodyClick, inset, opens)
    }
}

/** Key prefix of the section header items; row keys start with a day number or a tag name plus `/`, so it never collides. */
private const val HEADER_KEY_PREFIX = "header|"

/** Key of the header of the "sin tag" section; a tag name is uppercase letters, digits and `_`, never this. */
private const val NO_TAG_KEY = "none"

/** Key of the empty-by-filter item. */
private const val FILTER_EMPTY_KEY = "filter-empty-state"

/**
 * The group-by-tag mode (spec 09 section 3.4): for each of [sections], in order, a [SectionHeader] (the tag in its own
 * color, or "sin tag" in `textSecondary`) followed by the rows of the section, keyed by the section-prefixed keys of
 * `groupByTag` so an entry that is in several sections is one distinct item in each. The callbacks receive the row
 * with the key it has in the projection (the section prefix removed), because the optimistic overrides of a gesture
 * are looked up by that key. Every header and every row take [inset] (spec 17 §3.6).
 */
fun LazyListScope.groupedRows(
    sections: List<TagSection>,
    dateLabel: (LocalDate) -> String,
    tagColor: (String) -> Color,
    onCircleTap: (EntryRow) -> Unit,
    onSwipe: (EntryRow, SwipeAction) -> Unit,
    onBodyClick: (EntryRow) -> Unit,
    inset: ListInset = ListInset.None,
    opens: Boolean = true,
) {
    for (section in sections) {
        item(key = HEADER_KEY_PREFIX + (section.tag ?: NO_TAG_KEY), contentType = "section-header") {
            SectionHeader(
                tag = section.tag,
                color = section.tag?.let(tagColor) ?: LocalDotmarkColors.current.textSecondary,
                modifier = Modifier.animateItem(placementSpec = motionSpring<IntOffset>(Springs.bouncy)).listInset(inset),
            )
        }
        items(section.rows, key = { it.key }) { row ->
            EntryItem(
                row = row,
                dateLabel = dateLabel,
                tagColor = tagColor,
                onCircleTap = { onCircleTap(it.withoutSection()) },
                onSwipe = { target, action -> onSwipe(target.withoutSection(), action) },
                onBodyClick = { onBodyClick(it.withoutSection()) },
                inset = inset,
                opens = opens,
            )
        }
    }
}

/** The row with the key it has in the projection: `groupByTag` prefixes it with `SECTION/`, and a section has no `/`. */
private fun EntryRow.withoutSection(): EntryRow = copy(key = key.substringAfter('/'))

/** Whether the list item with the key [item] is that of [row], by itself or in one of the sections of [groupedRows]. */
internal fun isItemOf(item: String, row: EntryRow): Boolean = item == row.key || item.substringAfter('/') == row.key

/**
 * The recent-done block of Pendientes (spec 05 section 3.1): the rows of [list] (the done tasks of
 * `Projections.recentDone`) followed by "Ver todas". An empty [list] emits nothing, so neither the block nor the button
 * shows with N = 0 or without done tasks. Every row and "Ver todas" take [inset] (spec 17 §3.6).
 */
fun LazyListScope.recentDoneBlock(
    list: ProjectedList,
    dateLabel: (LocalDate) -> String,
    tagColor: (String) -> Color,
    onCircleTap: (EntryRow) -> Unit,
    onSwipe: (EntryRow, SwipeAction) -> Unit,
    onBodyClick: (EntryRow) -> Unit,
    onShowAll: () -> Unit,
    inset: ListInset = ListInset.None,
    opens: Boolean = true,
) {
    if (list.rows.isEmpty()) return
    entryRows(list, dateLabel, tagColor, onCircleTap, onSwipe, onBodyClick, inset, opens)
    item(key = SHOW_ALL_KEY) { ShowAllButton(onClick = onShowAll, modifier = Modifier.listInset(inset)) }
}

/**
 * The empty state as a list item, so the "+" and a recent-done block stay in the same scrolling layout; it takes [inset]
 * (spec 17 §3.6).
 */
fun LazyListScope.emptyStateItem(screen: ListScreen, inset: ListInset = ListInset.None) {
    item(key = EMPTY_KEY) { EmptyState(screen, modifier = Modifier.listInset(inset)) }
}

/**
 * The empty-by-filter state as a list item; the chip row above it stays so the filter can also be edited. It takes [inset]
 * (spec 17 §3.6).
 */
fun LazyListScope.filterEmptyStateItem(onClear: () -> Unit, inset: ListInset = ListInset.None) {
    item(key = FILTER_EMPTY_KEY) { FilterEmptyState(onClear, modifier = Modifier.listInset(inset)) }
}

@Composable
private fun LazyItemScope.EntryItem(
    row: EntryRow,
    dateLabel: (LocalDate) -> String,
    tagColor: (String) -> Color,
    onCircleTap: (EntryRow) -> Unit,
    onSwipe: (EntryRow, SwipeAction) -> Unit,
    onBodyClick: (EntryRow) -> Unit,
    inset: ListInset,
    opens: Boolean,
) {
    val modifier = Modifier.animateItem(placementSpec = motionSpring<IntOffset>(Springs.bouncy))
    val label = dateLabel(row.date)
    val host = LocalMorphHost.current
    // Only the card that was tapped shares anything with its panel: every other row has nothing more to lay out or draw, and
    // is not composed again when the card changes (review IN-02).
    val tapped = remember(host, row.key, opens) { derivedStateOf { host?.card?.takeIf { opens && it.item == row.key } } }
    val card = tapped.value
    val source = if (card != null) Modifier.morphSource(card.key, radius = Radii.row, fades = true) else Modifier
    val morph = card?.let { MorphEnd(it.key, inSurface = false) }
    val open = {
        if (opens) host?.openFromCard(row.key)
        onBodyClick(row)
    }
    if (row.kind is RowKind.Note) {
        NoteRow(
            row = row,
            dateLabel = label,
            tagColor = tagColor,
            onBodyClick = open,
            modifier = modifier.then(source),
            inset = inset,
            morph = morph,
        )
    } else if (row.kind is RowKind.Task) {
        // Only task rows swipe (D-06): context rows too, by their own state. Notes and malformed entries never do.
        SwipeRow(kind = row.kind, onSwipe = { onSwipe(row, it) }, modifier = modifier) {
            TaskRow(
                row = row,
                dateLabel = label,
                tagColor = tagColor,
                onCircleTap = { onCircleTap(row) },
                onBodyClick = open,
                onFix = open,
                modifier = source,
                inset = inset,
                morph = morph,
            )
        }
    } else {
        TaskRow(
            row = row,
            dateLabel = label,
            tagColor = tagColor,
            onCircleTap = { onCircleTap(row) },
            onBodyClick = open,
            onFix = open,
            modifier = modifier.then(source),
            inset = inset,
            morph = morph,
        )
    }
}
