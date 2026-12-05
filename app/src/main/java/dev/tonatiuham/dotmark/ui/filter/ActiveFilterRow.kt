package dev.tonatiuham.dotmark.ui.filter

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import dev.tonatiuham.dotmark.domain.tags.TagFilter

internal const val ACTIVE_FILTER_ROW_TAG = "activeFilterRow"

/** Skeleton so the tests of plan 04-15 compile and fail on their assertions; replaced by the implementation. */
@Composable
fun ActiveFilterRow(
    filter: TagFilter,
    tagColor: (String) -> Color,
    onChange: (TagFilter) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) = Unit
