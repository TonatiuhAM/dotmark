package dev.tonatiuham.dotmark.ui.ritual

import androidx.lifecycle.ViewModel
import dev.tonatiuham.dotmark.data.FileRepository
import dev.tonatiuham.dotmark.data.PreferencesStore
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.TaskUseCases
import dev.tonatiuham.dotmark.domain.UseCaseResult
import dev.tonatiuham.dotmark.domain.ritual.RitualCard
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

enum class Decision { MIGRATE, CANCEL, DONE }

sealed interface RitualPhase {
    data object Inactive : RitualPhase

    data object Empty : RitualPhase

    data class Active(val card: RitualCard) : RitualPhase

    data object Completed : RitualPhase
}

sealed interface RitualEvent {
    data object Completed : RitualEvent
}

/** RED skeleton: the API of the ritual with no behavior yet. */
class RitualViewModel(
    repository: FileRepository,
    taskUseCases: TaskUseCases,
    preferences: PreferencesStore,
    clock: Clock,
) : ViewModel() {
    val queue: StateFlow<List<RitualCard>> = MutableStateFlow(emptyList())
    val busy: StateFlow<Boolean> = MutableStateFlow(false)
    val phase: StateFlow<RitualPhase> = MutableStateFlow(RitualPhase.Inactive)
    val results: SharedFlow<UseCaseResult> = MutableSharedFlow()
    val events: SharedFlow<RitualEvent> = MutableSharedFlow()

    fun start() = Unit

    fun exit() = Unit

    fun decide(card: RitualCard, decision: Decision) = Unit
}
