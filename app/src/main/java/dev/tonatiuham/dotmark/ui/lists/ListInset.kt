package dev.tonatiuham.dotmark.ui.lists

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.ui.layout.ThumbSide
import dev.tonatiuham.dotmark.ui.nav.NavForm

/**
 * The controls inset of list content (spec 17 §3.6): [start] on the left, [end] on the right (absolute, as [ThumbSide] is).
 * A row takes [end] on its text only and [start] on its whole content, the "Marcar como hecha" circle included (ADR-233);
 * any other list item but the title takes both on its whole content (ADR-232 (b)). Backgrounds and swipes are never inset.
 */
data class ListInset(val start: Dp, val end: Dp) {
    companion object {
        /** No inset: two panes, and any row composed on its own. */
        val None = ListInset(0.dp, 0.dp)
    }
}

/**
 * The [inset] around the whole content of a list item that is not a row (ADR-232 (b)): the active-filter chip row, a group
 * header, "Ver todas" and the empty states. None of them draws a background of its own, so nothing reaches the edge less.
 */
fun Modifier.listInset(inset: ListInset): Modifier = padding(start = inset.start, end = inset.end)

/** The inset that keeps list content clear of the floating capsule and circles on one pane (D14, ADR-230 R-5, ADR-234). */
internal val ControlsTextInset = 76.dp

/**
 * The inset of the list content for [form] and [thumbSide] (spec 17 §3.6): on one pane 76 dp on the thumb side, where the
 * capsule and the circles float, the end when right-handed and the start when left-handed (ADR-233); on two panes nothing
 * floats over the content list, so no inset (UI-SPEC "Content pane list"). It never depends on a row's position or on
 * scrolling, so the text re-wraps only when the form or the handedness changes (ADR-230 R-5).
 */
fun listInsetFor(form: NavForm, thumbSide: ThumbSide): ListInset =
    when (form) {
        NavForm.SIDEBAR -> ListInset.None
        NavForm.ONE_PANE -> when (thumbSide) {
            ThumbSide.End -> ListInset(start = 0.dp, end = ControlsTextInset)
            ThumbSide.Start -> ListInset(start = ControlsTextInset, end = 0.dp)
        }
    }
