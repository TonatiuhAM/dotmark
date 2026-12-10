package dev.tonatiuham.dotmark.ui.morph

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.tonatiuham.dotmark.ui.sheets.GlassSheet
import dev.tonatiuham.dotmark.ui.sheets.SheetOrigin

/** What a surface opens as (spec 18 section 3.2). */
internal enum class MorphKind { Panel }

/** The destination of an opening. */
@Composable
internal fun MorphSurface(
    key: MorphKey,
    open: Boolean,
    kind: MorphKind,
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    GlassSheet(title, open, SheetOrigin, onDismiss, modifier, content = content)
}
