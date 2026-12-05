package dev.tonatiuham.dotmark.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.tonatiuham.dotmark.data.FileRepository
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.domain.projection.FormatProblemList
import dev.tonatiuham.dotmark.domain.projection.FormatProblems
import dev.tonatiuham.dotmark.domain.projection.ListOptions
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.projection.ProjectedList
import dev.tonatiuham.dotmark.domain.projection.Projections
import dev.tonatiuham.dotmark.domain.projection.originalDateLabel
import dev.tonatiuham.dotmark.domain.settings.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Screen state holder; reaches the repository and the use cases only through [AppContainer] (ARCH-02). The current
 * screen and the menu state live here, so a configuration change (fold or unfold) keeps them (D-05). The projection
 * of the current screen is derived from each new `Loaded` model and from the stored settings off the main thread
 * (T-04-19); `combine` over StateFlows keeps only the latest values, so an older projection never replaces a newer
 * one.
 */
class AppViewModel(private val container: AppContainer) : ViewModel() {
    /** Exposed for the lifecycle binding that plan 04-22 adds to the root composable. */
    val repository: FileRepository = container.repository

    val repositoryState: StateFlow<RepositoryState> = container.repository.state

    private val _screen = MutableStateFlow<Screen>(Screen.Home)

    /** The screen being shown; the app always opens on [Screen.Home] (VIEW-01). */
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    private val _menuOpen = MutableStateFlow(false)

    /** Whether the screens menu is open. */
    val menuOpen: StateFlow<Boolean> = _menuOpen.asStateFlow()

    /**
     * The stored settings (spec 15), live: a change reaches the lists at once (SET-02). [AppSettings] defaults are the
     * value until the first read of the store.
     */
    val settings: StateFlow<AppSettings> = container.preferences.settings()
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    /**
     * The rows of the current entry screen, or null while the file is not loaded. [ListOptions.showNotes] follows the
     * stored "Mostrar notas en las listas" setting; the projection runs off the main thread (T-04-19).
     */
    val current: StateFlow<ProjectedList?> = combine(container.repository.state, _screen, settings) { state, screen, settings ->
        if (state is RepositoryState.Loaded && screen is Screen.Entries) {
            Projections.forScreen(screen.list, state.model, ListOptions(showNotes = settings.showNotes))
        } else {
            null
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /**
     * The recent-done block of Pendientes (ADR-048, ADR-145): the newest `[x]` tasks, as many as the stored "Terminadas
     * recientes en el home" setting says. Null on every other screen and while the file is not loaded; an empty list
     * (N = 0 or no done task) shows neither the block nor "Ver todas".
     */
    val recentDone: StateFlow<ProjectedList?> = combine(container.repository.state, _screen, settings) { state, screen, settings ->
        if (state is RepositoryState.Loaded && screen == Screen.Home) {
            Projections.recentDone(state.model, settings.recentDoneCount)
        } else {
            null
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /**
     * The most recent projection that was not null: while the repository is `Loading` the root shows it under the
     * progress bar instead of a blank screen (UI-SPEC "First-use and state screens").
     */
    val lastContent: StateFlow<ProjectedList?> = current.filterNotNull()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** The names of the `.sync-conflict` files next to the active file (SC-04); the banner follows it live. */
    val conflictFiles: StateFlow<List<String>> = container.repository.conflictFiles

    /** The format problems of the loaded file (spec 03 section 3.9), or null while it is not loaded. */
    val formatProblems: StateFlow<FormatProblemList?> = container.repository.state
        .map { state -> if (state is RepositoryState.Loaded) FormatProblems.of(state.model) else null }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _formatListOpen = MutableStateFlow(false)

    /** Whether the format-problem list is open; plan 04-14 renders it. */
    val formatListOpen: StateFlow<Boolean> = _formatListOpen.asStateFlow()

    private val _editRow = MutableStateFlow<EntryRow?>(null)

    /** The row whose edit sheet was requested (tap on its body); plan 04-14 renders the sheet. */
    val editRow: StateFlow<EntryRow?> = _editRow.asStateFlow()

    /** The date label under an entry (ADR-147): the heading text, with the year only when it is not this year's. */
    fun dateLabel(date: LocalDate): String = originalDateLabel(date, container.clock.today())

    /** "Ver todas" of the recent-done block opens Terminadas (VIEW-03). */
    fun showAll() = navigate(Screen.Entries(ListScreen.TERMINADAS))

    fun openFormatList() {
        _formatListOpen.value = true
    }

    fun closeFormatList() {
        _formatListOpen.value = false
    }

    /** Tap on the body of [row]: stores it as the edit target. */
    fun openEdit(row: EntryRow) {
        _editRow.value = row
    }

    fun openMenu() {
        _menuOpen.value = true
    }

    fun closeMenu() {
        _menuOpen.value = false
    }

    /** Shows [screen] and closes the menu. */
    fun navigate(screen: Screen) {
        _screen.value = screen
        _menuOpen.value = false
    }

    /**
     * Back (UI-SPEC "Back behavior"): an open menu closes first, then any screen other than Pendientes returns to it.
     * Returns true when the back was consumed here, false when the app should leave.
     */
    fun onBack(): Boolean = when {
        _menuOpen.value -> {
            _menuOpen.value = false
            true
        }
        _screen.value != Screen.Home -> {
            _screen.value = Screen.Home
            true
        }
        else -> false
    }

    /** Tap on the circle of [row]; the action is built from the model [list] was projected from. */
    fun onCircleTap(list: ProjectedList, row: EntryRow) {
        viewModelScope.launch { container.taskUseCases.toggleDone(list.model, row.index) }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { AppViewModel(container) }
        }
    }
}
