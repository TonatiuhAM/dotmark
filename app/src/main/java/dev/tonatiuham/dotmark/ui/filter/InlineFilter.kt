package dev.tonatiuham.dotmark.ui.filter

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import dev.tonatiuham.dotmark.domain.tags.TagFilter

/** Signature-only stub for the RED step of 05.1-03 Task 2; the GREEN commit fills it in. */
internal const val NAV_FILTERS_TAG = "navFilters"
internal const val INLINE_INCLUDE_TAG_PREFIX = "inlineInclude:"
internal const val INLINE_EXCLUDE_TAG_PREFIX = "inlineExclude:"
internal const val INLINE_GROUP_TAG = "inlineGroup"
internal const val LABEL_FILTERS = "Filtros"
internal const val STATE_COLLAPSED = "Plegado"
internal const val STATE_EXPANDED = "Desplegado"

@Suppress("UNUSED_PARAMETER")
@Composable
internal fun InlineFilter(
    available: List<String>,
    filter: TagFilter,
    grouped: Boolean,
    filterActive: Boolean,
    enabled: Boolean,
    tagColor: (String) -> Color,
    onChange: (TagFilter, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
}
