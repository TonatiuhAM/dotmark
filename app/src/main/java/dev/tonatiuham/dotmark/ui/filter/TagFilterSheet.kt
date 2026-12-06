package dev.tonatiuham.dotmark.ui.filter

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.domain.tags.Combiner
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.ui.components.TagChip
import dev.tonatiuham.dotmark.ui.sheets.ConfirmButton
import dev.tonatiuham.dotmark.ui.sheets.GlassSheet
import dev.tonatiuham.dotmark.ui.sheets.PlusOrigin
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing
import java.util.Locale

/** Test tags of the sheet: one per tag chip and area (prefix plus the tag), the group switch and the confirm button. */
internal const val FILTER_INCLUDE_TAG_PREFIX = "filterInclude:"
internal const val FILTER_EXCLUDE_TAG_PREFIX = "filterExclude:"
internal const val FILTER_GROUP_TAG = "filterGroup"
internal const val FILTER_APPLY_TAG = "filterApply"

/** Labels of the sheet (UI-SPEC "Copywriting Contract": filter labels, ADR-153) and of its two combiner segments. */
internal const val LABEL_INCLUDE = "Incluir"
internal const val LABEL_EXCLUDE = "Excluir"
internal const val LABEL_GROUP = "Agrupar por tag"
internal const val LABEL_COMBINER_AND = "Y (todos)"
internal const val LABEL_COMBINER_OR = "O (alguno)"
internal const val APPLY_FILTER_LABEL = "Aplicar filtro"

/** The 48 dp touch target of every control of the sheet (spec 01 section 6). */
private val Target = 48.dp

private fun String.normalized(): String = uppercase(Locale.ROOT)

/**
 * The filter sheet (spec 09 section 3.3, UI-SPEC "Tags and filter"): an in-window glass sheet with an "Incluir" area
 * (the tags of the file as selectable chips and the Y / O segmented control), an "Excluir" area, the "Agrupar por tag"
 * switch and the single accent button "Aplicar filtro" (ADR-153). Nothing is applied until that button: [onApply] then
 * receives the filter built from the selection and the group mode, and the owner closes the sheet. A tag is in at most
 * one of the two areas: choosing it in one takes it out of the other, and choosing it again unselects it.
 *
 * [available] are the tags of the file, in the order they are shown (ADR-151); the selection starts from [current] and
 * [grouped]. A tag of [current] that is no longer in [available] is neither shown nor applied (spec 09 section 6).
 * The selection survives a configuration change.
 */
@Composable
fun TagFilterSheet(
    available: List<String>,
    current: TagFilter,
    grouped: Boolean,
    tagColor: (String) -> Color,
    onApply: (TagFilter, Boolean) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
) {
    var included by rememberSaveable { mutableStateOf(current.included.map { it.normalized() }) }
    var excluded by rememberSaveable { mutableStateOf(current.excluded.map { it.normalized() }) }
    var combiner by rememberSaveable { mutableStateOf(current.combiner) }
    var group by rememberSaveable { mutableStateOf(grouped) }

    fun toggleInclude(tag: String) {
        if (tag in included) {
            included = included - tag
        } else {
            included = included + tag
            excluded = excluded - tag
        }
    }

    fun toggleExclude(tag: String) {
        if (tag in excluded) {
            excluded = excluded - tag
        } else {
            excluded = excluded + tag
            included = included - tag
        }
    }

    fun apply() {
        val tags = available.map { it.normalized() }
        onApply(
            TagFilter(
                included = tags.filter { it in included }.toSet(),
                combiner = combiner,
                excluded = tags.filter { it in excluded }.toSet(),
            ),
            group,
        )
    }

    GlassSheet(title = APPLY_FILTER_LABEL, visible = visible, origin = PlusOrigin, onDismiss = onDismiss, modifier = modifier) {
        AreaLabel(LABEL_INCLUDE)
        TagChoices(available, included, tagColor, FILTER_INCLUDE_TAG_PREFIX, ::toggleInclude)
        CombinerChoice(combiner, onChange = { combiner = it })
        AreaLabel(LABEL_EXCLUDE, modifier = Modifier.padding(top = Spacing.lg))
        TagChoices(available, excluded, tagColor, FILTER_EXCLUDE_TAG_PREFIX, ::toggleExclude)
        GroupSwitch(group, onChange = { group = it })
        ConfirmButton(
            label = APPLY_FILTER_LABEL,
            enabled = true,
            onClick = ::apply,
            modifier = Modifier.padding(top = Spacing.lg),
            buttonModifier = Modifier.testTag(FILTER_APPLY_TAG),
        )
    }
}

@Composable
private fun AreaLabel(text: String, modifier: Modifier = Modifier) {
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
private fun TagChoices(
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

/** An unselected chip: same shape and text as [TagChip], but only the outline carries the tag color. */
@Composable
private fun OutlinedTagChip(name: String, color: Color) {
    Text(
        text = name.normalized(),
        style = MaterialTheme.typography.labelMedium,
        color = LocalDotmarkColors.current.textPrimary,
        modifier = Modifier
            .border(1.dp, color, RoundedCornerShape(Radii.chip))
            .padding(horizontal = Spacing.sm, vertical = Spacing.xs),
    )
}

/** The Y (all) / O (any) choice of the included tags. The accent is reserved, so the selected segment uses `selection`. */
@Composable
private fun CombinerChoice(combiner: Combiner, onChange: (Combiner) -> Unit) {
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

/** The "Agrupar por tag" switch as one 48 dp toggle; the switch is on while grouping is chosen. */
@Composable
private fun GroupSwitch(group: Boolean, onChange: (Boolean) -> Unit) {
    val colors = LocalDotmarkColors.current
    Row(
        modifier = Modifier
            .padding(top = Spacing.sm)
            .fillMaxWidth()
            .heightIn(min = Target)
            .testTag(FILTER_GROUP_TAG)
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
