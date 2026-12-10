package dev.tonatiuham.dotmark.ui.ritual

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.tonatiuham.dotmark.data.FileRepository
import dev.tonatiuham.dotmark.data.PreferencesStore
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.TaskUseCases
import dev.tonatiuham.dotmark.domain.UseCaseResult
import dev.tonatiuham.dotmark.domain.ritual.RitualCard
import dev.tonatiuham.dotmark.domain.ritual.ritualQueue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the user decides about the card of the ritual (spec 10 section 3 step 4). There is no skip (ADR-059). */
enum class Decision { MIGRATE, CANCEL, DONE }

/** Where the ritual is. [Active] holds the card on screen, always the first of the queue. */
sealed interface RitualPhase {
    /** Not entered, or entered and still waiting for the file to load. */
    data object Inactive : RitualPhase

    /** Entered and there was no earlier first-level pending task: "No hay pendientes anteriores" (spec 10 section 6). */
    data object Empty : RitualPhase

    data class Active(val card: RitualCard) : RitualPhase

    /** The queue ran out during the ritual (spec 10 section 3 step 7). */
    data object Completed : RitualPhase
}

/** Things the root reacts to once. */
sealed interface RitualEvent {
    /** The queue ran out: the root returns to Pendientes with the closing message. */
    data object Completed : RitualEvent
}

/**
 * The migration ritual (spec 10, RIT-01, RIT-02). The queue is never stored: it is [ritualQueue] over the loaded model,
 * so every decision (a write through [TaskUseCases]), every undo and every external change shows up as a new queue, and
 * leaving midway needs no bookkeeping (ADR-093, ADR-149). The ritual date goes to the preferences, never to the `.md`
 * file (ADR-093): it is stored when the ritual ends empty or completed, and by nothing else.
 */
class RitualViewModel(
    repository: FileRepository,
    private val taskUseCases: TaskUseCases,
    private val preferences: PreferencesStore,
    private val clock: Clock,
) : ViewModel() {
    /** The queue of the loaded file, or null while the file is not loaded (so an empty queue means "nothing to review"). */
    private val loadedQueue: StateFlow<List<RitualCard>?> = repository.state
        .map { state -> if (state is RepositoryState.Loaded) ritualQueue(state.model, clock.today()) else null }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** The ritual queue, newest first (empty while the file is not loaded). */
    val queue: StateFlow<List<RitualCard>> = loadedQueue
        .map { it ?: emptyList() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _entered = MutableStateFlow(false)

    /** The last opening [start] began. */
    private var opening = 0

    private val _ended = MutableStateFlow<RitualPhase?>(null)
    private val _busy = MutableStateFlow(false)

    /** Whether the queue held a card since the ritual was entered: tells a completed ritual from an empty one. */
    private var sawCards = false

    /**
     * The card whose decision was written (or needed no write) last. The queue behind the screen is derived from the new
     * model a moment later, so the same card can be tapped again meanwhile: that second decision is ignored, because it
     * would be built from the old model and would only report a discard that never happened (review WR-04).
     */
    private var lastDecided: RitualCard? = null

    /** True while the write of a decision runs: every decision control is disabled meanwhile (T-04-28). */
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    /** The phase: [RitualPhase.Active] shows the first card of [queue]; it follows the file, not a stored position. */
    val phase: StateFlow<RitualPhase> = combine(loadedQueue, _entered, _ended) { queue, entered, ended ->
        when {
            !entered -> RitualPhase.Inactive
            ended != null -> ended
            queue.isNullOrEmpty() -> RitualPhase.Inactive
            else -> RitualPhase.Active(queue.first())
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, RitualPhase.Inactive)

    private val _results = MutableSharedFlow<UseCaseResult>(extraBufferCapacity = RESULT_BUFFER)

    /** Every use case result of a decision, in order; the root maps them like the results of the lists (notices, banners). */
    val results: SharedFlow<UseCaseResult> = _results.asSharedFlow()

    private val _events = MutableSharedFlow<RitualEvent>(extraBufferCapacity = RESULT_BUFFER)

    /** One-shot events; [RitualEvent.Completed] always comes after the result of the decision that emptied the queue. */
    val events: SharedFlow<RitualEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            combine(loadedQueue, _entered) { queue, entered -> if (entered) queue else null }
                .collect { queue -> advance(queue) }
        }
    }

    /**
     * Enters the ritual. When the loaded file has no earlier first-level pending task the phase is [RitualPhase.Empty]
     * and today is stored as the ritual date (spec 10 section 6). When already entered the ritual goes on as it was, of the
     * opening that begins now. Returns that opening, for [exit].
     */
    fun start(): Int {
        opening++
        if (_entered.value) return opening
        _ended.value = null
        lastDecided = null
        sawCards = loadedQueue.value?.isNotEmpty() == true
        _entered.value = true
        return opening
    }

    /**
     * "Salir" and back: leaves the ritual. It writes nothing and stores no date (spec 10 section 6, ADR-093). Given an
     * [opening] it leaves only that one: whoever began it and goes late does not end the one that came after.
     */
    fun exit(opening: Int = this.opening) {
        if (opening != this.opening) return
        _entered.value = false
        _ended.value = null
    }

    /**
     * Writes the decision about [card] at once through the anchored task use cases (spec 10 section 3 step 4). One
     * decision runs at a time: a call while another write runs is ignored. A call before [start] or after [exit]
     * writes nothing. Every [UseCaseResult] goes to [results], so a write that was discarded or failed is reported and
     * the task stays in (or leaves) the queue according to the file.
     */
    fun decide(card: RitualCard, decision: Decision) {
        if (!_entered.value) return
        if (lastDecided?.let { it.model === card.model && it.index == card.index } == true) return
        if (!_busy.compareAndSet(expect = false, update = true)) return
        viewModelScope.launch {
            try {
                val result = when (decision) {
                    Decision.MIGRATE -> taskUseCases.migrate(card.model, card.index)
                    Decision.CANCEL -> taskUseCases.cancel(card.model, card.index)
                    Decision.DONE -> taskUseCases.toggleDone(card.model, card.index)
                }
                if (result is UseCaseResult.Done) lastDecided = card
                _results.emit(result)
            } finally {
                _busy.value = false
            }
        }
    }

    /**
     * Ends the ritual when the loaded queue is empty: [RitualPhase.Completed] if it held cards since the entry, else
     * [RitualPhase.Empty]; both store today as the ritual date (spec 10 sections 3 and 6). A decision in flight is
     * waited for, so its result always reaches [results] before [RitualEvent.Completed].
     */
    private suspend fun advance(queue: List<RitualCard>?) {
        if (queue == null || _ended.value != null) return
        if (queue.isNotEmpty()) {
            sawCards = true
            return
        }
        _busy.first { !it }
        // The file may have changed while the write finished: look again at what is there now.
        val now = loadedQueue.value
        if (!_entered.value || _ended.value != null || now == null || now.isNotEmpty()) return
        val ending = if (sawCards) RitualPhase.Completed else RitualPhase.Empty
        preferences.setLastRitualDate(clock.today())
        _ended.value = ending
        if (ending == RitualPhase.Completed) _events.emit(RitualEvent.Completed)
    }

    companion object {
        private const val RESULT_BUFFER = 64

        fun factory(container: AppContainer) = viewModelFactory {
            initializer {
                RitualViewModel(container.repository, container.taskUseCases, container.preferences, container.clock)
            }
        }
    }
}
