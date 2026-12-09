package dev.tonatiuham.dotmark.ui.nav

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.ui.Screen
import dev.tonatiuham.dotmark.ui.layout.ThumbSide

/** Test tag of every row of the "Más" popover. */
internal const val MORE_ENTRY_TAG = "moreEntry"

/** The spoken title of the popover: the name of the button that opens it (spec 17 §4.5). */
internal const val PANE_TITLE_MORE = "Más"

/** Test semantics: whether a popover row draws its icon in the active treatment. */
internal val MoreIconActive = SemanticsPropertyKey<Boolean>("MoreIconActive")
internal var SemanticsPropertyReceiver.moreIconActive by MoreIconActive

/** RED stub of plan 05.1-09: draws nothing until the GREEN commit. */
@Suppress("UNUSED_PARAMETER")
@Composable
fun MorePopover(
    visible: Boolean,
    shown: Screen,
    ritualDoneToday: Boolean,
    ritualEnabled: Boolean,
    thumbSide: ThumbSide,
    onSelect: (ListScreen) -> Unit,
    onRitual: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) = Unit
