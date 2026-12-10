package dev.tonatiuham.dotmark.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import dev.tonatiuham.dotmark.ui.morph.LocalMorphHost
import dev.tonatiuham.dotmark.ui.morph.MorphHostState
import dev.tonatiuham.dotmark.ui.morph.MorphKey
import java.time.LocalDate

/**
 * The view of a [day] that came out of its cell of the calendar (spec 18 section 3.4 row 13), over the lists until it is
 * left. [onLeave] is "Atrás", which takes it back to the cell, and says whether it was left; [onReturn] opens it again as it
 * closes.
 */
class GrownDay(val day: Screen.Day, val onLeave: () -> Boolean, val onReturn: () -> Unit)

/**
 * A tap on the day [date] of the calendar: its view grows out of the cell, or goes back to it if it was still growing. Any
 * other way to a day only fades (ADR-231).
 */
internal fun AppViewModel.onDayTapped(date: LocalDate, host: MorphHostState?) {
    val day = Screen.Day(date)
    if (screen.value == day) {
        host?.turnBack(MorphKey.Day(date))
        return
    }
    onDay(date)
    if (screen.value == day) host?.dayTapped(date)
}

/** The day that is [screen], if it is one that was tapped; after a fold it still is. */
@Composable
internal fun rememberGrownDay(viewModel: AppViewModel, screen: Screen.Listing): GrownDay? {
    val host = LocalMorphHost.current ?: return null
    val tapped = rememberSaveable { mutableStateOf<LocalDate?>(null) }
    return remember(viewModel, host, screen) {
        val day = screen as? Screen.Day
        tapped.value = day?.date?.takeIf { host.takeTapOn(it) || it == tapped.value }
        day?.takeIf { tapped.value != null }?.let {
            GrownDay(
                day = it,
                onLeave = {
                    viewModel.onBack()
                    viewModel.screen.value != it
                },
                onReturn = { viewModel.onDayTapped(it.date, host) },
            )
        }
    }
}
