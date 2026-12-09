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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.domain.projection.RowKind
import dev.tonatiuham.dotmark.ui.lists.ListInset
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing

/** Child indentation is 24 dp per level (UI-SPEC Spacing), capped at 3 levels (72 dp) on the narrow outer screen. */
private const val MAX_INDENT_LEVELS = 3

/** Minimum row height: the 48 dp touch target (spec 01 section 6). */
private val MinRowHeight = 48.dp

/** The indentation of an entry at [depth]: 24 dp per level, visually capped at 3 levels. */
internal fun rowIndent(depth: Int): Dp = Spacing.xl * depth.coerceIn(0, MAX_INDENT_LEVELS)

/**
 * A task row (spec 01 section 7): state indicator (or the malformed badge), the entry text wrapping without
 * truncation, tag chips and the original date below. Tapping the indicator calls [onCircleTap]; tapping the body
 * calls [onBodyClick] (the edit sheet). Swiping is added around it by `SwipeRow`, never by the row itself.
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
) {
    EntryRowContainer(depth = row.depth, modifier = modifier) {
        StateIndicator(kind = row.kind, onTap = onCircleTap)
        EntryBody(
            row = row,
            dateLabel = dateLabel,
            tagColor = tagColor,
            onClick = onBodyClick,
            onFix = onFix,
            modifier = Modifier.weight(1f),
            leadingInset = if (row.kind is RowKind.Task) 0.dp else Spacing.md,
        )
    }
}

/** The shared container of task and note rows: `radius.row`, `surface` fill, indentation by depth, 48 dp minimum. */
@Composable
internal fun EntryRowContainer(depth: Int, modifier: Modifier, content: @Composable RowScope.() -> Unit) {
    val colors = LocalDotmarkColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MinRowHeight)
            .clip(RoundedCornerShape(Radii.row))
            .background(colors.surface)
            .padding(start = rowIndent(depth)),
        verticalAlignment = Alignment.Top,
        content = content,
    )
}

/**
 * The body of an entry row: text, then tag chips, then the date label. [leadingInset] is the start padding, used by
 * rows without an indicator (the indicator's own 12 dp inset gives the same edge distance).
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
) {
    val colors = LocalDotmarkColors.current
    val taskState = (row.kind as? RowKind.Task)?.state
    val struck = taskState == TaskState.DONE || taskState == TaskState.CANCELLED
    Column(
        modifier = modifier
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
            )
        }
        if (row.tags.isNotEmpty()) {
            TagChipRow(tags = row.tags, tagColor = tagColor, modifier = Modifier.padding(top = Spacing.sm))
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
