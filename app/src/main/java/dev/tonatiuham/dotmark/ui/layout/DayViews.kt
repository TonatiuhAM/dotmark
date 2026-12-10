package dev.tonatiuham.dotmark.ui.layout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.semantics.clearAndSetSemantics
import dev.tonatiuham.dotmark.ui.GrownDay
import dev.tonatiuham.dotmark.ui.Screen
import dev.tonatiuham.dotmark.ui.morph.MorphHostState
import dev.tonatiuham.dotmark.ui.morph.MorphKey
import dev.tonatiuham.dotmark.ui.morph.MorphKind
import dev.tonatiuham.dotmark.ui.morph.MorphSurface
import dev.tonatiuham.dotmark.ui.morph.MorphTokens

/** One view of a day over the lists. It is [open] until the day is left, and [shrinks] if it goes back to its cell. */
internal class DayView(var grown: GrownDay) {
    var open = true
    var shrinks = false

    val day: Screen.Day get() = grown.day
    val key: MorphKey get() = MorphKey.Day(day.date)
}

/**
 * The views of days over the lists, from the bottom up: the one that is shown, the one it opened over until it covers it,
 * and those that are still closing (spec 18 section 3.4 row 13).
 */
internal class DayViews(private val host: MorphHostState?) {
    private val views = mutableListOf<DayView>()

    /** What there is while the day shown is [grown], or while there is none. */
    fun follow(grown: GrownDay?): List<DayView> {
        if (grown == null) {
            views.forEach { it.open = false }
        } else {
            val view = views.find { it.day == grown.day }?.also { views.remove(it) } ?: DayView(grown)
            view.grown = grown
            if (!view.open) {
                view.open = true
                view.shrinks = false
            }
            views.add(view)
        }
        val shown = views.lastOrNull()?.takeIf { grown != null }
        val covers = shown != null && host?.isAtRest(shown.key) == true
        views.retainAll { it === shown || (!covers && host?.isShown(it.key) == true) }
        return views.toList()
    }
}

/** The [views] over the lists, each with the [list] of its day. What is under them gets no taps. */
@Composable
internal fun DaySurfaces(views: List<DayView>, list: @Composable (Screen.Day) -> Unit) {
    for (view in views) {
        key(view.day) {
            MorphSurface(
                key = view.key,
                open = view.open,
                kind = MorphKind.FullScreen,
                title = null,
                onDismiss = { view.shrinks = view.grown.onLeave() },
                onReopen = { view.grown.onReturn() },
                fades = { !view.shrinks },
            ) { list(view.day) }
        }
    }
}

/** The list under the view of the day [grown], if there is one: nothing reads it, and it is not drawn once it is covered. */
internal fun Modifier.underDay(grown: GrownDay?, host: MorphHostState?): Modifier {
    if (grown == null || host == null) return this
    val key = MorphKey.Day(grown.day.date)
    return drawWithContent { if (!host.isAtRest(key)) drawContent() }.clearAndSetSemantics { }
}

/** The controls over the lists: over the view of a day too while it [flies], which is over everything else. */
internal fun Modifier.overDay(flies: Boolean, host: MorphHostState?): Modifier =
    if (!flies || host == null) {
        this
    } else {
        with(host.sharedScope) { renderInSharedTransitionScopeOverlay(zIndexInOverlay = MorphTokens.CONTROLS_Z) }
    }
