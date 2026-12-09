package dev.tonatiuham.dotmark.ui.lists

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.ui.layout.ThumbSide
import dev.tonatiuham.dotmark.ui.nav.NavForm

/** The controls inset of list content: [start] on the left, [end] on the right (absolute, as [ThumbSide] is). */
data class ListInset(val start: Dp, val end: Dp) {
    companion object {
        /** No inset: two panes, and any row composed on its own. */
        val None = ListInset(0.dp, 0.dp)
    }
}

/** The inset that keeps list content clear of the floating capsule and circles on one pane (D14, ADR-230 R-5). */
internal val ControlsTextInset = 64.dp

/** RED stub of 05.1-11: no inset yet. */
fun listInsetFor(form: NavForm, thumbSide: ThumbSide): ListInset = ListInset.None
