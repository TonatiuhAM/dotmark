package dev.tonatiuham.dotmark.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.tonatiuham.dotmark.data.FileRepository
import dev.tonatiuham.dotmark.data.RecentFile
import dev.tonatiuham.dotmark.core.action.ActionWarning
import dev.tonatiuham.dotmark.core.action.DiscardInfo
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.core.writer.FixBatch
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.HeadingFixPreview
import dev.tonatiuham.dotmark.domain.UndoKind
import dev.tonatiuham.dotmark.domain.entryInputProblem
import dev.tonatiuham.dotmark.domain.UseCaseResult
import dev.tonatiuham.dotmark.domain.projection.DayFilter
import dev.tonatiuham.dotmark.domain.projection.DaySection
import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.domain.projection.FormatProblem
import dev.tonatiuham.dotmark.domain.projection.FormatProblemList
import dev.tonatiuham.dotmark.domain.projection.FormatProblems
import dev.tonatiuham.dotmark.domain.projection.ListOptions
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.projection.homeBlocks
import dev.tonatiuham.dotmark.domain.projection.MonthGroup
import dev.tonatiuham.dotmark.domain.projection.ProjectedList
import dev.tonatiuham.dotmark.domain.projection.ProblemKind
import dev.tonatiuham.dotmark.domain.projection.Projections
import dev.tonatiuham.dotmark.domain.projection.applyDayFilter
import dev.tonatiuham.dotmark.domain.projection.resolve
import dev.tonatiuham.dotmark.domain.projection.daySections
import dev.tonatiuham.dotmark.domain.projection.daysWithEntries
import dev.tonatiuham.dotmark.domain.projection.RowKind
import dev.tonatiuham.dotmark.domain.projection.originalDateLabel
import dev.tonatiuham.dotmark.domain.settings.AppSettings
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.domain.tags.TagSection
import dev.tonatiuham.dotmark.domain.tags.applyFilter
import dev.tonatiuham.dotmark.domain.tags.availableTags
import dev.tonatiuham.dotmark.domain.tags.groupByTag
import dev.tonatiuham.dotmark.domain.tags.ownTagsOf
import dev.tonatiuham.dotmark.ui.components.SwipeAction
import dev.tonatiuham.dotmark.ui.lists.hasOptions
import dev.tonatiuham.dotmark.ui.ritual.RITUAL_COMPLETED_TEXT
import dev.tonatiuham.dotmark.ui.ritual.RitualEvent
import dev.tonatiuham.dotmark.ui.ritual.RitualViewModel
import dev.tonatiuham.dotmark.ui.settings.SettingsViewModel
import dev.tonatiuham.dotmark.ui.settings.activePathOf
import dev.tonatiuham.dotmark.ui.settings.applyPickedFile
import dev.tonatiuham.dotmark.ui.sheets.ComposerMode
import dev.tonatiuham.dotmark.ui.sheets.SheetDrafts
import dev.tonatiuham.dotmark.widget.WidgetRequest
import dev.tonatiuham.dotmark.widget.refreshOrSkip
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale
import java.util.UUID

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

    /** `FileRepository.start()` runs once per ViewModel: an Activity recreation (fold or unfold) must not run it again. */
    private val repositoryStart = viewModelScope.launch(start = CoroutineStart.LAZY) { container.repository.start() }

    /** Starts the repository on the first call and waits until it has loaded the stored active file; later calls only wait. */
    suspend fun ensureRepositoryStarted() = repositoryStart.join()

    val repositoryState: StateFlow<RepositoryState> = container.repository.state

    /** Up to five recent files, most recent first, each marked available or not; "No se encontró el archivo" offers them. */
    val recentFiles: StateFlow<List<RecentFile>> = container.repository.recentFiles

    private val _storageGranted = MutableStateFlow(container.permission.hasAllFilesAccess())

    /**
     * Whether All files access is granted, as of the last [refreshPermission]: the first-use screen enables its step 2
     * from it. The repository reads the permission by itself on every start and refresh; this is the UI's own copy.
     */
    val storageGranted: StateFlow<Boolean> = _storageGranted.asStateFlow()

    /** Reads the permission again; the root calls it on every resume, after the user may have used the system screen. */
    fun refreshPermission() {
        _storageGranted.value = container.permission.hasAllFilesAccess()
    }

    /**
     * Pushes the home-screen widget's content again (spec 04 §3.7 and §7, spec 12 §3): the root calls it on every resume,
     * so opening or returning to the app refreshes the widget even when nothing changed, which also mends a widget an
     * earlier update failed to reach. The repository re-reads the file on its own at the same moment.
     */
    fun refreshWidget() {
        viewModelScope.launch { container.widgetUpdater.refreshOrSkip() }
    }

    /** "Reintentar": reads the active file again. It only reads; nothing is written, so repeating it is harmless. */
    fun retry() {
        viewModelScope.launch { container.repository.refresh() }
    }

    /**
     * The result of the system picker of a state screen: both null is a cancel (no message). A refused pick shows its
     * short message through the notice and leaves the state as it was; an accepted one switches the file (ADR-156).
     */
    fun onPicked(authority: String?, documentId: String?) {
        viewModelScope.launch {
            applyPickedFile(authority, documentId, container.entryUseCases::switchFile)?.let { showMessage(it) }
        }
    }

    /** The one file switch started from a recent (the panel or a state card) that may still be running, and its file. */
    private var switchJob: Job? = null
    private var pendingPath: String? = null

    /**
     * Starts the switch to [path] as the only one (review IN-02): a switch started before is cancelled, so the file tapped
     * last is the one that ends active, and [pendingPath] tells a tap on the file that is still loading. A cancelled switch
     * never stops half done: `switchFile` only suspends before it clears the undo stack and once the repository already owns
     * the change of file.
     */
    private fun switchTo(path: String, beforeSwitch: () -> Unit = {}) {
        switchJob?.cancel()
        pendingPath = path
        switchJob = viewModelScope.launch {
            try {
                container.entryUseCases.switchFile(path, beforeSwitch)
            } finally {
                if (pendingPath == path) pendingPath = null
            }
        }
    }

    /** A tap on an available recent of "No se encontró el archivo": the same switch as a picked file (ADR-157). */
    fun onRecent(path: String) {
        if (path == pendingPath) return
        switchTo(path)
    }

    /**
     * The path of the active file, kept while the file reloads after a switch (null until the repository has known one):
     * the left panel marks that recent as selected. The same derivation as the settings' (`activePathOf`).
     */
    val activePath: StateFlow<String?> = container.repository.state
        .map(::activePathOf)
        .filterNotNull()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** "Quitar" of an unavailable recent: it leaves the list; the file on disk is not touched (spec 04 section 3.2). */
    fun removeRecent(path: String) {
        viewModelScope.launch { container.repository.removeRecent(path) }
    }

    /**
     * A tap on a recent file of the left panel (D-16, ADR-196): the active file does nothing; another one switches at once,
     * without confirmation, through the same `switchFile` as the settings (the undo stack is emptied, ADR-141; the filters
     * are pruned to the tags of the new file by the existing collector, Q7). From the day view the app first leaves for
     * Pendientes (D-04, ADR-207 a); during the ritual that is "Salir": leaving it disposes its host, which writes nothing
     * (D-13, ADR-207 d). From the settings the screen stays. The screen changes only once the switch is accepted (the file
     * exists) and before the new file is read, so the day view's vanish rule never clears the filters the switch only prunes
     * (ADR-196). A recent that no longer exists changes no screen: the recents are read again and it shows as unavailable,
     * dimmed with "Quitar" and no message text (spec 04 section 3.2, spec 15 section 6, ADR-196; review WR-05).
     */
    fun onPanelRecent(path: String) {
        // While a switch loads its file the active path is still the previous one: the file being loaded counts as active.
        if (path == (pendingPath ?: activePath.value)) return
        switchTo(path) {
            val shown = _screen.value
            if (shown is Screen.Day || shown == Screen.Ritual) navigate(Screen.Home)
        }
    }

    private val _screen = MutableStateFlow<Screen>(Screen.Home)

    /** The screen being shown; the app always opens on [Screen.Home] (VIEW-01). */
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    private val _menuOpen = MutableStateFlow(false)

    /** Whether the "Más" popover is open (spec 17 §3.2; one pane only). */
    val menuOpen: StateFlow<Boolean> = _menuOpen.asStateFlow()

    /**
     * The screen the ritual or the settings were opened from: back from either returns there (UI-SPEC "Back behavior").
     * It is only written when one of them opens, so it stays while it is shown; Pendientes until one first opens.
     */
    var previousScreen: Screen = Screen.Home
        private set

    /**
     * The stored settings (spec 15), live: a change reaches the lists at once (SET-02). [AppSettings] defaults are the
     * value until the first read of the store.
     */
    val settings: StateFlow<AppSettings> = container.preferences.settings()
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    /**
     * Whether the stored date of the last completed ritual is today (spec 10, RIT-02): the menu shows "✓ hecho hoy" meanwhile.
     * Today is read again each time the menu opens or the stored date changes, so a day change while the app stays open is
     * not left behind.
     */
    val ritualDoneToday: StateFlow<Boolean> = combine(settings, _menuOpen) { settings, _ ->
        settings.lastRitualDate == container.clock.today()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _today = MutableStateFlow(container.clock.today())

    /**
     * The date the lists are read against: the day headings, the shortcuts of the day filter (ADR-264 R-3). It follows the
     * date through [refreshToday].
     */
    val today: StateFlow<LocalDate> = _today.asStateFlow()

    /**
     * Reads the date again (ADR-264 R-3): on every return to the app and at midnight with it open. It is the only writer of
     * [_today] after its first value, and it touches nothing else: no file, no preference, no loop.
     */
    fun refreshToday() {
        _today.value = container.clock.today()
    }

    private val _overrides = MutableStateFlow<Map<String, RowOverride>>(emptyMap())

    /**
     * The optimistic state of the rows whose write is in flight, by row key (spec 06 section 6). It is applied over
     * [current] and [recentDone] (and so [lastContent]) before they are exposed, so a gesture updates the row at once.
     */
    val overrides: StateFlow<Map<String, RowOverride>> = _overrides.asStateFlow()

    private val _views: MutableStateFlow<Map<ViewKey, ScreenView>> = MutableStateFlow(
        ListScreen.entries.associate<ListScreen, ViewKey, ScreenView> { ViewKey.OfList(it) to ScreenView() } +
            (ViewKey.OfDay to ScreenView()),
    )

    /**
     * The tag filter and the group mode of each entry screen (spec 09 sections 3.3 and 3.4, ADR-092): one per list and one
     * slot shared by every day view. They live in memory only: the ViewModel keeps them over a configuration change and
     * nothing writes them to the preferences, so every app start begins with no filter and the group mode off.
     */
    val views: StateFlow<Map<ViewKey, ScreenView>> = _views.asStateFlow()

    /**
     * The days of the Fechas section (D-03): the days with a valid entry of the loaded file, grouped by month, newest first.
     * While the file reloads the panel keeps the previous index (Q6); every state without a file to read (including a
     * read-only one, which has no model) gives an empty one. Computed off the main thread, never in composition (T-05-10).
     * Each value carries the file it was computed from, so the calendar opens by its rule on the index of the new file and
     * not on the old one it still holds when the active path changes (review WR-01).
     */
    val daysIndex: StateFlow<DatesIndex> = container.repository.state
        .transform { state ->
            when (state) {
                is RepositoryState.Loaded -> emit(DatesIndex(state.path, daysWithEntries(state.model)))
                RepositoryState.Loading -> Unit
                else -> emit(DatesIndex(activePathOf(state), emptyList()))
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, DatesIndex(null, emptyList()))

    /**
     * The tags of the Tags section (D-06): the available tags of a Loaded file, alphabetical (ADR-151, ADR-158). While the file
     * reloads the panel keeps the previous list (Q6); every state without a file to read (a read-only one included) gives an
     * empty one. Computed off the main thread, never in composition (T-05-10).
     */
    val panelTags: StateFlow<List<String>> = container.repository.state
        .transform { state ->
            when (state) {
                is RepositoryState.Loaded -> emit(availableTags(state.model))
                RepositoryState.Loading -> Unit
                else -> emit(emptyList())
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /**
     * The tag the last panel tap set as the filter of [ViewKey] (Q4, ADR-199), or null when the filter was set, changed or
     * cleared any other way. Only that tag returns the app to Pendientes when it vanishes; a filter set from the sheet only
     * gets the spec 09 prune. Touched on the main thread only (the collectors run in `viewModelScope`).
     */
    private var panelTag: Pair<ViewKey, String>? = null

    /**
     * The days with entries of the last loaded file, as the vanish rule last saw them (null before the first load); a
     * calendar tap is checked against them (review IN-03). Touched on the main thread only.
     */
    private var listedDays: Set<LocalDate>? = null

    init {
        // A tag that is no longer on any entry leaves every stored filter as soon as the new model arrives (spec 09
        // section 6, TAG-01). The lists prune on their own as well, so they never show a filter on a vanished tag.
        viewModelScope.launch {
            container.repository.state
                .map { state -> if (state is RepositoryState.Loaded) availableTags(state.model).toSet() else null }
                .flowOn(Dispatchers.Default)
                .filterNotNull()
                .collect { available ->
                    leaveVanishedPanelTag(available)
                    _views.update { views ->
                        views.mapValues { (_, view) -> view.copy(filter = view.filter.prunedTo(available)) }
                    }
                }
        }
        // A shown day that is no longer in the file leaves the screen (D-04, spec 14 section 6). Only navigation and the
        // Pendientes filter change here: the rule never calls a use case or the repository's write path (T-05-09).
        viewModelScope.launch {
            container.repository.state
                .map { state -> if (state is RepositoryState.Loaded) daysWithEntries(state.model).flatMapTo(HashSet()) { it.days } else null }
                .flowOn(Dispatchers.Default)
                .filterNotNull()
                .collect { listed ->
                    listedDays = listed
                    leaveVanishedDay(listed)
                }
        }
    }

    /**
     * When the tag of the last panel tap is not in [available] any more, the app shows Pendientes without tags if the screen
     * that tag filtered is still the one shown (the group mode stays); either way it is forgotten (Q4, ADR-199). Only the tags
     * change: the day filter of Pendientes is kept (ADR-264 reading 9, which reads the "no filter" of ADR-184 and ADR-199 as "no
     * tag filter"). Only navigation and filters change: nothing is written (T-05-09).
     */
    private fun leaveVanishedPanelTag(available: Set<String>) {
        val (key, tag) = panelTag ?: return
        if (tag in available.mapTo(HashSet()) { it.uppercase(Locale.ROOT) }) return
        panelTag = null
        if (currentViewKey() != key) return
        // The filter goes first, so Pendientes never shows with the filter it had before (no frame of the old filter).
        val home = ViewKey.OfList(ListScreen.PENDIENTES)
        _views.update { it + (home to it.getValue(home).copy(filter = TagFilter())) }
        _screen.value = Screen.Home
    }

    /**
     * When the day view, or the day remembered as the return screen of the ritual or the settings, is not in [listed], the
     * app shows Pendientes without tags (the group mode stays) and nothing is written (D-04, ADR-207 reading c). Only the
     * tags go: the day filter of Pendientes is kept (ADR-264 reading 9), as it is not the day of the screen that left.
     */
    private fun leaveVanishedDay(listed: Set<LocalDate>) {
        val shown = _screen.value
        val previous = previousScreen
        val shownVanished = shown is Screen.Day && shown.date !in listed
        val previousVanished = previous is Screen.Day && previous.date !in listed
        if (!shownVanished && !previousVanished) return
        // The filter goes first, so Pendientes never shows with the filter it had before (no frame of the old filter).
        val home = ViewKey.OfList(ListScreen.PENDIENTES)
        _views.update { it + (home to it.getValue(home).copy(filter = TagFilter())) }
        if (previousVanished) previousScreen = Screen.Home
        if (shownVanished) _screen.value = Screen.Home
    }

    // The date is an input of the projection too: Pendientes shows only today's notes, so a change of date projects again.
    private val projection = combine(container.repository.state, _screen, settings, _today) { state, screen, settings, today ->
        if (state is RepositoryState.Loaded && screen is Screen.Listing) {
            val rows = when (screen) {
                is Screen.Entries -> Projections.forScreen(screen.list, state.model, ListOptions(showNotes = settings.showNotes, today = today))
                is Screen.Day -> Projections.day(state.model, screen.date)
            }
            screen to rows
        } else {
            null
        }
    }

    /**
     * What the current entry screen shows, or null while the file is not loaded: the projection with the optimistic
     * [overrides], then the screen's tag filter ([views]) and, when its group mode is on, the sections. [ListOptions.showNotes]
     * follows the stored "Mostrar las notas de hoy en Pendientes" setting, which only reaches Pendientes
     * (ADR-264 D-08), and [ListOptions.today] is the date the app holds. The projection, the filter and the grouping all run off
     * the main thread (T-04-19, T-04-27), never in composition.
     */
    val content: StateFlow<ScreenContent?> = combine(projection, _overrides, _views, _today) { projected, overrides, views, today ->
        projected?.let { (screen, list) ->
            screenContent(applyOverrides(list, overrides, staysOn(screen.viewKey)), views.getValue(screen.viewKey), screen, today)
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** The rows of the current entry screen after the filter (the rows of [content]), or null while the file is not loaded. */
    val current: StateFlow<ProjectedList?> = content.map { it?.list }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /**
     * The days of the day filter of Pendientes, resolved against today, or null with none (ADR-264 D-19). The recent-done
     * block reads them in its projection stage, before it takes the newest N, and a change of date changes them: «Hoy» of
     * yesterday is not «Hoy» now (R-3). Only the days of Pendientes count; no other screen has a recent-done block.
     */
    private val homeDays: Flow<ClosedRange<LocalDate>?> =
        combine(_views.map { it.getValue(Screen.Home.viewKey).days }.distinctUntilChanged(), _today) { days, today -> days?.resolve(today) }
            .distinctUntilChanged()

    /**
     * The recent-done block of Pendientes (ADR-048, ADR-145): the newest `[x]` tasks, as many as the stored "Terminadas
     * recientes en el home" setting says, taken from the days of the day filter when there is one (D-19), with the tags of
     * the Pendientes filter applied after the count (spec 09 section 3.3 point 3). Null on every
     * other screen and while the file is not loaded; an empty list (N = 0, no done task or none meets the filter) shows
     * neither the block nor "Ver todas". A done row marked pending leaves the block at once (optimistic [overrides]).
     */
    val recentDone: StateFlow<ProjectedList?> = combine(
        combine(container.repository.state, _screen, settings, homeDays) { state, screen, settings, days ->
            if (state is RepositoryState.Loaded && screen == Screen.Home) {
                Projections.recentDone(state.model, settings.recentDoneCount, days)
            } else {
                null
            }
        },
        _overrides,
        _views,
    ) { list, overrides, views ->
        list?.let { recentDoneOf(it, overrides, views) }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private fun recentDoneOf(list: ProjectedList, overrides: Map<String, RowOverride>, views: Map<ViewKey, ScreenView>): ProjectedList =
        filteredBy(applyOverrides(list, overrides, staysInRecentDone), views.getValue(Screen.Home.viewKey).filter)

    /**
     * What Pendientes shows while a day is shown, where back leads: its rows, with its filter and groups, and its recent-done
     * block. A day that goes back to its cell of the calendar does it over them (spec 18 section 3.4 row 13). Null on every
     * other screen and while the file is not loaded.
     */
    val homeUnderDay: StateFlow<Pair<ScreenContent, ProjectedList>?> = combine(
        combine(container.repository.state, _screen, settings, _today, homeDays) { state, screen, settings, today, days ->
            if (state is RepositoryState.Loaded && screen is Screen.Day) {
                Projections.forScreen(Screen.Home.list, state.model, ListOptions(showNotes = settings.showNotes, today = today)) to
                    Projections.recentDone(state.model, settings.recentDoneCount, days)
            } else {
                null
            }
        },
        _overrides,
        _views,
        _today,
    ) { lists, overrides, views, today ->
        lists?.let { (list, recentDone) ->
            val key = Screen.Home.viewKey
            val content = screenContent(applyOverrides(list, overrides, staysOn(key)), views.getValue(key), Screen.Home, today)
            content to recentDoneOf(recentDone, overrides, views)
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

    private val entryUseCases = container.entryUseCases

    /**
     * The id of the last sheet that was opened. What is typed in a sheet is saved under its id and outlives the process, so
     * no other process may give the same ids, or a sheet would show (and write) what was typed in another: they start
     * anywhere. From [UUID], whose randomness is fresh in every process.
     */
    private var sheetSequence = UUID.randomUUID().mostSignificantBits

    private val _editTarget = MutableStateFlow<EditTarget?>(null)

    /** The entry whose edit sheet is open (tap on its body), with the model the sheet was opened from. */
    val editTarget: StateFlow<EditTarget?> = _editTarget.asStateFlow()

    /**
     * The edit whose sheet closed last because it was written (or its write discarded), or null once another opens or the file
     * changes: the sheet then goes back to what became of its entry (spec 18 section 3.3).
     */
    var writtenEdit: EditTarget? = null
        private set

    private val _deleteConfirm = MutableStateFlow<DeleteConfirmation?>(null)

    /** The delete waiting for its confirmation, over the edit panel it is about; never without that panel (ADR-241). */
    val deleteConfirm: StateFlow<DeleteConfirmation?> = _deleteConfirm.asStateFlow()

    private val _composer = MutableStateFlow<ComposerState?>(null)

    /** The open composer (a new entry from the "+", or a child of the entry being edited), or null. */
    val composer: StateFlow<ComposerState?> = _composer.asStateFlow()

    private val _fixChoice = MutableStateFlow<FixChoice?>(null)

    /** The malformed entry chosen from the format-problem list whose fix choice is open, or null. */
    val fixChoice: StateFlow<FixChoice?> = _fixChoice.asStateFlow()

    private val _headingFix = MutableStateFlow<HeadingFix?>(null)

    /** The heading fix waiting for confirmation (spec 03 section 3.9): nothing is written until it is confirmed. */
    val headingPreview: StateFlow<HeadingFix?> = _headingFix.asStateFlow()

    private val _fixAll = MutableStateFlow<FixAll?>(null)

    /**
     * The "Corregir todo" batch waiting for its confirmation (C-03, ADR-210): nothing is written until it is
     * confirmed, and what it lists is exactly what the confirmation writes.
     */
    val fixAllConfirm: StateFlow<FixBatch?> = _fixAll
        .map { it?.batch }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _busy = MutableStateFlow(false)

    /** True while a write started from a sheet runs: every confirm of the sheets is disabled meanwhile (T-04-26). */
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    /** The tags of the file, offered by the tag field (spec 09 section 3.2); empty while the file is not loaded. */
    val suggestions: StateFlow<List<String>> = container.repository.state
        .map { state -> if (state is RepositoryState.Loaded) availableTags(state.model) else emptyList() }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _filterSheet = MutableStateFlow<FilterSheetState?>(null)

    /** The open filter sheet, or null; each opening has its own id so it starts from the current filter again. */
    val filterSheet: StateFlow<FilterSheetState?> = _filterSheet.asStateFlow()

    /** Whether the filter sheet is open. */
    val filterSheetOpen: StateFlow<Boolean> =
        _filterSheet.map { it != null }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _options = MutableStateFlow<TaskOptions?>(null)

    /** The task whose long-press menu "Opciones" is open, or null (spec 06 §3.4.4, ADR-250 (c)). */
    val options: StateFlow<TaskOptions?> = _options.asStateFlow()

    /**
     * Whether any sheet (composer, edit, fixes, format list, filter) or the menu of a task is open: back closes those before
     * anything else.
     */
    val sheetOpen: StateFlow<Boolean> = combine(
        combine(_composer, _editTarget, _fixChoice, _headingFix, _formatListOpen) { composer, edit, fix, heading, list ->
            composer != null || edit != null || fix != null || heading != null || list
        },
        _filterSheet,
        _fixAll,
        _options,
    ) { others, filter, fixAll, options -> others || filter != null || fixAll != null || options != null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    init {
        // Every sheet and confirmation that writes is planned on the file shown when it opened: once another file is the
        // active one they close, so nothing planned on the previous file is confirmed on the new one (review CR-01). The
        // repository refuses such a write anyway; this keeps the sheet from staying open over the other file's content.
        viewModelScope.launch {
            var shownPath: String? = null
            container.repository.state.collect { state ->
                val path = activePathOf(state) ?: return@collect
                if (shownPath != null && path != shownPath) closeSheets()
                shownPath = path
            }
        }
    }

    /** The date label under an entry (ADR-147): the heading text, with the year only when it is not this year's. */
    fun dateLabel(date: LocalDate): String = originalDateLabel(date, _today.value)

    /** "Ver todas" of the recent-done block opens Terminadas (VIEW-03). */
    fun showAll() = navigate(Screen.Entries(ListScreen.TERMINADAS))

    /**
     * A tap on a highlighted day of the "Fechas" calendar opens its day view (ADR-181, ADR-208). A day that is no longer in
     * the file (the calendar has not recomposed with the new index yet) is a day without entries, which cannot be tapped
     * (ADR-208): the tap does nothing (review IN-03). It is checked against the same days as the vanish rule; when those have
     * not caught up yet, their next update applies that rule to the day opened here.
     */
    fun onDay(date: LocalDate) {
        if (listedDays?.contains(date) == false) return
        navigate(Screen.Day(date))
    }

    private fun currentViewKey(): ViewKey? = (_screen.value as? Screen.Listing)?.viewKey

    /** The "Filtros" circle (spec 17 §3.2): opens the filter sheet over the current screen. */
    fun openFilter() {
        val key = currentViewKey() ?: return
        dismissed = null
        _filterSheet.value = FilterSheetState(++sheetSequence, key)
    }

    fun closeFilter() = dismiss(_filterSheet, closed = null)

    /** A sheet or panel the user dismissed: [state] held [value], which [putBack] puts there again. */
    private class Dismissed<T>(private val state: MutableStateFlow<T>, val value: T) {
        fun putBack() {
            state.value = value
        }
    }

    /** What puts back the sheet or panel the user dismissed last ([reopen]); null once something else opened or was written. */
    private var dismissed: Dismissed<*>? = null

    /** Closes what [state] holds because the user dismissed it, and keeps it for [reopen]. With nothing open it does nothing. */
    private fun <T> dismiss(state: MutableStateFlow<T>, closed: T) {
        val dropped = state.value
        if (dropped == closed) return
        state.value = closed
        dismissed = Dismissed(state, dropped)
    }

    /**
     * Opens the sheet or panel that was dismissed last again, exactly as it was: the same state, so what was typed in it is
     * still there (spec 18 section 3.5). False when there is none, because it wrote something or something else came after.
     */
    fun reopen(): Boolean {
        val putBack = dismissed ?: return false
        dismissed = null
        putBack.putBack()
        return true
    }

    /**
     * Sets the filter and the group mode of the current screen only (spec 09 section 3.3 point 6) and closes the filter
     * sheet. Tags that are no longer in the file are dropped from [filter] (spec 09 section 6). Applying the same view
     * again changes nothing: the filter is a value, so the rows and the chip row stay the same.
     */
    fun applyView(filter: TagFilter, grouped: Boolean) {
        val key = currentViewKey() ?: return
        applyView(filter, _views.value.getValue(key).days, grouped)
    }

    /**
     * [applyView] with the day too (ADR-264 D-05, D-16): the three parts of the screen's view are set together. The day
     * view that "Fechas" opens never holds a day (D-20), whatever is passed.
     */
    fun applyView(filter: TagFilter, days: DayFilter?, grouped: Boolean) {
        val key = currentViewKey() ?: return
        val available = currentModel()?.let { availableTags(it).toSet() }
        val kept = if (available != null) filter.prunedTo(available) else filter
        _views.update { it + (key to ScreenView(kept, grouped, days.takeUnless { key == ViewKey.OfDay })) }
        forgetPanelTag(key)
        dismissed = null
        _filterSheet.value = null
    }

    /** The day chip of the chip row: removes only the day of the current screen; the tags and the group mode stay (D-17). */
    fun removeDayFilter() {
        val key = currentViewKey() ?: return
        _views.update { it + (key to it.getValue(key).copy(days = null)) }
    }

    /**
     * "Quitar filtro": removes the day and the tags of the current screen, and leaves the group mode as it is (ADR-264 D-17).
     * Only the current screen's view changes: the day filter of every other list stays (D-16).
     */
    fun clearFilter() {
        val key = currentViewKey() ?: return
        _views.update { it + (key to it.getValue(key).copy(filter = TagFilter(), days = null)) }
        forgetPanelTag(key)
    }

    private fun forgetPanelTag(key: ViewKey) {
        if (panelTag?.first == key) panelTag = null
    }

    /**
     * A tap on [tag] in the Tags section of the left panel (D-05, D-06, D-07). On an entry screen or the day view it replaces
     * that screen's whole tag filter with "includes this tag" only (any combination and exclusions are dropped, the group mode
     * is untouched); tapping the only included tag clears the tags. The day filter of that screen is never touched by a tap:
     * it replaces only the tags and the second tap removes only the tags (ADR-264 D-21, which modifies ADR-185 and ADR-186). On the ritual or the settings, which have no filter, it
     * opens Pendientes filtered by the tag: leaving the ritual disposes its host, which exits it without writing (D-13). Only
     * navigation and in-memory filter state change here; nothing is written (T-05-11).
     */
    fun onTagTap(tag: String) {
        val name = tag.uppercase(Locale.ROOT)
        val shown = _screen.value
        val key = if (shown is Screen.Listing) shown.viewKey else ViewKey.OfList(ListScreen.PENDIENTES)
        if (shown is Screen.Listing && _views.value.getValue(key).filter.included.mapTo(HashSet()) { it.uppercase(Locale.ROOT) } == setOf(name)) {
            _views.update { it + (key to it.getValue(key).copy(filter = TagFilter())) }
            forgetPanelTag(key)
            return
        }
        _views.update { it + (key to it.getValue(key).copy(filter = TagFilter(included = setOf(name)))) }
        panelTag = key to name
        // The filter is set before the screen changes, so Pendientes never shows with the filter it had before.
        if (shown !is Screen.Listing) navigate(Screen.Home)
    }

    fun openFormatList() {
        dismissed = null
        _formatListOpen.value = true
    }

    fun closeFormatList() = dismiss(_formatListOpen, closed = false)

    /**
     * Tap on the body of [row] of [list]: opens its edit sheet. The target keeps the model [list] was projected from
     * (every write is built from it, Pitfall 3) and the entry's own tags, which the sheet prefills.
     */
    fun openEdit(list: ProjectedList, row: EntryRow) {
        dismissed = null
        forgetClosedDrafts()
        writtenEdit = null
        _deleteConfirm.value = null
        _editTarget.value = EditTarget(++sheetSequence, list.model, row, ownTagsOf(list.model, row.index))
    }

    /**
     * A long press on the card of [row] of [list] (spec 06 §3.4.4, ADR-250 (c)): opens its menu "Opciones", only for a pending
     * task. It keeps [list], whose model the option writes from, as the circle does.
     */
    fun openOptions(list: ProjectedList, row: EntryRow) {
        if (!hasOptions(row.kind)) return
        dismissed = null
        _options.value = TaskOptions(++sheetSequence, list, row)
    }

    /** The scrim, "Atrás" or a tap on the card close the menu without writing. */
    fun closeOptions() = dismiss(_options, closed = null)

    /**
     * "Marcar como terminada" of the menu: the menu closes and the task is marked done by the very path of the circle
     * ([onCircleTap]): the same write and the same notice with "Deshacer".
     */
    fun onOptionsDone() {
        val options = _options.value ?: return
        dismissed = null
        _options.value = null
        onCircleTap(options.list, options.row)
    }

    /**
     * "+": opens the composer for a new entry (spec 07). It always starts on Tarea (ADR-094). The entry is planned on the file
     * loaded now, so it is never written to another one (review CR-01).
     */
    fun openComposer() {
        val path = (container.repository.state.value as? RepositoryState.Loaded)?.path
        dismissed = null
        forgetClosedDrafts()
        _composer.value = ComposerState(++sheetSequence, ComposerMode.NEW, path = path)
    }

    /**
     * What is typed in the panels, kept by opening above the screens, so it outlives a file that cannot be read for a moment
     * (ADR-251 (b)). Nothing in it is written: only the panel's own buttons write.
     */
    val sheetDrafts = SheetDrafts()

    /** A panel is opening: the drafts of the panels that are closed go. */
    private fun forgetClosedDrafts() {
        sheetDrafts.keepOnly(setOfNotNull(_editTarget.value?.id, _composer.value?.id))
    }

    /** "Añadir subtarea" or "Añadir subnota" of the open edit sheet with nothing changed: it gives way to the child composer. */
    fun openChildComposer(kind: NewEntryKind) {
        openChildComposer(kind, _editTarget.value ?: return)
    }

    private fun openChildComposer(kind: NewEntryKind, parent: EditTarget) {
        dismissed = null
        forgetClosedDrafts()
        _deleteConfirm.value = null
        _editTarget.value = null
        _composer.value = ComposerState(++sheetSequence, ComposerMode.CHILD, parent, kind)
    }

    /**
     * "Añadir subtarea" or "Añadir subnota" of the open edit panel, with its [text] and [tags] (ADR-251 (c)). With nothing
     * changed the panel gives way to the child composer at once and nothing is written. Otherwise the changes are saved
     * first, as "Convertir" saves them: one write of the entry's own line through [sheetWrite]; once it landed the child
     * composer opens, planned on the model written. A save that fails keeps the panel open with what was typed, and one that
     * is discarded keeps what was typed as for "Convertir" (ADR-257 (c)). That save offers no "Deshacer", as no save of the
     * panel does, and a text that cannot be saved adds nothing (ADR-257 (e)).
     */
    fun onAddChild(kind: NewEntryKind, text: String, tags: List<String>) {
        val parent = _editTarget.value ?: return
        // A text that cannot be saved adds no child: the panel disables both buttons, as "Convertir" (ADR-257 (e)).
        if (text.isBlank() || entryInputProblem(text, tags) != null) return
        if (text == parent.row.text && tags == parent.ownTags) return openChildComposer(kind, parent)
        var saved: JournalModel? = null
        val afterSave = {
            val model = saved
            val stillOpen = model != null && _editTarget.value === parent
            if (stillOpen) {
                val row = parent.row.copy(text = text, tags = tags)
                openChildComposer(kind, parent.copy(model = checkNotNull(model), row = row, ownTags = tags))
            }
            stillOpen
        }
        sheetWrite(
            noteTarget = parent.row.kind == RowKind.Note,
            asking = listOf(Asker(_editTarget, parent)),
            onDiscard = OnDiscard(typedLine(text, tags), parent.id) { fresh -> stayOver(parent, fresh) },
            onDone = afterSave,
        ) {
            val (result, model) = entryUseCases.editEntryKeepingModel(parent.model, parent.row.index, text, tags)
            saved = model
            result
        }
    }

    /** Closes the composer and the edit sheet, with its confirmation, without writing. */
    fun closeSheet() {
        _deleteConfirm.value = null
        dismiss(_composer, closed = null)
        dismiss(_editTarget, closed = null)
    }

    fun closeFixChoice() = dismiss(_fixChoice, closed = null)

    /** "Dejar como está": the heading fix is dropped and nothing is written. */
    fun onCancelHeadingFix() = dismiss(_headingFix, closed = null)

    /**
     * "Corregir todo" of the format list (C-03, ADR-210): opens the confirmation with every change of [problems], the list
     * shown, whose batch also decided whether the action shows (reading d, Q7). Button and confirmation read one batch of
     * one model, never two flows that may hold two versions of the file (review IN-06). With nothing to fix it opens nothing.
     */
    fun onFixAll(problems: FormatProblemList) {
        if (problems.fixAll.items.isEmpty()) return
        dismissed = null
        _fixAll.value = FixAll(problems.model, problems.fixAll)
    }

    /** "Dejar como está" of the "Corregir todo" confirmation: the batch is dropped and nothing is written. */
    fun onCancelFixAll() = dismiss(_fixAll, closed = null)

    /** Whether "Hacer subtarea de la anterior" is offered for the entry of [target] (ADR-117). */
    fun canMakeChild(target: EditTarget): Boolean = entryUseCases.canMakeChildOfPrevious(target.model, target.row.index)

    /** Whether "Hacer subtarea de la anterior" is offered for the malformed entry of [choice] (ADR-117). */
    fun canMakeChild(choice: FixChoice): Boolean = entryUseCases.canMakeChildOfPrevious(choice.model, choice.index)

    /** Confirm of the composer: a new entry under today's heading, or a child of the entry being edited. */
    fun onCompose(kind: NewEntryKind, text: String, tags: List<String>) {
        val state = _composer.value ?: return
        // ADR-160: the sheet blocks these inputs itself; a call that still gets here writes nothing.
        if (entryInputProblem(text, tags) != null) return
        val parent = state.parent
        if (parent != null) {
            sheetWrite(
                noteTarget = parent.row.kind == RowKind.Note,
                asking = listOf(Asker(_composer, state)),
                onDiscard = OnDiscard(typedLine(text, tags), state.id) { fresh -> keepChild(state, fresh) },
            ) {
                entryUseCases.createChild(parent.model, parent.row.index, kind, text, tags)
            }
            return
        }
        // A new entry is written only to the file it was opened on (review CR-01); without one there is nothing to write to.
        val path = state.path ?: return
        sheetWrite(noteTarget = false, asking = listOf(Asker(_composer, state))) { entryUseCases.createEntry(path, kind, text, tags) }
    }

    /** "Guardar cambios": rewrites only the text and tags of the entry being edited. */
    fun onSaveEdit(text: String, tags: List<String>) {
        val target = _editTarget.value ?: return
        if (entryInputProblem(text, tags) != null) return
        sheetWrite(
            noteTarget = target.row.kind == RowKind.Note,
            asking = listOf(Asker(_editTarget, target)),
            onDiscard = OnDiscard(typedLine(text, tags), target.id) { fresh -> stayOver(target, fresh) },
        ) {
            entryUseCases.editEntry(target.model, target.row.index, text, tags)
        }
    }

    /**
     * "Convertir en tarea" of a note and "Convertir en nota" of a pending task, with the [text] and [tags] of the panel in
     * the same write (ADR-240). Nothing else is converted.
     */
    fun onConvert(text: String, tags: List<String>) {
        val target = _editTarget.value ?: return
        if (entryInputProblem(text, tags) != null) return
        val useCases = container.taskUseCases
        val asking = listOf(Asker(_editTarget, target))
        val onDiscard = OnDiscard(typedLine(text, tags), target.id) { fresh -> stayOver(target, fresh) }
        when (target.row.kind) {
            RowKind.Note -> sheetWrite(noteTarget = true, asking = asking, onDiscard = onDiscard) {
                useCases.convertNoteToTask(target.model, target.row.index, text, tags)
            }
            is RowKind.Task -> sheetWrite(noteTarget = false, asking = asking, onDiscard = onDiscard) {
                useCases.convertTaskToNote(target.model, target.row.index, text, tags)
            }
            RowKind.Malformed -> Unit
        }
    }

    /** "Pasar a nivel superior" of a malformed entry (from its edit sheet or the format list). */
    fun onFixHoist() {
        val target = fixTarget() ?: return
        // From the edit sheet the list is not open, so closing it on a discard changes nothing there (ADR-232).
        sheetWrite(noteTarget = false, asking = fixAsking(), closeFormatListOnWarn = true) {
            entryUseCases.hoistMalformed(target.model, target.index)
        }
    }

    /** "Hacer subtarea de la anterior" of a malformed entry (from its edit sheet or the format list). */
    fun onFixChild() {
        val target = fixTarget() ?: return
        sheetWrite(noteTarget = false, asking = fixAsking(), closeFormatListOnWarn = true) {
            entryUseCases.childOfPrevious(target.model, target.index)
        }
    }

    private fun fixTarget(): FixChoice? =
        _fixChoice.value ?: _editTarget.value?.let { FixChoice(it.model, it.row.index) }

    /** The panel a fix of [fixTarget] comes from: the fix choice of the format list, or the edit panel of the entry. */
    private fun fixAsking(): List<Asker<*>> =
        listOfNotNull(_fixChoice.value?.let { Asker(_fixChoice, it) } ?: _editTarget.value?.let { Asker(_editTarget, it) })

    /** "Borrar" of the edit panel: asks whether to delete its entry, and deletes nothing (ADR-241). */
    fun onDelete() {
        val target = _editTarget.value ?: return
        if (_busy.value) return
        dismissed = null
        _deleteConfirm.value = DeleteConfirmation(target, target.model.descendantsOf(target.row.index).size)
    }

    /** "Borrar" of the confirmation, the only place an entry is deleted: it goes with its children (ADR-084). */
    fun onConfirmDelete() {
        val confirm = _deleteConfirm.value ?: return
        val target = confirm.target
        // The confirmation and the panel it is over close together (section 3.4.3 of spec 06).
        val asking = listOf(Asker(_deleteConfirm, confirm), Asker(_editTarget, target))
        sheetWrite(noteTarget = target.row.kind == RowKind.Note, asking = asking) {
            container.taskUseCases.delete(target.model, target.row.index)
        }
    }

    /** "Dejar como está" of the confirmation: nothing is deleted and the edit panel is as it was. */
    fun onCancelDelete() = dismiss(_deleteConfirm, closed = null)

    /**
     * "Corregir" of [problem] of [problems], the list that was tapped: a heading shows what would change and waits for the
     * confirmation (spec 03 section 3.9); a malformed entry opens its two fixes. The line and the model are those of that
     * list, as for [onFixAll], never the model of a newer list that has not been drawn yet, so the fix never goes to
     * another line (ADR-257 (a), review IN-04): the write finds the tapped line again or is discarded (spec 04 section 3.5).
     */
    fun onFixProblem(problems: FormatProblemList, problem: FormatProblem) {
        val model = problems.model
        dismissed = null
        when (problem.kind) {
            ProblemKind.HEADING ->
                _headingFix.value = HeadingFix(model, problem.index, entryUseCases.fixHeadingPreview(model, problem.index))
            ProblemKind.ENTRY -> _fixChoice.value = FixChoice(model, problem.index)
        }
    }

    /** "Corregir encabezado": the only place the heading fix is written, after the user confirmed its preview. */
    fun onConfirmHeadingFix() {
        val fix = _headingFix.value ?: return
        if (fix.preview !is HeadingFixPreview.Ready) return
        sheetWrite(noteTarget = false, asking = listOf(Asker(_headingFix, fix)), closeFormatListOnWarn = true) {
            entryUseCases.fixHeading(fix.model, fix.index)
        }
    }

    /** "Corregir todo": the only place the batch is written, the confirmed one and not a recomputed one (T-05-34). */
    fun onConfirmFixAll() {
        val fix = _fixAll.value ?: return
        sheetWrite(noteTarget = false, asking = listOf(Asker(_fixAll, fix)), closeFormatListOnWarn = true) {
            entryUseCases.fixAll(fix.model, fix.batch)
        }
    }

    /**
     * Runs the write of a sheet. One runs at a time ([busy] is claimed atomically, so a second tap before the first
     * result writes nothing, T-04-26). The result goes through the same exhaustive mapping as the gestures; then a
     * write that landed (Done) or was discarded (Warn) closes the panels [asking] for it, and only those, if they are still
     * open: a panel opened meanwhile stays open with what is typed in it (ADR-257 (b), review IN-03). Anything else (a
     * rollback, nothing to do) leaves them open with what the user typed. A discard of a write with [onDiscard] (a save, a
     * conversion or a new child) keeps what was typed (ADR-257 (c)): the panel stays open over its entry as it is now, or,
     * when it cannot, "Ver qué pasó" shows what was typed. [noteTarget] marks a discard of a note, which has its own copy.
     * [closeFormatListOnWarn] marks a fix started from the format-problem list: when it is discarded the list closes
     * too, so the notice with "Ver qué pasó" is visible (ADR-221, ADR-232); a fix that lands keeps the list open. [onDone],
     * when it returns true after a write that landed, has opened what follows instead of closing the sheets (ADR-251 (c)).
     */
    private fun sheetWrite(
        noteTarget: Boolean,
        asking: List<Asker<*>>,
        onDiscard: OnDiscard? = null,
        closeFormatListOnWarn: Boolean = false,
        onDone: (() -> Boolean)? = null,
        call: suspend () -> UseCaseResult,
    ) {
        if (!_busy.compareAndSet(expect = false, update = true)) return
        viewModelScope.launch {
            try {
                val result = call()
                handle(result, noteTarget)
                if (closeFormatListOnWarn && result is UseCaseResult.Warn) _formatListOpen.value = false
                val discarded = (result as? UseCaseResult.Warn)?.takeIf { onDiscard != null }
                val kept = discarded?.fresh?.let { onDiscard?.stayOpen?.invoke(it) } == true
                if (discarded != null && !kept) _discardTyped.value = onDiscard?.typed
                if (kept) _discardOver.value = onDiscard?.panel
                val followed = result is UseCaseResult.Done && onDone?.invoke() == true
                if (!followed && !kept && (result is UseCaseResult.Done || result is UseCaseResult.Warn)) closeAsking(asking)
            } finally {
                _busy.value = false
            }
        }
    }

    /**
     * What the write of a panel keeps when it is discarded (ADR-257 (c), spec 04 section 3.5): [typed] is what was typed, which
     * "Ver qué pasó" shows when the panel cannot stay open; [stayOpen] puts the panel over its entry as it is in the file the
     * write was resolved on, and is false when the entry is no longer there or the panel is no longer open. [panel] is the id
     * of that panel, over which the notice of the discard is shown while it stays open (ADR-257 (c2)).
     */
    private class OnDiscard(val typed: String, val panel: Long, val stayOpen: (JournalModel) -> Boolean)

    /** What was typed in a panel as it would be in its line: the tags, then the text. */
    private fun typedLine(text: String, tags: List<String>): String = tags.joinToString("") { "\$$it: " } + text

    /**
     * The open edit panel [target] goes over its entry as it is in [fresh], with the same opening, so what is typed in it stays
     * (ADR-257 (c)). False when the panel is no longer the one open or the entry is no longer there.
     */
    private fun stayOver(target: EditTarget, fresh: JournalModel): Boolean {
        if (_editTarget.value !== target) return false
        _editTarget.value = movedTo(target, fresh) ?: return false
        return true
    }

    /** The open panel of a new child [state] goes over its parent as it is in [fresh], if it can still have a child. */
    private fun keepChild(state: ComposerState, fresh: JournalModel): Boolean {
        val parent = state.parent ?: return false
        if (_composer.value !== state) return false
        val moved = movedTo(parent, fresh)?.takeIf { fresh.isFirstLevel(it.row.index) } ?: return false
        _composer.value = state.copy(parent = moved)
        return true
    }

    /**
     * [target] over its entry as it is in [fresh], or null when there is no telling which line that is (spec 04 section 3.5).
     * It keeps its id, and the key of its row, which ties the panel to the card it came from.
     */
    private fun movedTo(target: EditTarget, fresh: JournalModel): EditTarget? {
        val index = entryUseCases.stillThere(target.model, target.row.index, fresh) ?: return null
        val row = Projections.RowFactory(fresh).row(index, target.row.depth, target.row.isContext).copy(key = target.row.key)
        return target.copy(model = fresh, row = row, ownTags = ownTagsOf(fresh, index))
    }

    /** A panel that asked for a write: [state] held [value] when the write started (ADR-257 (b)). */
    private class Asker<T : Any>(private val state: MutableStateFlow<T?>, val value: T) {
        /** Closes the panel if it is still the opening that asked; true when it did. */
        fun close(): Boolean {
            if (state.value !== value) return false
            state.value = null
            return true
        }
    }

    /**
     * After a write that ended, closes the panels [asking] for it that are still open, and nothing else (ADR-257 (b)). One of
     * them that the user dismissed meanwhile can no longer be put back. The edit panel that closes here is the one written.
     */
    private fun closeAsking(asking: List<Asker<*>>) {
        if (asking.any { it.value === dismissed?.value }) dismissed = null
        var written: EditTarget? = null
        for (asker in asking) {
            val edit = asker.value as? EditTarget
            if (asker.close() && edit != null) written = edit
        }
        // A confirmation of a delete never stays without its panel.
        if (written != null && _deleteConfirm.value?.target === written) _deleteConfirm.value = null
        writtenEdit = written
    }

    /** Closes every sheet that writes, with the file it was planned on: none of them can be put back. */
    private fun closeSheets() {
        dismissed = null
        writtenEdit = null
        _options.value = null
        _deleteConfirm.value = null
        _composer.value = null
        _editTarget.value = null
        _fixChoice.value = null
        _headingFix.value = null
        _fixAll.value = null
    }

    fun openMenu() {
        _menuOpen.value = true
    }

    fun closeMenu() {
        _menuOpen.value = false
    }

    /** Shows [screen] and closes the "Más" popover. Opening the ritual or the settings remembers the screen it was opened from. */
    fun navigate(screen: Screen) {
        if ((screen == Screen.Ritual || screen == Screen.Settings) && _screen.value != screen) previousScreen = _screen.value
        dismissed = null
        _screen.value = screen
        _menuOpen.value = false
    }

    private val _scrollTarget = MutableStateFlow<String?>(null)

    /**
     * The key of the Pendientes row a widget tap opened (D-10, spec 12 §3), or null: the list scrolls to that row and
     * highlights it once, then calls [scrollTargetHandled]. It lives in the view model, so a recreation does not set it again.
     */
    val scrollTarget: StateFlow<String?> = _scrollTarget.asStateFlow()

    /** The list scrolled to the target and highlighted it: the target is done. */
    fun scrollTargetHandled() {
        _scrollTarget.value = null
    }

    /** The widget request still waiting for the file, if any: a newer one replaces it. */
    private var widgetRequest: Job? = null

    /**
     * A tap on the widget that opened the app (spec 12 §3, §4 and §6; research Pattern 3). It waits for the first state of
     * the repository that is not Loading (a cold start reads the file first) and acts only on a loaded file: every other
     * state already shows its own screen, so the request is dropped. "+" closes every open panel, shows Pendientes and opens
     * the composer by the same path as the app's "+", on Tarea with the keyboard (D-09, ADR-094). A task shows Pendientes
     * with its row as the [scrollTarget] ([showTask]); "+N más" shows Pendientes with no target (D-06); a message only opened
     * the app, which shows its own screen. A request only navigates: nothing here writes, because any app can send one to
     * the exported activity (T-06-11).
     */
    fun onWidgetRequest(request: WidgetRequest) {
        widgetRequest?.cancel()
        widgetRequest = viewModelScope.launch {
            val state = container.repository.state.first { it != RepositoryState.Loading }
            if (state !is RepositoryState.Loaded) return@launch
            when (request) {
                WidgetRequest.Create -> {
                    closePanels()
                    navigate(Screen.Home)
                    openComposer()
                }
                is WidgetRequest.Task -> showTask(state.model, request.key)
                WidgetRequest.Pending -> {
                    closePanels()
                    _scrollTarget.value = null
                    navigate(Screen.Home)
                }
                WidgetRequest.Open -> Unit
            }
        }
    }

    /**
     * A task tapped on the widget (D-10, spec 12 §3): every panel closes and Pendientes shows. The row is looked for, by
     * [key], in the unfiltered Pendientes of [model], projected with the stored "Mostrar las notas de hoy en Pendientes" setting as the widget's own
     * rows are (the keys count notes, research Pitfall 6). Each part of the Pendientes filter is asked on its own whether it
     * hides the row, over that unfiltered list (ADR-264 Q-6, which modifies ADR-258): the day filter, resolved with the same
     * `today` the projection was made with, and the tag filter. Only the parts that hide it are removed, in one update of the
     * view before the screen changes, so no frame shows the old filter: a day that hides it goes and tags that keep it stay; tags that
     * hide it go and a day that keeps it stays; both go when both hide it; none goes when none does. The memory of the
     * sidebar's last tag tap is forgotten only when the tags go. The group mode always stays (UI-SPEC R-4), and so does the day
     * filter of every other list: the widget never follows or changes it. Then the row is the [scrollTarget]. A key that is not
     * there (the widget was stale) only shows Pendientes: no part of the filter changes and there is no target (UI-SPEC step 4).
     * Only navigation and in-memory state change.
     */
    private suspend fun showTask(model: JournalModel, key: String) {
        val showNotes = container.preferences.settings().first().showNotes
        // The date on screen may be an older one when the widget opens the app: both must read the same.
        refreshToday()
        val today = _today.value
        val pending = Projections.forScreen(ListScreen.PENDIENTES, model, ListOptions(showNotes = showNotes, today = today))
        val found = pending.rows.any { it.key == key }
        val home = Screen.Home.viewKey
        if (found) {
            val view = _views.value.getValue(home)
            val dayHides = view.days != null && applyDayFilter(pending, view.days, today).rows.none { it.key == key }
            val tagsHide = view.filter.isActive && filteredBy(pending, view.filter).rows.none { it.key == key }
            if (dayHides || tagsHide) {
                _views.update { views ->
                    val now = views.getValue(home)
                    views + (home to now.copy(days = if (dayHides) null else now.days, filter = if (tagsHide) TagFilter() else now.filter))
                }
                if (tagsHide) forgetPanelTag(home)
            }
        }
        closePanels()
        navigate(Screen.Home)
        _scrollTarget.value = if (found) key else null
    }

    /** Closes every panel over the screens, the ones that write ([closeSheets]) and the others; none can be put back. */
    private fun closePanels() {
        closeSheets()
        _filterSheet.value = null
        _formatListOpen.value = false
        _discardOpen.value = false
    }

    /** "Ritual de migración" of the "Más" popover and of the sidebar's "Pantallas" (spec 17 §3.2, §3.3). */
    fun openRitual() = navigate(Screen.Ritual)

    /** The "Configuración" circle or the sidebar's gear (spec 17 §3.2, §3.3, spec 15). */
    fun openSettings() = navigate(Screen.Settings)

    /** The factory of the ritual's ViewModel over the same container as this one (ARCH-02). */
    fun ritualViewModelFactory() = RitualViewModel.factory(container)

    /** The ritual whose results this ViewModel collects, and that collection. */
    private var collectedRitual: RitualViewModel? = null
    private var ritualCollection: Job? = null

    /**
     * Collects the results and events of [ritual] for as long as this ViewModel lives, not only while the ritual is shown
     * (review IN-01): leaving the ritual (its "Salir" or any tap of the left panel) disposes its screen while a decision may
     * still be writing, and that decision's result (the undo offer, the discard banner, the failure notice) must still be
     * shown. One collector for both flows keeps the order the ritual emits them in: the last decision's result first. A
     * ritual already collected is not collected twice.
     */
    fun collectRitual(ritual: RitualViewModel) {
        if (collectedRitual === ritual) return
        ritualCollection?.cancel()
        collectedRitual = ritual
        ritualCollection = viewModelScope.launch {
            merge(ritual.results, ritual.events).collect { item ->
                when (item) {
                    is UseCaseResult -> handle(item)
                    // Only a ritual still entered completes (RitualViewModel.advance), so the ritual is the screen shown.
                    RitualEvent.Completed -> {
                        navigate(Screen.Home)
                        showMessage(RITUAL_COMPLETED_TEXT)
                    }
                }
            }
        }
    }

    /** The factory of the settings' ViewModel over the same container as this one (ARCH-02). */
    fun settingsViewModelFactory() = SettingsViewModel.factory(container)

    /**
     * Back (UI-SPEC "Back behavior"): an open "Ver qué pasó" over a panel that a discard kept open closes first (ADR-257 (c2)),
     * then the filter sheet, then the heading confirmation, then the "Corregir todo" confirmation, then the fix choice,
     * then the confirmation of a delete, then the composer or edit sheet, then the format list, then an open "Ver qué pasó" panel, then an open popover, then
     * any screen other than Pendientes returns to it. Returns true when the back was consumed here, false when the app
     * should leave.
     */
    fun onBack(): Boolean = when {
        // "Ver qué pasó" opened from the notice over a panel kept open by a discard is above that panel (ADR-257 (c2)).
        _discardOpen.value && (_editTarget.value != null || _composer.value != null) -> {
            closeDiscard()
            true
        }
        _options.value != null -> {
            closeOptions()
            true
        }
        _filterSheet.value != null -> {
            closeFilter()
            true
        }
        _headingFix.value != null -> {
            onCancelHeadingFix()
            true
        }
        _fixAll.value != null -> {
            onCancelFixAll()
            true
        }
        _fixChoice.value != null -> {
            closeFixChoice()
            true
        }
        _deleteConfirm.value != null -> {
            onCancelDelete()
            true
        }
        _composer.value != null || _editTarget.value != null -> {
            closeSheet()
            true
        }
        _formatListOpen.value -> {
            closeFormatList()
            true
        }
        _discardOpen.value -> {
            closeDiscard()
            true
        }
        _menuOpen.value -> {
            _menuOpen.value = false
            true
        }
        _screen.value == Screen.Ritual -> {
            // Back leaves the ritual for the screen it was opened from; what was decided stays written (spec 10 section 6).
            navigate(previousScreen)
            true
        }
        _screen.value == Screen.Settings -> {
            // Back leaves the settings for the screen it was opened from (UI-SPEC "Back behavior").
            navigate(previousScreen)
            true
        }
        _screen.value != Screen.Home -> {
            navigate(Screen.Home)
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
        // The row already shows the outcome of a gesture on this same model: the screen still holds the old model until the
        // new one is projected, so a second gesture would be built from it and report a discard that never happened (WR-04).
        if (_overrides.value[row.key]?.model === list.model) return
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

    private val _discardTyped = MutableStateFlow<String?>(null)

    /**
     * What was typed in the panel whose write was discarded when that panel could not stay open (ADR-257 (c)): "Ver qué pasó"
     * shows it, to copy. Null for any other discard.
     */
    val discardTyped: StateFlow<String?> = _discardTyped.asStateFlow()

    private val _discardOver = MutableStateFlow<Long?>(null)

    /**
     * The id of the panel ([EditTarget.id] or [ComposerState.id]) that the last discard kept open (ADR-257 (c)): while that
     * panel is open, the notice of the discard is drawn over its scrim, where TalkBack reaches it (ADR-257 (c2)).
     */
    val discardOver: StateFlow<Long?> = _discardOver.asStateFlow()

    private val _discardIsNote = MutableStateFlow(false)

    /** Whether the discarded write targeted a note: the banner then says "La nota cambió por fuera" (spec 08 section 6). */
    val discardIsNote: StateFlow<Boolean> = _discardIsNote.asStateFlow()

    private val _discardOpen = MutableStateFlow(false)

    /** Whether the "Ver qué pasó" panel is open. */
    val discardOpen: StateFlow<Boolean> = _discardOpen.asStateFlow()

    private val _contentOverlayOpen = MutableStateFlow(false)

    /**
     * Whether a sheet that the content pane draws on its own (not one of the sheets above, such as the settings' time sheet)
     * is open over it: the left panel is inert meanwhile, as under every other sheet (ADR-204, Q10; review WR-03).
     */
    val contentOverlayOpen: StateFlow<Boolean> = _contentOverlayOpen.asStateFlow()

    /** Told by a screen of the content pane when its own sheet opens or closes (and false when the screen leaves). */
    fun reportContentOverlay(open: Boolean) {
        _contentOverlayOpen.value = open
    }

    /** "Ver qué pasó": opens the panel over the last discarded write. */
    fun openDiscard() {
        if (_discard.value == null) return
        dismissed = null
        _discardOpen.value = true
    }

    /** Closes the panel; the banner stays (no spec says when it goes away). */
    fun closeDiscard() = dismiss(_discardOpen, closed = false)

    /** Removes the banner and closes the panel. */
    fun dismissDiscard() {
        dismissed = null
        _discard.value = null
        _discardTyped.value = null
        _discardOver.value = null
        _discardIsNote.value = false
        _discardOpen.value = false
    }

    /** Whether an undo is being written: a tap meanwhile undoes nothing more (ADR-251 (a)). */
    private var undoing = false

    /**
     * "Deshacer" of the notice [id]: undoes the newest entry and shows what the result asks for (D-08, D-09). One tap undoes
     * one action (ADR-251 (a)): a tap made on a notice that is no longer shown, or while an undo is being written, undoes
     * nothing, and the offer that follows an undo is marked [Notice.Undo.afterUndo], so it takes no tap at once.
     */
    fun onUndo(id: Long) {
        if (undoing || _notice.value?.id != id) return
        undoing = true
        _notice.value = null
        viewModelScope.launch {
            try {
                handle(container.taskUseCases.undo(), afterUndo = true)
            } finally {
                undoing = false
            }
        }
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
     * notice for one write (review IN-01). Public so the ritual's results go through the same mapping (ADR-149).
     */
    fun handle(result: UseCaseResult, noteTarget: Boolean = false, afterUndo: Boolean = false) {
        when (result) {
            is UseCaseResult.Done -> {
                dismissed = null
                result.offerUndo?.let { _notice.value = Notice.Undo(it, ++noticeSequence, afterUndo) }
                if (ActionWarning.COPY_KEPT in result.warnings) showMessage(COPY_KEPT_TEXT)
            }
            is UseCaseResult.Warn -> {
                _discard.value = result.info
                _discardTyped.value = null
                _discardOver.value = null
                _discardIsNote.value = noteTarget
            }
            is UseCaseResult.UndoDiscarded -> showMessage(UNDO_DISCARDED_TEXT, next = result.next)
            is UseCaseResult.RolledBack -> showMessage(WRITE_FAILED_TEXT)
            UseCaseResult.NotReady -> Unit
        }
    }

    /** Shows [text] as a notice without action; [next], when set, is the undo entry offered once it times out. */
    fun showMessage(text: String, next: UndoKind? = null) {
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

    /**
     * The text of [kind] with "Deshacer" for the newest undo entry (D-07, D-08). [afterUndo] marks the offer that follows an
     * undo: its "Deshacer" takes a tap only once it has been shown for the double-tap time (ADR-251 (a)).
     */
    data class Undo(val kind: UndoKind, override val id: Long, val afterUndo: Boolean = false) : Notice

    /** A message without action; [next], when set, is the undo entry offered once it times out (D-08). */
    data class Message(val text: String, override val id: Long, val next: UndoKind? = null) : Notice
}

/** The text before "Deshacer" (UI-SPEC "Copywriting Contract"). */
fun UndoKind.noticeText(): String = when (this) {
    UndoKind.COMPLETED -> "Tarea completada"
    UndoKind.MIGRATED -> "Tarea migrada"
    UndoKind.CANCELLED -> "Tarea cancelada"
    UndoKind.DELETED -> "Entrada borrada"
    UndoKind.CONVERTED_TO_NOTE -> "Convertida en nota"
    UndoKind.CONVERTED_TO_TASK -> "Convertida en tarea"
}

internal const val WRITE_FAILED_TEXT = "No se pudo guardar el cambio. El archivo no se modificó."
internal const val UNDO_DISCARDED_TEXT = "No se pudo deshacer: esas líneas cambiaron por fuera."
internal const val COPY_KEPT_TEXT = "La copia ya se modificó, así que se dejó como está."

/**
 * The entry whose edit sheet is open. [model] is the model its row was projected from and [ownTags] its own tags;
 * [id] is unique per opening, so a sheet opened again starts from the entry and not from what was typed before.
 */
data class EditTarget(val id: Long, val model: JournalModel, val row: EntryRow, val ownTags: List<String>)

/** The open menu "Opciones" of [row], held in [list], whose model its option writes from; each opening has its own [id]. */
data class TaskOptions(val id: Long, val list: ProjectedList, val row: EntryRow)

/** A delete waiting for its confirmation: the entry of [target] and the [children] that go with it, all of them. */
data class DeleteConfirmation(val target: EditTarget, val children: Int)

/**
 * The open composer: [parent] is the entry being edited when [mode] is child, and [kind] the kind its action chose. [path] is
 * the file a new entry is planned on (the one loaded when the "+" was tapped); a child is planned on its parent's model.
 */
data class ComposerState(
    val id: Long,
    val mode: ComposerMode,
    val parent: EditTarget? = null,
    val kind: NewEntryKind = NewEntryKind.TASK,
    val path: String? = null,
)

/** A malformed entry chosen from the format-problem list: [index] is its line in [model]. */
data class FixChoice(val model: JournalModel, val index: Int)

/** A heading fix waiting for its confirmation: what [preview] says is exactly what the confirmation writes. */
class HeadingFix(val model: JournalModel, val index: Int, val preview: HeadingFixPreview)

/** A "Corregir todo" batch waiting for its confirmation: [batch] was planned on [model] and is what gets written. */
class FixAll(val model: JournalModel, val batch: FixBatch)

/**
 * The filter of one entry screen (spec 09 sections 3.3 and 3.4): the tag filter, the group mode and the day ([days], ADR-264
 * D-05, a part of its own that is never inside the tag filter). The default is no filter and the group mode off, which is
 * what every screen starts with.
 */
data class ScreenView(val filter: TagFilter = TagFilter(), val grouped: Boolean = false, val days: DayFilter? = null) {
    /** Whether the view narrows its list: tags are chosen or a day is (ADR-264 D-17); the group mode only arranges it. */
    val isActive: Boolean get() = filter.isActive || days != null
}

/**
 * What an entry screen shows once its [ScreenView] is applied: [list] is the projection after the filter, [sections] are
 * its groups when the group mode is on (otherwise null) and [filteredEmpty] tells that the screen has entries but none
 * meets the filter. [daySections] are the rows of [list] by day when the list is one of those read by day and the group mode
 * is off (ADR-264 D-03, D-14), otherwise null; [today] is the date they were made against. [pendingFilteredOut] is true on
 * Pendientes in its blocks when the filter took away every pending task and only «Notas de hoy» is left, while the file did
 * have pending tasks before it (ADR-264 Q-1): the message above the block says so. [screen] is the one it is of and
 * [view] the one it was made with (null for one that was not made from a view), so a screen can tell its rows already follow
 * a view that has just changed. A class, not a data class: equality is identity, so comparing contents never walks the rows.
 */
class ScreenContent(
    val list: ProjectedList,
    val sections: List<TagSection>?,
    val filteredEmpty: Boolean,
    val screen: Screen.Listing? = null,
    val view: ScreenView? = null,
    val today: LocalDate? = null,
    val daySections: List<DaySection>? = null,
    val pendingFilteredOut: Boolean = false,
)

/** The days of the "Fechas" calendar ([months], newest first) and the [path] of the file they were computed from. */
data class DatesIndex(val path: String?, val months: List<MonthGroup>)

/** The open filter sheet: [id] is unique per opening and [key] is the view (a list or the day slot) it filters. */
data class FilterSheetState(val id: Long, val key: ViewKey)

/**
 * Applies [view] to [unfiltered], the rows of [screen]: the day (against [today]), then the tag filter, pruned to the tags of
 * the file, then the grouping when it is on (ADR-264 D-05, D-14). The day view of "Fechas" has no day filter (D-20). Without
 * the group mode, the lists that are read by day get their [ScreenContent.daySections].
 */
internal fun screenContent(unfiltered: ProjectedList, view: ScreenView, screen: Screen.Listing, today: LocalDate): ScreenContent {
    if (!view.isActive && !view.grouped) {
        return ScreenContent(unfiltered, null, filteredEmpty = false, screen, view, today, daySectionsOf(unfiltered, screen))
    }
    val available = availableTags(unfiltered.model)
    val filter = view.filter.prunedTo(available.toSet())
    val days = view.days.takeIf { screen is Screen.Entries }
    val filtered = applyFilter(applyDayFilter(unfiltered, days, today), filter)
    val sections = if (view.grouped) groupByTag(filtered, available) else null
    val daySections = if (view.grouped) null else daySectionsOf(filtered, screen)
    val filteredEmpty = (filter.isActive || days != null) && unfiltered.rows.isNotEmpty() && filtered.rows.isEmpty()
    return ScreenContent(filtered, sections, filteredEmpty, screen, view, today, daySections, pendingFilteredOut(unfiltered, filtered, screen, view))
}

/**
 * Whether the filter emptied the pending block of Pendientes and left only «Notas de hoy» (ADR-264 Q-1): the home is in its
 * blocks (no group mode), its pending block after the filter is empty, its notes block is not, and before the filter the pending
 * block had rows.
 */
private fun pendingFilteredOut(unfiltered: ProjectedList, filtered: ProjectedList, screen: Screen.Listing, view: ScreenView): Boolean {
    if (screen != Screen.Home || view.grouped || !view.isActive) return false
    val after = homeBlocks(filtered)
    return after.pending.rows.isEmpty() && after.notes.rows.isNotEmpty() && homeBlocks(unfiltered).pending.rows.isNotEmpty()
}

/** The lists that are read by day (ADR-264 D-03). Pendientes, the day view and the home blocks are not. */
private fun readByDay(screen: Screen.Listing): Boolean =
    screen is Screen.Entries && screen.list != ListScreen.PENDIENTES

/** [list] by day when [screen] is read by day, otherwise null (nothing to draw as sections). */
private fun daySectionsOf(list: ProjectedList, screen: Screen.Listing): List<DaySection>? =
    if (readByDay(screen)) daySections(list) else null

/** [list] with only the rows that meet [filter] (pruned to the tags of the file); an inactive filter returns [list]. */
internal fun filteredBy(list: ProjectedList, filter: TagFilter): ProjectedList =
    if (!filter.isActive) list else applyFilter(list, filter.prunedTo(availableTags(list.model).toSet()))
