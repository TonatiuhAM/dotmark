package dev.tonatiuham.dotmark.ui.filter

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import dev.tonatiuham.dotmark.domain.tags.TagFilter

internal const val FILTER_INCLUDE_TAG_PREFIX = "filterInclude:"
internal const val FILTER_EXCLUDE_TAG_PREFIX = "filterExclude:"
internal const val FILTER_GROUP_TAG = "filterGroup"
internal const val FILTER_APPLY_TAG = "filterApply"

/** Skeleton so the tests of plan 04-15 compile and fail on their assertions; replaced by the implementation. */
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
) = Unit
