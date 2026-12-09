package dev.tonatiuham.dotmark.ui.filter

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.testTag
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.ui.sheets.ConfirmButton
import dev.tonatiuham.dotmark.ui.sheets.GlassSheet
import dev.tonatiuham.dotmark.ui.sheets.PlusOrigin
import dev.tonatiuham.dotmark.ui.theme.Spacing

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

/**
 * The filter sheet (spec 09 section 3.3, UI-SPEC "Tags and filter"): an in-window glass sheet with an "Incluir" area
 * (the tags of the file as selectable chips and the Y / O segmented control), an "Excluir" area, the "Agrupar por tag"
 * switch and the single accent button "Aplicar filtro" (ADR-153). Nothing is applied until that button: [onApply] then
 * receives the filter built from the selection and the group mode, and the owner closes the sheet. A tag is in at most
 * one of the two areas: choosing it in one takes it out of the other, and choosing it again unselects it.
 *
 * [available] are the tags of the file, in the order they are shown (ADR-151); the selection starts from [current] and
 * [grouped]. A tag of [current] that is no longer in [available] is neither shown nor applied (spec 09 section 6).
 * The selection survives a configuration change. The options are the shared [FilterOptions] and every choice follows
 * the rules of [FilterSelection], the same ones as the inline filter of the sidebar (spec 17 section 3.3, ADR-224). The sheet grows from [origin], the corner of the control that opened it
 * (the bottom end by default, the bottom start with "Modo zurdo", D-11); its position and size never change.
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
    origin: TransformOrigin = PlusOrigin,
) {
    var included by rememberSaveable { mutableStateOf(current.included.map { it.normalized() }) }
    var excluded by rememberSaveable { mutableStateOf(current.excluded.map { it.normalized() }) }
    var combiner by rememberSaveable { mutableStateOf(current.combiner) }
    var group by rememberSaveable { mutableStateOf(grouped) }
    val selection = FilterSelection(included, excluded, combiner, group)

    // Every choice goes through the shared rules of FilterSelection, the same ones as the inline filter (ADR-224).
    fun update(next: FilterSelection) {
        included = next.included
        excluded = next.excluded
        combiner = next.combiner
        group = next.grouped
    }

    // Reads the saved values themselves, so a tap right after a choice applies that choice.
    fun apply() {
        onApply(FilterSelection(included, excluded, combiner, group).toFilter(available), group)
    }

    GlassSheet(title = APPLY_FILTER_LABEL, visible = visible, origin = origin, onDismiss = onDismiss, modifier = modifier) {
        FilterOptions(
            available = available,
            selection = selection,
            tagColor = tagColor,
            onChange = ::update,
            includeTagPrefix = FILTER_INCLUDE_TAG_PREFIX,
            excludeTagPrefix = FILTER_EXCLUDE_TAG_PREFIX,
            groupTag = FILTER_GROUP_TAG,
        )
        ConfirmButton(
            label = APPLY_FILTER_LABEL,
            enabled = true,
            onClick = ::apply,
            modifier = Modifier.padding(top = Spacing.lg),
            buttonModifier = Modifier.testTag(FILTER_APPLY_TAG),
        )
    }
}

