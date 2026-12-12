package dev.tonatiuham.dotmark.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.ui.lists.ListInset
import dev.tonatiuham.dotmark.ui.morph.MorphEnd
import dev.tonatiuham.dotmark.ui.theme.Spacing

/**
 * A note row (spec 01 section 7, NOTE-03): the same body as a task row with no indicator and no gesture other than
 * tapping the body to open the edit sheet, which comes out of it with a [morph] as it does out of a task row.
 */
@Composable
fun NoteRow(
    row: EntryRow,
    dateLabel: String,
    tagColor: (String) -> Color,
    onBodyClick: () -> Unit,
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
        EntryBody(
            row = row,
            dateLabel = dateLabel,
            tagColor = tagColor,
            onClick = onBodyClick,
            modifier = Modifier.weight(1f),
            leadingInset = Spacing.md,
            endInset = inset.end,
            morph = morph,
        )
    }
}
