package dev.tonatiuham.dotmark.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.tonatiuham.dotmark.data.FileRepository
import dev.tonatiuham.dotmark.core.action.ActionWarning
import dev.tonatiuham.dotmark.core.action.DiscardInfo
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.UndoKind
import dev.tonatiuham.dotmark.domain.UseCaseResult
import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.domain.projection.FormatProblemList
import dev.tonatiuham.dotmark.domain.projection.FormatProblems
import dev.tonatiuham.dotmark.domain.projection.ListOptions
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.projection.ProjectedList
import dev.tonatiuham.dotmark.domain.projection.Projections
import dev.tonatiuham.dotmark.domain.projection.RowKind
import dev.tonatiuham.dotmark.domain.projection.originalDateLabel
import dev.tonatiuham.dotmark.domain.settings.AppSettings
import dev.tonatiuham.dotmark.ui.components.SwipeAction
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
import kotlinx.coroutines.flow.update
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

    private val _overrides = MutableStateFlow<Map<String, RowOverride>>(emptyMap())

    /**
     * The optimistic state of the rows whose write is in flight, by row key (spec 06 section 6). It is applied over
     * [current] and [recentDone] (and so [lastContent]) before they are exposed, so a gesture updates the row at once.
     */
    val overrides: StateFlow<Map<String, RowOverride>> = _overrides.asStateFlow()

    private val projection = combine(container.repository.state, _screen, settings) { state, screen, settings ->
        if (state is RepositoryState.Loaded && screen is Screen.Entries) {
            screen.list to Projections.forScreen(screen.list, state.model, ListOptions(showNotes = settings.showNotes))
        } else {
            null
        }
    }

    /**
     * The rows of the current entry screen, or null while the file is not loaded. [ListOptions.showNotes] follows the
     * stored "Mostrar notas en las listas" setting; the projection runs off the main thread (T-04-19). The optimistic
     * [overrides] are applied on top of it.
     */
    val current: StateFlow<ProjectedList?> = combine(projection, _overrides) { projected, overrides ->
        projected?.let { (screen, list) -> applyOverrides(list, overrides, staysOn(screen)) }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /**
     * The recent-done block of Pendientes (ADR-048, ADR-145): the newest `[x]` tasks, as many as the stored "Terminadas
     * recientes en el home" setting says. Null on every other screen and while the file is not loaded; an empty list
     * (N = 0 or no done task) shows neither the block nor "Ver todas". A done row marked pending leaves the block at
     * once (optimistic [overrides]).
     */
    val recentDone: StateFlow<ProjectedList?> = combine(
        combine(container.repository.state, _screen, settings) { state, screen, settings ->
            if (state is RepositoryState.Loaded && screen == Screen.Home) {
                Projections.recentDone(state.model, settings.recentDoneCount)
            } else {
                null
            }
        },
        _overrides,
    ) { list, overrides -> list?.let { applyOverrides(it, overrides, staysInRecentDone) } }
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
     * Back (UI-SPEC "Back behavior"): an open "Ver qué pasó" panel closes first, then an open menu, then any screen
     * other than Pendientes returns to it. Returns true when the back was consumed here, false when the app should leave.
     */
    fun onBack(): Boolean = when {
        _discardOpen.value -> {
            _discardOpen.value = false
            true
        }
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

    /**
     * Tap on the circle of [row]; the action is built from the model [list] was projected from (Pitfall 3). The row
     * changes at once and returns to its previous state when the outcome is anything but a write (spec 06 section 6).
     */
    fun onCircleTap(list: ProjectedList, row: EntryRow) {
        val task = row.kind as? RowKind.Task ?: return
        val next = if (task.state == TaskState.DONE) TaskState.PENDING else TaskState.DONE
        perform(list, row, RowKind.Task(next)) { container.taskUseCases.toggleDone(list.model, row.index) }
    }

    /** A completed swipe of [row] (D-06): migrate, un-migrate, cancel or un-cancel, with the same optimistic update. */
    fun onSwipe(list: ProjectedList, row: EntryRow, action: SwipeAction) {
        val useCases = container.taskUseCases
        when (action) {
            SwipeAction.MIGRATE ->
                perform(list, row, RowKind.Task(TaskState.MIGRATED)) { useCases.migrate(list.model, row.index) }
            SwipeAction.UNMIGRATE ->
                perform(list, row, RowKind.Task(TaskState.PENDING)) { useCases.unmigrate(list.model, row.index) }
            SwipeAction.CANCEL ->
                perform(list, row, RowKind.Task(TaskState.CANCELLED)) { useCases.cancel(list.model, row.index) }
            SwipeAction.UNCANCEL ->
                perform(list, row, RowKind.Task(TaskState.PENDING)) { useCases.uncancel(list.model, row.index) }
        }
    }

    /**
     * Sets the optimistic [kind] of [row], runs [call] and maps its result. After a write the override stays until the
     * projection of the new model replaces it (it only applies to the model it was set against); every other result
     * removes it at once, so the row returns to its previous state (T-04-22).
     */
    private fun perform(list: ProjectedList, row: EntryRow, kind: RowKind, call: suspend () -> UseCaseResult) {
        val override = RowOverride(kind, list.model)
        _overrides.update { current -> current.filterValues { it.model === list.model } + (row.key to override) }
        viewModelScope.launch {
            val result = call()
            handle(result)
            if (result !is UseCaseResult.Done || currentModel() === list.model) removeOverride(row.key, override)
        }
    }

    private fun currentModel() = (container.repository.state.value as? RepositoryState.Loaded)?.model

    private fun removeOverride(key: String, override: RowOverride) {
        _overrides.update { current -> if (current[key] === override) current - key else current }
    }

    private val _notice = MutableStateFlow<Notice?>(null)

    /** The undo or message notice being shown, or null. Every new notice has its own id, so it restarts the timeout. */
    val notice: StateFlow<Notice?> = _notice.asStateFlow()

    private var noticeSequence = 0L

    private val _discard = MutableStateFlow<DiscardInfo?>(null)

    /** The data of the last write the pipeline discarded; non-null shows the "No se aplicó el cambio" banner. */
    val discard: StateFlow<DiscardInfo?> = _discard.asStateFlow()

    private val _discardOpen = MutableStateFlow(false)

    /** Whether the "Ver qué pasó" panel is open. */
    val discardOpen: StateFlow<Boolean> = _discardOpen.asStateFlow()

    /** "Ver qué pasó": opens the panel over the last discarded write. */
    fun openDiscard() {
        if (_discard.value != null) _discardOpen.value = true
    }

    /** Closes the panel; the banner stays (no spec says when it goes away). */
    fun closeDiscard() {
        _discardOpen.value = false
    }

    /** Removes the banner and closes the panel. */
    fun dismissDiscard() {
        _discard.value = null
        _discardOpen.value = false
    }

    /** "Deshacer" of the notice: undoes the newest entry and shows what the result asks for (D-08, D-09). */
    fun onUndo() {
        _notice.value = null
        viewModelScope.launch { handle(container.taskUseCases.undo()) }
    }

    /**
     * The notice timed out: it hides and the undo stack is not touched (D-09). A message that carries the next undo
     * entry (after a discarded undo) is followed by the offer of that entry.
     */
    fun onNoticeTimeout() {
        val shown = _notice.value
        _notice.value = (shown as? Notice.Message)?.next?.let { Notice.Undo(it, ++noticeSequence) }
    }

    /**
     * Maps a use case result exhaustively. `RepositoryEvent.ActionDiscarded` is deliberately not observed: the
     * [UseCaseResult.Warn] of the same write already carries the discard, so observing the event would show a second
     * notice for one write (review IN-01).
     */
    private fun handle(result: UseCaseResult) {
        when (result) {
            is UseCaseResult.Done -> {
                result.offerUndo?.let { _notice.value = Notice.Undo(it, ++noticeSequence) }
                if (ActionWarning.COPY_KEPT in result.warnings) showMessage(COPY_KEPT_TEXT)
            }
            is UseCaseResult.Warn -> _discard.value = result.info
            is UseCaseResult.UndoDiscarded -> showMessage(UNDO_DISCARDED_TEXT, next = result.next)
            is UseCaseResult.RolledBack -> showMessage(WRITE_FAILED_TEXT)
            UseCaseResult.NotReady -> Unit
        }
    }

    private fun showMessage(text: String, next: UndoKind? = null) {
        _notice.value = Notice.Message(text, ++noticeSequence, next)
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { AppViewModel(container) }
        }
    }
}

/**
 * A notice at the bottom start of the screen. [id] is unique per notice, so a notice with the same text as the one
 * before still restarts its timeout.
 */
sealed interface Notice {
    val id: Long

    /** The text of [kind] with "Deshacer" for the newest undo entry (D-07, D-08). */
    data class Undo(val kind: UndoKind, override val id: Long) : Notice

    /** A message without action; [next], when set, is the undo entry offered once it times out (D-08). */
    data class Message(val text: String, override val id: Long, val next: UndoKind? = null) : Notice
}

/** The text before "Deshacer" (UI-SPEC "Copywriting Contract"). */
fun UndoKind.noticeText(): String = when (this) {
    UndoKind.COMPLETED -> "Tarea completada"
    UndoKind.MIGRATED -> "Tarea migrada"
    UndoKind.CANCELLED -> "Tarea cancelada"
    UndoKind.DELETED -> "Entrada borrada"
}

internal const val WRITE_FAILED_TEXT = "No se pudo guardar el cambio. El archivo no se modificó."
internal const val UNDO_DISCARDED_TEXT = "No se pudo deshacer: esas líneas cambiaron por fuera."
internal const val COPY_KEPT_TEXT = "La copia ya se modificó, así que se dejó como está."
