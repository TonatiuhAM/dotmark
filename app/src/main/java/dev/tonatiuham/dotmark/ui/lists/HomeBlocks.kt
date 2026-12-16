package dev.tonatiuham.dotmark.ui.lists

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.domain.projection.HomeBlocks
import dev.tonatiuham.dotmark.ui.components.CardPart
import dev.tonatiuham.dotmark.ui.components.SwipeAction
import dev.tonatiuham.dotmark.ui.components.drawCalendarCheckIcon
import dev.tonatiuham.dotmark.ui.components.drawCheckedCircleIcon
import dev.tonatiuham.dotmark.ui.components.drawNoteIcon
import dev.tonatiuham.dotmark.ui.components.drawNoteIconFilled
import dev.tonatiuham.dotmark.ui.motion.Springs
import dev.tonatiuham.dotmark.ui.motion.motionSpring
import dev.tonatiuham.dotmark.ui.theme.DotmarkColors
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Spacing
import java.time.LocalDate

// The blocks of the home (spec 05 section 3.1.1, ADR-248): Pendientes, Notas de hoy and Terminadas recientes, each under a
// header with its icon, its title and the count of its visible first-level entries. The notes block holds only the notes of
// today and is called so (ADR-264 D-10); its notes carry no date line, since they all are today's. The values spec 05 leaves
// open are proposals of the agent, to be confirmed on the Fold (ADR-248): the header style, the 12 % amber tint and the 4 dp
// gap of the cards.

/** The block titles (spec 05 section 3.1.1; the notes block says it is today's, ADR-264 D-10). */
internal const val TITLE_PENDING_BLOCK = "Pendientes"
internal const val TITLE_NOTES_BLOCK = "Notas de hoy"

/** The title of the recent-done block; its header reads "Terminadas recientes · N", with no "(últimas N)" (ADR-249 (c)). */
internal const val RECENT_DONE_TITLE = "Terminadas recientes"

/** The count after a block title: `· N`. */
internal fun blockCount(count: Int): String = " · $count"

/** How much amber tints the glass of the notes card: within the 10 to 15 % of spec 05 section 3.1.1. */
internal const val NOTES_TINT_ALPHA = 0.14f

/** Yellow of Catppuccin Latte, the amber of the light theme, as the settings take Latte's blue and lavender there. */
private val LatteYellow = Color(0xFFDF8E1D)

/**
 * The amber of the notes card: `warning` (Mocha's Yellow, the amber of the settings' notice) in the dark theme. Over the
 * bluish light card that pale yellow at 14 % is a plain grey, so the light theme takes Latte's Yellow.
 */
internal fun notesAmber(colors: DotmarkColors): Color = if (colors.isDark) colors.warning else LatteYellow

/**
 * The darker amber of the notes count in the light theme (ADR-251 (e), exception to spec 01 section 4.3): no Latte colour
 * reaches 4.5:1 on the notes card, so it is Latte's Yellow with its hue and saturation, darkened to 4.52:1 on [notesCardFill].
 */
private val NotesCountAmberLight = Color(0xFF764B0F)

/** The amber of the notes count: [notesAmber] in the dark theme, [NotesCountAmberLight] in the light one (ADR-251 (e)). */
internal fun notesCountAmber(colors: DotmarkColors): Color = if (colors.isDark) notesAmber(colors) else NotesCountAmberLight

/** The notes card: the fill of the row cards (`surface`, the tint of the glass) with the subtle amber over it. */
internal fun notesCardFill(colors: DotmarkColors): Color = notesAmber(colors).copy(alpha = NOTES_TINT_ALPHA).compositeOver(colors.surface)

/** The date label of the rows of «Notas de hoy»: empty, so the row draws no date line (they are all of today, D-10). */
private val NoDateLabel: (LocalDate) -> String = { "" }

/** The size of a block's icon. */
private val BlockIconSize = 24.dp

/** The stroke of a block's icon, that of the section icons. */
private val BlockIconStroke = 2.dp

/** The room above a header that follows a block, and between a header and its first card. */
private val BlockGap = Spacing.lg
private val HeaderBottom = Spacing.sm

/** Keys of the header items; row keys start with a day number, "recent|" or a tag and "/", so they never collide. */
private const val PENDING_HEADER_KEY = "home-block|pending"
private const val NOTES_HEADER_KEY = "home-block|notes"
private const val DONE_HEADER_KEY = "home-block|done"

/**
 * The home in its blocks (spec 05 section 3.1.1): the Pendientes header and its cards, then the notes card, a header and the
 * notes of today under it in one glass card with the amber tint, with no date under them (ADR-264 D-10). A block with no rows is not emitted, header included. The rows are
 * the same items as in any list (gestures, edit morph, animations), keyed by their row keys; the callbacks get the row.
 * [fill] gives a row its fill: the highlight of a task opened from the widget ([RowHighlight]); a note it leaves
 * [Color.Unspecified] keeps the fill of the notes card.
 */
