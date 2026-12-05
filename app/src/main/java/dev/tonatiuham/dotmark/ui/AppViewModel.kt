package dev.tonatiuham.dotmark.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.tonatiuham.dotmark.data.FileRepository
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.domain.projection.ProjectedList
import dev.tonatiuham.dotmark.domain.projection.Projections
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Screen state holder; reaches the repository and the use cases only through [AppContainer] (ARCH-02). The
 * projection is derived from each new `Loaded` model off the main thread; `map` over a StateFlow keeps only the
 * latest model, so an older projection never replaces a newer one.
 */
class AppViewModel(private val container: AppContainer) : ViewModel() {
    /** Exposed for the lifecycle binding that plan 04-22 adds to the root composable. */
    val repository: FileRepository = container.repository

    val repositoryState: StateFlow<RepositoryState> = container.repository.state

    val pendientes: StateFlow<ProjectedList?> = container.repository.state
        .map { state -> if (state is RepositoryState.Loaded) Projections.pendientes(state.model) else null }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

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
