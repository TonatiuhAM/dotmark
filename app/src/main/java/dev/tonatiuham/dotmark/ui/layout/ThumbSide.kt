package dev.tonatiuham.dotmark.ui.layout

/**
 * The side of the screen where the dominant thumb rests (spec 14 section 3.6): [End] for a right-handed user, [Start] with
 * "Modo zurdo" on. It is absolute left and right, not layout-direction aware (the app is Spanish only), and it is passed as
 * an explicit parameter to the shell, the "Más" popover, the ritual and the two-pane host, never through a
 * CompositionLocal. Only the controls the thumb reaches follow it; swipe directions, sheets, banners and titles do not (D-11).
 */
enum class ThumbSide { Start, End }

/** [ThumbSide.Start] when "Modo zurdo" is on, else [ThumbSide.End] (spec 15, `AppSettings.leftHanded`). */
fun thumbSideOf(leftHanded: Boolean): ThumbSide = if (leftHanded) ThumbSide.Start else ThumbSide.End
