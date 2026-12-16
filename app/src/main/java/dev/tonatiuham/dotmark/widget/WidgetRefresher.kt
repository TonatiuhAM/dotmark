package dev.tonatiuham.dotmark.widget

import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.domain.projection.WidgetSnapshot
import dev.tonatiuham.dotmark.domain.projection.WidgetTasks
import dev.tonatiuham.dotmark.domain.settings.Accent
import dev.tonatiuham.dotmark.domain.settings.AppSettings
import dev.tonatiuham.dotmark.domain.settings.ThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Pushes the widget's current content to the launcher. In the app it is [WidgetDraw], which returns once the launcher has
 * the views ([dev.tonatiuham.dotmark.di.AppContainer.create]); the widget reads the state itself when it is drawn.
 */
fun interface WidgetUpdater {
    suspend fun refresh()
}

/**
 * [WidgetUpdater.refresh] with a failure dropped: nothing about it is shown to the user, and the next change, or the next
 * return to the app, pushes again. Cancellation still propagates.
 */
suspend fun WidgetUpdater.refreshOrSkip() {
    try {
        refresh()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        // dropped on purpose (see above)
    }
}

/**
 * Keeps the widget following the file while the process lives (WID-03, spec 12 §3 "Actualización", spec 04 §3.7,
 * research Pattern 4). Every write (the app's, the widget's, later the tile's and «Compartir»'s), every external reload,
 * every switch of the active file and every change of access goes through [state], so one collector covers them all. It
 * pushes one update for each change of what the widget shows: its content ([WidgetTasks.contentOf]) and the theme, the
 * accent and "mostrar notas" it is drawn with. A write that changes nothing the widget shows, and any other setting,
 * pushes nothing (research Pitfall 8).
 *
 * It only reacts inside the running process to changes that already happen: no service, no alarm, no periodic work, and
 * nothing at all once the process is gone (ADR-062, research A14). It never starts or re-reads the repository, so a render
 * cannot loop back into it. An update that fails is dropped and the next change pushes again; cancelling the scope ends it.
 *
 * While a widget row is being ticked ([ticking] is not empty), a change is left to the tick's final render, which always
 * runs once the row leaves the set and draws the file as it is then ([WidgetTick]). Pushed here, the tick's own write would
 * take the done glyph off the screen before its 250 ms (UI-SPEC P-7).
 */
class WidgetRefresher(
    private val state: Flow<RepositoryState>,
    private val settings: Flow<AppSettings>,
    private val updater: WidgetUpdater,
    private val today: () -> LocalDate,
    private val ticking: StateFlow<Set<String>> = MutableStateFlow(emptySet()),
) {
    /** What the widget is drawn from: its content, and the settings it shows. */
    private data class Shown(val content: WidgetSnapshot, val display: Display)

    /** The settings the widget's drawing depends on ("mostrar notas" changes the row keys, research Pitfall 6). */
    private data class Display(val themeMode: ThemeMode, val accent: Accent, val showNotes: Boolean)

    fun start(scope: CoroutineScope): Job = scope.launch {
        val display = settings.map { Display(it.themeMode, it.accent, it.showNotes) }.distinctUntilChanged()
        combine(state, display) { state, shown -> Shown(WidgetTasks.contentOf(state, shown.showNotes, today()), shown) }
            .distinctUntilChanged()
            .collect { if (ticking.value.isEmpty()) updater.refreshOrSkip() }
    }
}
