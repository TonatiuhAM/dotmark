package dev.tonatiuham.dotmark.ui.layout

import androidx.compose.ui.graphics.TransformOrigin

/**
 * The side of the screen where the dominant thumb rests (spec 14 section 3.6): [End] for a right-handed user, [Start] with
 * "Modo zurdo" on. It is absolute left and right, not layout-direction aware (the app is Spanish only), and it is passed as
 * an explicit parameter to the shell, the screens menu, the ritual and the two-pane host, never through a
 * CompositionLocal. Only the controls the thumb reaches follow it; swipe directions, sheets, banners and titles do not (D-11).
 */
enum class ThumbSide { Start, End }

/** [ThumbSide.Start] when "Modo zurdo" is on, else [ThumbSide.End] (spec 15, `AppSettings.leftHanded`). */
fun thumbSideOf(leftHanded: Boolean): ThumbSide = if (leftHanded) ThumbSide.Start else ThumbSide.End

/** The bottom corner of the "+" on this side, which a sheet opened from it grows from: `(1, 1)` at the end, `(0, 1)` at the start. */
fun ThumbSide.plusOrigin(): TransformOrigin =
    when (this) {
        ThumbSide.End -> TransformOrigin(1f, 1f)
        ThumbSide.Start -> TransformOrigin(0f, 1f)
    }

/** The other side: where the rail of the inner screen sits, across the two panes from the "+" (C-04, ADR-211). */
fun ThumbSide.opposite(): ThumbSide =
    when (this) {
        ThumbSide.End -> ThumbSide.Start
        ThumbSide.Start -> ThumbSide.End
    }

/**
 * The corner the filter sheet grows from. On the outer screen the rail is by the "+", so it is the "+" corner. On the inner screen
 * ([railInPanel]) the rail is in the navigation panel, across the content pane from the "+", and the sheet grows from the content
 * pane's corner nearest the rail (R3, ADR-212): the [opposite] side's bottom corner.
 */
fun ThumbSide.filterOrigin(railInPanel: Boolean): TransformOrigin =
    (if (railInPanel) opposite() else this).plusOrigin()
