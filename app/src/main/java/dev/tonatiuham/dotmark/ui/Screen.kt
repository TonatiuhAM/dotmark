package dev.tonatiuham.dotmark.ui

import dev.tonatiuham.dotmark.domain.projection.ListScreen

/**
 * The screen the app shows (spec 14 section 3.2). There is no navigation library (UI-SPEC): the current screen is one
 * value held by `AppViewModel`. Plans 04-16 and 04-17 add the ritual and the settings screen.
 */
sealed interface Screen {
    /** One of the five full-screen entry lists. */
    data class Entries(val list: ListScreen) : Screen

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
