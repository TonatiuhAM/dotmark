package dev.tonatiuham.dotmark.ui.filter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.domain.tags.Combiner
import dev.tonatiuham.dotmark.ui.components.OutlinedTagChip
import dev.tonatiuham.dotmark.ui.components.TagChip
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Spacing

/** The 48 dp touch target of every control of the filter (spec 01 section 6). */
private val Target = 48.dp

/**
 * The options of the filter with no chrome of their own (spec 09 section 3.3, UI-SPEC "Tags and filter"), in the sheet's
 * order: the "Incluir" area label and the tags of the file as selectable chips, the Y / O segmented control, the "Excluir"
 * area label and its chips, and the "Agrupar por tag" switch. Stateless: it draws [selection] and reports every choice to
 * [onChange] as the next selection, built by the shared rules of [FilterSelection]. The filter sheet keeps the selection
 * until "Aplicar filtro"; the inline filter of the sidebar applies each one at once (spec 17 section 3.3, ADR-224).
 * [includeTagPrefix], [excludeTagPrefix] and [groupTag] are the test tags of each copy, so the sheet and the inline filter
 * can be on screen together. With no [available] tags the two areas are empty, with no text (ADR-174).
 */
@Composable
internal fun FilterOptions(
    available: List<String>,
    selection: FilterSelection,
    tagColor: (String) -> Color,
    onChange: (FilterSelection) -> Unit,
    includeTagPrefix: String,
    excludeTagPrefix: String,
    groupTag: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        AreaLabel(LABEL_INCLUDE)
        TagChoices(available, selection.included, tagColor, includeTagPrefix) { onChange(selection.toggleInclude(it)) }
        CombinerChoice(selection.combiner, onChange = { onChange(selection.withCombiner(it)) })
        AreaLabel(LABEL_EXCLUDE, modifier = Modifier.padding(top = Spacing.lg))
        TagChoices(available, selection.excluded, tagColor, excludeTagPrefix) { onChange(selection.toggleExclude(it)) }
        GroupSwitch(selection.grouped, groupTag, onChange = { onChange(selection.withGrouped(it)) })
    }
}

@Composable
internal fun AreaLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = LocalDotmarkColors.current.textSecondary,
        modifier = modifier.padding(bottom = Spacing.xs),
    )
}

/** The tags of the file as selectable chips: [selected] ones filled in their color, the rest outlined. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TagChoices(
    available: List<String>,
    selected: List<String>,
    tagColor: (String) -> Color,
    tagPrefix: String,
    onToggle: (String) -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        available.forEach { name ->
            val tag = name.normalized()
            val isSelected = tag in selected
            Box(
                modifier = Modifier
                    .heightIn(min = Target)
                    .testTag(tagPrefix + tag)
                    .toggleable(value = isSelected, role = Role.Checkbox, onValueChange = { onToggle(tag) }),
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    TagChip(name = tag, color = tagColor(tag))
                } else {
                    OutlinedTagChip(name = tag, color = tagColor(tag))
                }
            }
        }
    }
}

/** The Y (all) / O (any) choice of the included tags. The accent is reserved, so the selected segment uses `selection`. */
@Composable
internal fun CombinerChoice(combiner: Combiner, onChange: (Combiner) -> Unit) {
    val colors = LocalDotmarkColors.current
    val segmentColors = SegmentedButtonDefaults.colors(
        activeContainerColor = colors.selection,
        activeContentColor = colors.textPrimary,
        activeBorderColor = colors.overlay,
        inactiveContainerColor = Color.Transparent,
        inactiveContentColor = colors.textSecondary,
        inactiveBorderColor = colors.overlay,
    )
    val options = listOf(Combiner.AND to LABEL_COMBINER_AND, Combiner.OR to LABEL_COMBINER_OR)
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = Spacing.sm)) {
        options.forEachIndexed { at, (option, label) ->
            SegmentedButton(
                selected = combiner == option,
                onClick = { onChange(option) },
                shape = SegmentedButtonDefaults.itemShape(index = at, count = options.size),
                modifier = Modifier.heightIn(min = Target),
                colors = segmentColors,
                icon = {},
                label = { Text(text = label, style = MaterialTheme.typography.labelLarge) },
            )
        }
    }
}

/** The "Agrupar por tag" switch as one 48 dp toggle tagged [tag]; the switch is on while grouping is chosen. */
@Composable
internal fun GroupSwitch(group: Boolean, tag: String, onChange: (Boolean) -> Unit) {
    val colors = LocalDotmarkColors.current
    Row(
        modifier = Modifier
            .padding(top = Spacing.sm)
            .fillMaxWidth()
            .heightIn(min = Target)
            .testTag(tag)
            .toggleable(value = group, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = LABEL_GROUP, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
        Switch(
            checked = group,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccent,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = colors.textPrimary,
                uncheckedTrackColor = colors.surface,
                uncheckedBorderColor = colors.overlay,
            ),
        )
    }
}
