package dev.tonatiuham.dotmark.ui.lists

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.ui.components.longPressOptions
import dev.tonatiuham.dotmark.ui.morph.MorphKey
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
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
import dev.tonatiuham.dotmark.domain.projection.topLevelCount
import dev.tonatiuham.dotmark.ui.components.CardPart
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
 * becomes its edit panel (spec 18 §3.3); a list that is leaving the screen does not. With [onLongPress], holding the card of
 * a pending or unknown task opens its menu (spec 06 §3.4.4).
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
    onLongPress: ((EntryRow) -> Unit)? = null,
) {
    val parts = cardParts(list.rows)
    itemsIndexed(list.rows, key = { _, row -> row.key }) { at, row ->
        EntryItem(row, dateLabel, tagColor, onCircleTap, onSwipe, onBodyClick, inset, opens, parts[at], gapAbove = at > 0, onLongPress = onLongPress)
    }
}

/**
 * The part each of [rows] is of its card (ADR-248): a first-level row starts a card, and the card ends before the next one.
 * A list's rows come each first-level entry followed by the rows under it, so depth 0 is where a card starts.
 */
internal fun cardParts(rows: List<EntryRow>): List<CardPart> =
    rows.indices.map { at ->
        CardPart(first = at == 0 || rows[at].depth == 0, last = at == rows.lastIndex || rows[at + 1].depth == 0)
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
    onLongPress: ((EntryRow) -> Unit)? = null,
) {
    for (section in sections) {
        item(key = HEADER_KEY_PREFIX + (section.tag ?: NO_TAG_KEY), contentType = "section-header") {
            SectionHeader(
                tag = section.tag,
                color = section.tag?.let(tagColor) ?: LocalDotmarkColors.current.textSecondary,
                modifier = Modifier.animateItem(placementSpec = motionSpring<IntOffset>(Springs.bouncy)).listInset(inset),
            )
        }
        val parts = cardParts(section.rows)
        itemsIndexed(section.rows, key = { _, row -> row.key }) { at, row ->
            EntryItem(
                row = row,
                dateLabel = dateLabel,
                tagColor = tagColor,
                onCircleTap = { onCircleTap(it.withoutSection()) },
                onSwipe = { target, action -> onSwipe(target.withoutSection(), action) },
                onBodyClick = { onBodyClick(it.withoutSection()) },
                inset = inset,
                opens = opens,
                part = parts[at],
                gapAbove = at > 0,
                onLongPress = onLongPress?.let { hold -> { hold(it.withoutSection()) } },
            )
        }
    }
}

/** The row with the key it has in the projection: `groupByTag` prefixes it with `SECTION/`, and a section has no `/`. */
private fun EntryRow.withoutSection(): EntryRow = copy(key = key.substringAfter('/'))

/** Whether the list item with the key [item] is that of [row], by itself or in one of the sections of [groupedRows]. */
internal fun isItemOf(item: String, row: EntryRow): Boolean = item == row.key || item.substringAfter('/') == row.key

/**
 * The recent-done block of Pendientes (spec 05 section 3.1): its header when it has a [limit] (the blocks of the home, spec 05
 * section 3.1.1; null in the group-by-tag mode, which has no blocks), the rows of [list] (the done tasks of
 * `Projections.recentDone`) and "Ver todas". An empty [list] emits nothing, so neither the block nor the button shows with
 * N = 0 or without done tasks. The header, every row and "Ver todas" take [inset] (spec 17 §3.6).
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
    limit: Int? = null,
    onLongPress: ((EntryRow) -> Unit)? = null,
) {
    if (list.rows.isEmpty()) return
    if (limit != null) recentDoneHeader(list.rows.topLevelCount(), inset)
    entryRows(list, dateLabel, tagColor, onCircleTap, onSwipe, onBodyClick, inset, opens, onLongPress)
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
internal fun LazyItemScope.EntryItem(
    row: EntryRow,
    dateLabel: (LocalDate) -> String,
    tagColor: (String) -> Color,
    onCircleTap: (EntryRow) -> Unit,
    onSwipe: (EntryRow, SwipeAction) -> Unit,
    onBodyClick: (EntryRow) -> Unit,
    inset: ListInset,
    opens: Boolean,
    part: CardPart,
    gapAbove: Boolean,
    fill: Color = Color.Unspecified,
    onLongPress: ((EntryRow) -> Unit)? = null,
) {
    // The item is the card part and, above the first row of every card but the list's first, the gap (ADR-248). The gap is
    // outside the row: the row is the card, which its edit panel comes out of and goes back to (spec 18 section 3.3).
    val gap = if (part.first && gapAbove) Modifier.padding(top = RowCardGap) else Modifier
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
    // The card that was held is the origin of its menu (spec 06 §3.4.4) and is lifted while the menu is out of it.
    val held = remember(host, row.key, opens) { derivedStateOf { opens && host?.held == row.key } }
    val canHold = onLongPress != null && opens && hasOptions(row.kind)
    val hold = {
        host?.hold(row.key)
        onLongPress?.invoke(row)
        Unit
    }
    Box(
        Modifier
            .animateItem(placementSpec = motionSpring<IntOffset>(Springs.bouncy))
            .then(gap)
            .longPressOptions(canHold, hold)
            .then(if (held.value) Modifier.liftedFor(MorphKey.Options(row.key), part) else Modifier),
    ) {
        if (row.kind is RowKind.Note) {
            NoteRow(
                row = row,
                dateLabel = label,
                tagColor = tagColor,
                onBodyClick = open,
                modifier = source,
                inset = inset,
                morph = morph,
                part = part,
                fill = fill,
            )
        } else if (row.kind is RowKind.Task) {
            // Only task rows swipe (D-06): context rows too, by their own state. Notes and malformed entries never do.
            SwipeRow(kind = row.kind, onSwipe = { onSwipe(row, it) }, shape = part.shape) {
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
                    part = part,
                    fill = fill,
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
                modifier = source,
                inset = inset,
                morph = morph,
                part = part,
                fill = fill,
            )
        }
        if (held.value) Box(Modifier.matchParentSize().morphSource(MorphKey.Options(row.key), radius = Radii.row))
    }
}

/**
 * The card of the menu [key] while the menu is out (spec 06 §3.4.4): it rises a little (`press.scale`-sized lift with a
 * shadow, a spring honouring reduce motion) and is drawn over the scrim, so it stays in view with its menu. Taps still go to
 * the scrim, which closes the menu.
 */
private fun Modifier.liftedFor(key: MorphKey.Options, part: CardPart): Modifier = composed {
    val host = LocalMorphHost.current ?: return@composed Modifier
    val lifted by remember(host, key) { derivedStateOf { host.isShown(key) } }
    val rise by animateFloatAsState(if (lifted) 1f else 0f, motionSpring(Springs.snappy), label = "lift")
    val elevation = with(LocalDensity.current) { LiftElevation.toPx() }
    with(host.sharedScope) {
        Modifier
            .renderInSharedTransitionScopeOverlay(renderInOverlay = { lifted }, zIndexInOverlay = LIFTED_CARD_Z)
            .graphicsLayer {
                val scale = 1f + (LIFT_SCALE - 1f) * rise
                scaleX = scale
                scaleY = scale
                shadowElevation = elevation * rise
                shape = part.shape
                clip = false
            }
    }
}

/** How much a held card grows while its menu is out: the inverse of `press.scale` (0.96). */
private const val LIFT_SCALE = 1.03f

/** The shadow of a held card. */
private val LiftElevation = 8.dp

/** Under what flies in the overlay: the menu comes out from under its card. */
private const val LIFTED_CARD_Z = -1f
