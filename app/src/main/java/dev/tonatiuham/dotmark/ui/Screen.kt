package dev.tonatiuham.dotmark.ui

import dev.tonatiuham.dotmark.domain.projection.ListScreen
import java.time.LocalDate

/**
 * The screen the app shows (spec 14 section 3.2). There is no navigation library (UI-SPEC): the current screen is one
 * value held by `AppViewModel`. Plan 04-16 adds the ritual; plan 04-17 adds the settings screen.
 */
sealed interface Screen {
    /**
     * A screen that shows entry rows: one of the five lists or a single day. Each keeps its own tag filter and group mode
     * under its [viewKey] (spec 09 section 3.3 point 6).
     */
    sealed interface Listing : Screen {
        val viewKey: ViewKey
    }

    /** One of the five full-screen entry lists. */
    data class Entries(val list: ListScreen) : Listing {
        override val viewKey: ViewKey get() = ViewKey.OfList(list)
    }

    /**
     * One day of the file (D-01): every valid entry of [date] in file order, each styled by its own state. Not a filter on one
     * of the lists. Its tag filter is the single slot shared by every day ([ViewKey.OfDay], Q3).
     */
    data class Day(val date: LocalDate) : Listing {
        override val viewKey: ViewKey get() = ViewKey.OfDay
    }

    /** The full-screen migration ritual (spec 10): no capsule, no "+". Opened from the "Más" popover (spec 17 §3.2). */
    data object Ritual : Screen

    /** The full-screen settings (spec 15): opened from the Configuración circle or the sidebar's gear; back returns to where it was opened. */
    data object Settings : Screen

    companion object {
        /** Pendientes, the home screen: the app always opens on it (VIEW-01). */
        val Home: Entries = Entries(ListScreen.PENDIENTES)
    }
}

/**
 * What a filter and a group mode belong to: each of the five lists has its own, and every day view shares the one
 * [OfDay] slot (a filter applied on one day is the filter of the next, Q3).
 */
sealed interface ViewKey {
    data class OfList(val screen: ListScreen) : ViewKey

    data object OfDay : ViewKey
}

/**
 * Whether the filter of this view offers the day part (ADR-264 D-20): a list does; a day opened from «Fechas» is already one
 * day, so its filter has only tags and its slot never holds a day. The popover's host and the sidebar's host both ask this,
 * so the two surfaces cannot differ.
 */
val ViewKey.offersDays: Boolean get() = this is ViewKey.OfList

/** The Spanish name of a list, as shown in the screen title, the "Más" popover and "Pantallas" (spec 17 §3.2). */
fun ListScreen.displayName(): String = when (this) {
    ListScreen.PENDIENTES -> "Pendientes"
    ListScreen.TERMINADAS -> "Terminadas"
    ListScreen.MIGRADAS -> "Migradas"
    ListScreen.CANCELADAS -> "Canceladas"
    ListScreen.NOTAS -> "Notas"
}
