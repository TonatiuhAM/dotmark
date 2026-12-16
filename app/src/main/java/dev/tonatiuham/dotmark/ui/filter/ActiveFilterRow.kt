package dev.tonatiuham.dotmark.ui.filter

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.domain.tags.Combiner
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.ui.components.TagChip
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing

/** Test tags of the chip row and of its "Quitar filtro" button. */
internal const val ACTIVE_FILTER_ROW_TAG = "activeFilterRow"
internal const val CLEAR_FILTER_TAG = "clearFilter"
internal const val ACTIVE_DAY_CHIP_TAG = "activeDayChip"

/** The action that removes the whole filter: the chip row button and the empty-by-filter state (UI-SPEC copy). */
internal const val CLEAR_FILTER_LABEL = "Quitar filtro"

/** Click label of a chip of the row: a tap removes that tag from the filter (as the chips of the tag field do). */
internal const val ACTION_REMOVE_FILTER_TAG = "Quitar"

/** The combiner shown between the included tags (spec 09 section 3.3: Y = all, O = any). */
internal fun Combiner.label(): String = when (this) {
    Combiner.AND -> "Y"
    Combiner.OR -> "O"
}

/** The 48 dp touch target of the chips that act and of the button (spec 01 section 6). */
private val Target = 48.dp

/**
 * The active filter under the screen title (spec 09 section 3.3 point 5, ADR-092): a wrapping row with a removable chip
 * for each included tag, the combiner label ("Y" or "O") between consecutive included tags, a "NO {TAG}" chip for each
 * excluded tag and a "Quitar filtro" button. A tap on a chip calls [onChange] with the filter without that tag; the
 * button calls [onClear]. An inactive filter draws nothing, unless there is a day: [dayLabel] is the text of the day chip
 * (ADR-264 D-17), which goes first, neutral and in mixed case, with no combiner between it and the tags; a tap on it calls
 * [onRemoveDay] and removes only the day, while the button removes the day and the tags together. [daySpoken] is what a screen
 * reader says of the day chip («Filtro por día: Hoy»).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActiveFilterRow(
    filter: TagFilter,
    tagColor: (String) -> Color,
    onChange: (TagFilter) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    dayLabel: String? = null,
    onRemoveDay: () -> Unit = {},
    daySpoken: String? = null,
) {
    if (!filter.isActive && dayLabel == null) return
    val colors = LocalDotmarkColors.current
    FlowRow(
        modifier = modifier.fillMaxWidth().testTag(ACTIVE_FILTER_ROW_TAG).padding(bottom = Spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        if (dayLabel != null) DayChip(label = dayLabel, spoken = daySpoken, onRemove = onRemoveDay)
        filter.included.forEachIndexed { at, tag ->
            if (at > 0) {
                Text(
                    text = filter.combiner.label(),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
            }
            RemovableChip(label = tag, color = tagColor(tag), onRemove = { onChange(filter.copy(included = filter.included - tag)) })
        }
        filter.excluded.forEach { tag ->
            RemovableChip(label = "NO $tag", color = tagColor(tag), onRemove = { onChange(filter.copy(excluded = filter.excluded - tag)) })
        }
        TextButton(
            onClick = onClear,
            modifier = Modifier.heightIn(min = Target).testTag(CLEAR_FILTER_TAG),
            colors = ButtonDefaults.textButtonColors(contentColor = colors.textPrimary),
        ) {
            Text(text = CLEAR_FILTER_LABEL, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun RemovableChip(label: String, color: Color, onRemove: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = Target)
            .clickable(onClickLabel = ACTION_REMOVE_FILTER_TAG, role = Role.Button, onClick = onRemove),
        contentAlignment = Alignment.Center,
    ) {
        TagChip(name = label, color = color)
    }
}

/** The chip of the day (ADR-264 D-17, P-9): the geometry of a tag chip, neutral, with the text as it is and no "x". */
@Composable
private fun DayChip(label: String, spoken: String?, onRemove: () -> Unit) {
    val colors = LocalDotmarkColors.current
    Box(
        modifier = Modifier
            .heightIn(min = Target)
            .testTag(ACTIVE_DAY_CHIP_TAG)
            // What a screen reader says instead of the text («Filtro por día: Hoy»); the text is what is seen.
            .then(if (spoken != null) Modifier.semantics { contentDescription = spoken } else Modifier)
            .clickable(onClickLabel = ACTION_REMOVE_FILTER_TAG, role = Role.Button, onClick = onRemove),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textPrimary,
            modifier = Modifier
                .clip(RoundedCornerShape(Radii.chip))
                .background(colors.selection)
                .padding(horizontal = Spacing.sm, vertical = Spacing.xs),
        )
    }
}
