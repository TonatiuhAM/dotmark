package dev.tonatiuham.dotmark.ui.nav

import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.ui.Screen

/**
 * The form the navigation controls take (spec 17 §3.2, §3.3): the capsule of one pane or the sidebar of two panes. It is
 * derived from the window size through the pane layout (ADR-195), never chosen by the user.
 */
enum class NavForm { ONE_PANE, SIDEBAR }

/**
 * The place of [screen] in the order of [form], which decides the way the list slides (spec 17 §4.3, R-4, ADR-230): on one
 * pane Pendientes, Notas, Terminadas, then the "Más" options Migradas, Canceladas and Ritual; on the sidebar the order of
 * the "Pantallas" rows, Pendientes, Terminadas, Migradas, Canceladas, Notas and Ritual. Null for a screen that is not a
 * section (a day view, the settings).
 */
fun slideRank(screen: Screen, form: NavForm): Int? = when (form) {
    NavForm.ONE_PANE -> when (screen) {
        is Screen.Entries -> when (screen.list) {
            ListScreen.PENDIENTES -> 0
            ListScreen.NOTAS -> 1
            ListScreen.TERMINADAS -> 2
            ListScreen.MIGRADAS -> 3
            ListScreen.CANCELADAS -> 4
        }
        Screen.Ritual -> 5
        is Screen.Day, Screen.Settings -> null
    }
    NavForm.SIDEBAR -> when (screen) {
        is Screen.Entries -> when (screen.list) {
            ListScreen.PENDIENTES -> 0
            ListScreen.TERMINADAS -> 1
            ListScreen.MIGRADAS -> 2
            ListScreen.CANCELADAS -> 3
            ListScreen.NOTAS -> 4
        }
        Screen.Ritual -> 5
        is Screen.Day, Screen.Settings -> null
    }
}

/** The "Más" segment of the capsule, the last of its four (spec 17 §3.2). */
private const val MORE_SEGMENT = 3

/**
 * The segment or row the pill sits on for [screen] in [form], or null when there is no pill (a day view, the settings;
 * spec 17 §3.5). On one pane Migradas, Canceladas and the ritual all put the pill on "Más" (D9, ADR-232); on the sidebar
 * every section has its own row, so the slot is the rank.
 */
fun pillSlot(screen: Screen, form: NavForm): Int? {
    val rank = slideRank(screen, form) ?: return null
    return if (form == NavForm.ONE_PANE) minOf(rank, MORE_SEGMENT) else rank
}

/** How the content changes from one screen to another (spec 17 §4.3, ADR-231). */
enum class SectionMotion {
    /** Going to a section lower in the form shown: the new list enters from below. */
    SLIDE_FROM_BELOW,

    /** Going to a section higher in the form shown: the new list enters from above. */
    SLIDE_FROM_ABOVE,

    /** A change to or from a screen that is not a section: `motion.fade`. */
    FADE,

    /** Any change with reduce motion on: `motion.fade.reduced`. */
    FADE_REDUCED,
}

/**
 * The motion of a change from [from] to [to] on [form]: with [reduceMotion] always the reduced fade; between two sections a
 * slide whose way follows [slideRank]; otherwise (a screen that is not a section, or the same screen) a fade.
 */
fun sectionMotion(from: Screen, to: Screen, form: NavForm, reduceMotion: Boolean): SectionMotion {
    if (reduceMotion) return SectionMotion.FADE_REDUCED
    val fromRank = slideRank(from, form)
    val toRank = slideRank(to, form)
    return when {
        fromRank == null || toRank == null || fromRank == toRank -> SectionMotion.FADE
        toRank > fromRank -> SectionMotion.SLIDE_FROM_BELOW
        else -> SectionMotion.SLIDE_FROM_ABOVE
    }
}
