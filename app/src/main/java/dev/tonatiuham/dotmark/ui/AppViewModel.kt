package dev.tonatiuham.dotmark.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.tonatiuham.dotmark.data.FileRepository
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.domain.projection.ListOptions
import dev.tonatiuham.dotmark.domain.projection.ProjectedList
import dev.tonatiuham.dotmark.domain.projection.Projections
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Screen state holder; reaches the repository and the use cases only through [AppContainer] (ARCH-02). The current
 * screen and the menu state live here, so a configuration change (fold or unfold) keeps them (D-05). The projection
 * of the current screen is derived from each new `Loaded` model off the main thread (T-04-19); `combine` over
 * StateFlows keeps only the latest pair, so an older projection never replaces a newer one.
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
     * The rows of the current entry screen, or null while the file is not loaded. Plan 04-12 replaces the default
     * [ListOptions] with the stored settings.
     */
    val current: StateFlow<ProjectedList?> = combine(container.repository.state, _screen) { state, screen ->
        if (state is RepositoryState.Loaded && screen is Screen.Entries) {
            Projections.forScreen(screen.list, state.model, ListOptions())
        } else {
            null
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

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
