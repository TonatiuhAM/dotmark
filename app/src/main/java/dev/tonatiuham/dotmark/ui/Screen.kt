package dev.tonatiuham.dotmark.ui

import dev.tonatiuham.dotmark.domain.projection.ListScreen

/**
 * The screen the app shows (spec 14 section 3.2). There is no navigation library (UI-SPEC): the current screen is one
 * value held by `AppViewModel`. Plan 04-16 adds the ritual; plan 04-17 adds the settings screen.
 */
sealed interface Screen {
    /** One of the five full-screen entry lists. */
    data class Entries(val list: ListScreen) : Screen

    /** The full-screen migration ritual (spec 10): no rail, no "+". Opened from the screens menu (spec 14 section 3.2). */
    data object Ritual : Screen

    /** The full-screen settings (spec 15): opened from the rail's Configuración button; back returns to where it was opened. */
    data object Settings : Screen

    companion object {
        /** Pendientes, the home screen: the app always opens on it (VIEW-01). */
        val Home: Entries = Entries(ListScreen.PENDIENTES)
    }
}

/** The Spanish name of a list, as shown in the screen title and the screens menu (spec 14 section 3.2). */
fun ListScreen.displayName(): String = when (this) {
    ListScreen.PENDIENTES -> "Pendientes"
    ListScreen.TERMINADAS -> "Terminadas"
    ListScreen.MIGRADAS -> "Migradas"
    ListScreen.CANCELADAS -> "Canceladas"
    ListScreen.NOTAS -> "Notas"
}
