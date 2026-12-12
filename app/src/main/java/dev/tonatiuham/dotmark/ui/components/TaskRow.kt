package dev.tonatiuham.dotmark.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.domain.projection.RowKind
import dev.tonatiuham.dotmark.ui.lists.ListInset
import dev.tonatiuham.dotmark.ui.morph.MORPH_TEXT
import dev.tonatiuham.dotmark.ui.morph.MorphEnd
import dev.tonatiuham.dotmark.ui.morph.morphElement
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing

/** Child indentation is 24 dp per level (UI-SPEC Spacing), capped at 3 levels (72 dp) on the narrow outer screen. */
private const val MAX_INDENT_LEVELS = 3

/** Test tag prefix of the card of an entry row; the row key follows. */
internal const val ENTRY_ROW_TAG_PREFIX = "entryRow|"

/** Minimum row height: the 48 dp touch target (spec 01 section 6). */
private val MinRowHeight = 48.dp

/**
 * Where a row is in the card of its first-level entry (spec 05 section 3.1.1, ADR-248): a card is that entry with its children,
 * so it is rounded only at the top of its [first] row and at the bottom of its [last] one; a row that is both is a card alone.
 */
@Immutable
data class CardPart(val first: Boolean, val last: Boolean) {
    /** The shape of this part of the card: `radius.row` at the card's own top and bottom, square where it goes on. */
    val shape: Shape
        get() = when {
            first && last -> AloneShape
            first -> TopShape
            last -> BottomShape
            else -> RectangleShape
        }

    companion object {
        /** A card of one row. */
        val Alone = CardPart(first = true, last = true)
    }
}

private val AloneShape = RoundedCornerShape(Radii.row)
private val TopShape = RoundedCornerShape(topStart = Radii.row, topEnd = Radii.row)
private val BottomShape = RoundedCornerShape(bottomStart = Radii.row, bottomEnd = Radii.row)

/** The indentation of an entry at [depth]: 24 dp per level, visually capped at 3 levels. */
internal fun rowIndent(depth: Int): Dp = Spacing.xl * depth.coerceIn(0, MAX_INDENT_LEVELS)

/**
 * A task row (spec 01 section 7): state indicator (or the malformed badge), the entry text wrapping without
 * truncation, tag chips and the original date below. Tapping the indicator calls [onCircleTap]; tapping the body
 * calls [onBodyClick] (the edit sheet). Swiping is added around it by `SwipeRow`, never by the row itself. With a [morph]
 * the row is the card the edit panel comes out of, and its text and tags travel there (spec 18 section 3.3).
 */
@Composable
fun TaskRow(
    row: EntryRow,
    dateLabel: String,
    tagColor: (String) -> Color,
    onCircleTap: () -> Unit,
    onBodyClick: () -> Unit,
    onFix: () -> Unit,
    modifier: Modifier = Modifier,
    inset: ListInset = ListInset.None,
    morph: MorphEnd? = null,
    part: CardPart = CardPart.Alone,
    fill: Color = Color.Unspecified,
) {
    EntryRowContainer(
        depth = row.depth,
        inset = inset,
        modifier = modifier.testTag(ENTRY_ROW_TAG_PREFIX + row.key),
        shape = part.shape,
        fill = fill,
    ) {
        StateIndicator(kind = row.kind, onTap = onCircleTap)
        EntryBody(
            row = row,
            dateLabel = dateLabel,
            tagColor = tagColor,
            onClick = onBodyClick,
            onFix = onFix,
            modifier = Modifier.weight(1f),
            leadingInset = if (row.kind is RowKind.Task) 0.dp else Spacing.md,
            endInset = inset.end,
            morph = morph,
        )
    }
}

/**
 * The shared container of task and note rows: the [shape] of its part of the card (`radius.row` alone), the [fill] of the card
 * (`surface` when unspecified, the glass tint of the cards), indentation by depth, 48 dp minimum. The
 * [inset]'s start is added to the indentation, inside the background, so on one pane left-handed the whole content (the
 * indicator and the body) moves off the controls floating on the left while the background still reaches the edge
 * (spec 17 §3.6, ADR-233); its end goes on the body's text ([EntryBody]'s `endInset`).
 */
@Composable
internal fun EntryRowContainer(
    depth: Int,
    modifier: Modifier,
    inset: ListInset = ListInset.None,
    shape: Shape = AloneShape,
    fill: Color = Color.Unspecified,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = LocalDotmarkColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MinRowHeight)
            .clip(shape)
            .background(if (fill.isSpecified) fill else colors.surface)
            .padding(start = rowIndent(depth) + inset.start),
        verticalAlignment = Alignment.Top,
        content = content,
    )
}

/**
 * The body of an entry row: text, then tag chips, then the date label. [leadingInset] is the start padding, used by
 * rows without an indicator (the indicator's own 12 dp inset gives the same edge distance). [endInset] is the controls
 * inset of the one-pane list, outside the body's tappable area and before its own 12 dp end padding: the text wraps before
 * it and a tap on it opens nothing, so no text, tag or tappable part of the row is under a floating control; the row
 * background and its swipe still reach the edge (spec 17 §3.6, D14, ADR-230 R-5, ADR-247).
 */
@Composable
internal fun EntryBody(
    row: EntryRow,
    dateLabel: String,
    tagColor: (String) -> Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onFix: () -> Unit = {},
    leadingInset: Dp = 0.dp,
    endInset: Dp = 0.dp,
    morph: MorphEnd? = null,
) {
    val colors = LocalDotmarkColors.current
    val taskState = (row.kind as? RowKind.Task)?.state
    val struck = taskState == TaskState.DONE || taskState == TaskState.CANCELLED
    Column(
        modifier = modifier
            .padding(end = endInset)
            .heightIn(min = MinRowHeight)
            .clickable(onClick = onClick)
            .swipeCustomActions()
            // The state is read with the text ("Comprar leche, Migrada"): the glyph is only drawn (review WR-10).
            .then(if (taskState != null) Modifier.semantics { stateDescription = taskState.stateName() } else Modifier)
            .padding(start = leadingInset, end = Spacing.md, top = Spacing.md, bottom = Spacing.md),
    ) {
        if (row.kind == RowKind.Malformed) {
            MalformedBadge(onFix = onFix)
        }
        if (row.text.isNotEmpty()) {
            Text(
                text = row.text,
                style = MaterialTheme.typography.bodyLarge,
                color = if (struck) colors.textDim else colors.textPrimary,
                textDecoration = if (struck) TextDecoration.LineThrough else null,
                modifier = Modifier.morphElement(morph, MORPH_TEXT),
            )
        }
        if (row.tags.isNotEmpty()) {
            TagChipRow(tags = row.tags, tagColor = tagColor, modifier = Modifier.padding(top = Spacing.sm), morph = morph)
        }
        if (dateLabel.isNotEmpty()) {
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                modifier = Modifier.padding(top = Spacing.xs),
            )
        }
    }
}