fun LazyListScope.homeBlockRows(
    blocks: HomeBlocks,
    dateLabel: (LocalDate) -> String,
    tagColor: (String) -> Color,
    onCircleTap: (EntryRow) -> Unit,
    onSwipe: (EntryRow, SwipeAction) -> Unit,
    onBodyClick: (EntryRow) -> Unit,
    inset: ListInset = ListInset.None,
    opens: Boolean = true,
    onLongPress: ((EntryRow) -> Unit)? = null,
    fill: (EntryRow) -> Color = { Color.Unspecified },
) {
    val pending = blocks.pending
    if (pending.rows.isNotEmpty()) {
        item(key = PENDING_HEADER_KEY, contentType = "block-header") {
            BlockHeader(
                title = TITLE_PENDING_BLOCK,
                count = blocks.pendingCount,
                tag = HOME_PENDING_HEADER_TAG,
                icon = { color -> drawCalendarCheckIcon(color, BlockIconStroke.toPx()) },
                modifier = Modifier.animateItem(placementSpec = motionSpring<IntOffset>(Springs.bouncy)).listInset(inset),
            )
        }
        entryRows(pending, dateLabel, tagColor, onCircleTap, onSwipe, onBodyClick, inset, opens, onLongPress, fill)
    }
    val notes = blocks.notes.rows
    if (notes.isEmpty()) return
    val above = if (pending.rows.isNotEmpty()) BlockGap else 0.dp
    item(key = NOTES_HEADER_KEY, contentType = "notes-header") {
        NotesCardHeader(
            count = blocks.notesCount,
            inset = inset,
            modifier = Modifier.animateItem(placementSpec = motionSpring<IntOffset>(Springs.bouncy)).padding(top = above),
        )
    }
    // One card: the header is its top, the last note its bottom, and no gap between the notes in it.
    itemsIndexed(notes, key = { _, row -> row.key }) { at, row ->
        val highlight = fill(row)
        EntryItem(
            row = row,
            dateLabel = NoDateLabel,
            tagColor = tagColor,
            onCircleTap = onCircleTap,
            onSwipe = onSwipe,
            onBodyClick = onBodyClick,
            inset = inset,
            opens = opens,
            part = CardPart(first = false, last = at == notes.lastIndex),
            gapAbove = false,
            fill = if (highlight.isSpecified) highlight else notesCardFill(LocalDotmarkColors.current),
            highlighted = highlight.isSpecified,
            onLongPress = onLongPress,
        )
    }
}

/** The header of the recent-done block: its title and the [count] of its first-level tasks (ADR-249 (c)). */
internal fun LazyListScope.recentDoneHeader(count: Int, inset: ListInset) {
    item(key = DONE_HEADER_KEY, contentType = "block-header") {
        val colors = LocalDotmarkColors.current
        BlockHeader(
            title = RECENT_DONE_TITLE,
            count = count,
            tag = HOME_DONE_HEADER_TAG,
            icon = { color -> drawCheckedCircleIcon(color, colors.background, BlockIconStroke.toPx()) },
            modifier = Modifier
                .animateItem(placementSpec = motionSpring<IntOffset>(Springs.bouncy))
                .padding(top = BlockGap - HeaderBottom)
                .listInset(inset),
        )
    }
}

/**
 * A block header (spec 05 section 3.1.1): the [icon] in `textSecondary`, the [title] in `textPrimary` and `· N` in
 * `textSecondary`, the entry type at weight 500. It is one heading for TalkBack ("Pendientes · 3"). Its texts wrap, never cut.
 */
@Composable
private fun BlockHeader(
    title: String,
    count: Int,
    tag: String,
    icon: DrawScope.(Color) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalDotmarkColors.current
    HeaderRow(
        title = title,
        count = count,
        tag = tag,
        icon = { icon(colors.textSecondary) },
        countColor = colors.textSecondary,
        modifier = modifier
            .fillMaxWidth()
            .testTag(tag)
            .semantics(mergeDescendants = true) { heading() }
            .padding(start = Spacing.md, end = Spacing.md, top = Spacing.sm, bottom = HeaderBottom),
    )
}

/**
 * The top of the notes card (spec 05 section 3.1.1): the card's glass with the amber tint, rounded at its top, the note icon
 * and `· N` in amber and the title "Notas de hoy" (ADR-264 D-10), with no "Nota" chip. In the light theme a thin amber line would not read on the
 * light card (spec 01 section 4.3), so there the icon is the sheet filled in amber with its lines dark, and the count is in
 * a darker amber that reads on the card ([notesCountAmber], ADR-251 (e)). The [inset] is inside the card: its glass reaches
 * the edges.
 */
@Composable
private fun NotesCardHeader(count: Int, inset: ListInset, modifier: Modifier = Modifier) {
    val colors = LocalDotmarkColors.current
    val amber = notesAmber(colors)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(notesCardFill(colors), CardPart(first = true, last = false).shape)
            .testTag(HOME_NOTES_HEADER_TAG)
            .semantics(mergeDescendants = true) { heading() },
    ) {
        HeaderRow(
            title = TITLE_NOTES_BLOCK,
            count = count,
            tag = HOME_NOTES_HEADER_TAG,
            icon = {
                val stroke = BlockIconStroke.toPx()
                if (colors.isDark) drawNoteIcon(amber, stroke) else drawNoteIconFilled(amber, colors.textPrimary, stroke)
            },
            countColor = notesCountAmber(colors),
            modifier = Modifier
                .fillMaxWidth()
                .listInset(inset)
                .padding(start = Spacing.md, end = Spacing.md, top = Spacing.md, bottom = 0.dp),
        )
    }
}

/**
 * The icon, then the title and its count in one text, so a title that wraps takes the count with it ("· N" after its last
 * word) and TalkBack reads one heading.
 */
@Composable
private fun HeaderRow(
    title: String,
    count: Int,
    tag: String,
    icon: DrawScope.() -> Unit,
    countColor: Color,
    modifier: Modifier,
) {
    val colors = LocalDotmarkColors.current
    // Balanced lines: a title that wraps breaks into even lines, not one word and the count left alone on the second.
    val style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium, lineBreak = LineBreak.Heading)
    val text = buildAnnotatedString {
        append(title)
        withStyle(SpanStyle(color = countColor)) { append(blockCount(count)) }
    }
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(BlockIconSize).testTag("$tag|icon")) { icon() }
        Spacer(Modifier.width(Spacing.md))
        Text(text = text, style = style, color = colors.textPrimary, modifier = Modifier.testTag("$tag|title"))
    }
}
