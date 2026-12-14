package dev.tonatiuham.dotmark.ui.lists

import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver

/** Test semantics: the key of the list item whose fill flashes, on that item, while its flash runs. */
internal val HighlightedRow = SemanticsPropertyKey<String>("HighlightedRow")
internal var SemanticsPropertyReceiver.highlightedRow by HighlightedRow
