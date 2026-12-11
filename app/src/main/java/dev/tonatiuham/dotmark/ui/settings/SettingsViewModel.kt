package dev.tonatiuham.dotmark.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.tonatiuham.dotmark.data.FileRepository
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.PreferencesStore
import dev.tonatiuham.dotmark.data.RecentFile
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.EntryUseCases
import dev.tonatiuham.dotmark.domain.FilePathResolver
import dev.tonatiuham.dotmark.domain.PickResult
import dev.tonatiuham.dotmark.domain.UseCaseResult
import dev.tonatiuham.dotmark.domain.settings.Accent
import dev.tonatiuham.dotmark.domain.settings.AppSettings
import dev.tonatiuham.dotmark.domain.settings.NotificationKind
import dev.tonatiuham.dotmark.domain.settings.RECENT_DONE_RANGE
import dev.tonatiuham.dotmark.domain.settings.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalTime
import java.util.UUID

/** The picked file is not a `.md` (D-14, UI-SPEC "Copywriting Contract"). */
internal const val PICK_NOT_MARKDOWN_MESSAGE = "Elige un archivo .md."

/** The picked document is not a real path of the phone's storage (D-13, UI-SPEC "Copywriting Contract"). */
internal const val PICK_NOT_LOCAL_MESSAGE = "No se pudo usar ese archivo. Elige uno del almacenamiento del teléfono."

/**
 * Turns the outcome of the system document picker into the action it asks for (D-13, D-14, ADR-143, ADR-156).
 * [authority] and [documentId] are the two parts of the picked URI. A cancel (both null) does nothing and says nothing.
 * A URI without a document id cannot be a real path, so it is told as not local. An accepted `.md` path goes to
 * [switchFile]; a refusal returns its short message and [switchFile] is never called, so the current file stays. A path
 * that [switchFile] cannot make active because it does not exist is told as not local too (review WR-06).
 * Shared with the first-use screen (plan 04-18). Returns the message to show, or null.
 */
suspend fun applyPickedFile(
    authority: String?,
    documentId: String?,
    switchFile: suspend (String) -> UseCaseResult,
): String? {
    if (authority == null && documentId == null) return null
    if (authority == null || documentId == null) return PICK_NOT_LOCAL_MESSAGE
    return when (val picked = FilePathResolver.check(authority, documentId)) {
        // A path that does not exist (the mapping of the picker's document id did not lead to a real file) is told as not local.
        is PickResult.Accepted -> if (switchFile(picked.path) is UseCaseResult.RolledBack) PICK_NOT_LOCAL_MESSAGE else null
        PickResult.NotMarkdown -> PICK_NOT_MARKDOWN_MESSAGE
        PickResult.NotLocal -> PICK_NOT_LOCAL_MESSAGE
    }
}

/**
 * The path of the file a repository state is about, or null when it has none (first use, no permission, still loading).
 * The settings and the left panel read the active file through it, so both mark the same one (plan 05-07).
 */
internal fun activePathOf(state: RepositoryState): String? = when (state) {
    is RepositoryState.Loaded -> state.path
    is RepositoryState.NotFound -> state.path
    is RepositoryState.ReadOnly -> state.path
    is RepositoryState.ReadFailed -> state.path
    RepositoryState.Loading, RepositoryState.NoFile, RepositoryState.NoPermission -> null
}

/**
 * The state and actions of the settings screen (spec 15, SET-01, SET-02). Every setter goes straight to the local
 * preferences, so a change applies at once to everything that collects them and never reaches the markdown file. The
 * file switch is `EntryUseCases.switchFile`: it reads and watches the new file, stops watching the old one and empties
 * the undo stack (D-10). The picker result is gated by [FilePathResolver] before anything is switched (T-04-30).
 */
class SettingsViewModel(
    private val preferences: PreferencesStore,
    private val repository: FileRepository,
    private val entryUseCases: EntryUseCases,
    private val permissionChecker: PermissionChecker,
) : ViewModel() {
    /**
     * What tells this view model from that of another process, whose saved state may still be there: a panel that was open
     * in that one is not in this. From [UUID], whose randomness is fresh in every process.
     */
    val session: Long = UUID.randomUUID().mostSignificantBits

    /** The stored options (spec 15 section 2); [AppSettings] defaults until the first read of the store. */
    val settings: StateFlow<AppSettings> = preferences.settings()
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    /**
     * The path of the active file, kept while the file reloads after a switch so the screen does not flash empty. Null
     * until the repository has known one.
     */
    val activePath: StateFlow<String?> = repository.state
        .map(::activePathOf)
        .filterNotNull()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Up to five recent files, most recent first, each marked available or not (spec 04 section 3.2). */
    val recentFiles: StateFlow<List<RecentFile>> = repository.recentFiles

    private val _message = MutableStateFlow<String?>(null)

    /** The short message of a refused pick, or null. */
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _storageGranted = MutableStateFlow(permissionChecker.hasAllFilesAccess())

    /** Whether All files access is granted, as of the last [refreshPermission]. */
    val storageGranted: StateFlow<Boolean> = _storageGranted.asStateFlow()

    private val stepper = Mutex()

    fun clearMessage() {
        _message.value = null
    }

    /** Reads the permission again; the screen calls it on every resume, after the user may have used the system screen. */
    fun refreshPermission() {
        _storageGranted.value = permissionChecker.hasAllFilesAccess()
    }

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setAccent(accent: Accent) {
        viewModelScope.launch { preferences.setAccent(accent) }
    }

    /** Stored only: its effect on the layout is LAY-06 (phase 5). */
    fun setLeftHanded(leftHanded: Boolean) {
        viewModelScope.launch { preferences.setLeftHanded(leftHanded) }
    }

    fun setShowNotes(showNotes: Boolean) {
        viewModelScope.launch { preferences.setShowNotes(showNotes) }
    }

    /** Stored only: rescheduling the notification is NOT-02 (phase 7). */
    fun setNotificationEnabled(kind: NotificationKind, enabled: Boolean) {
        viewModelScope.launch { preferences.setNotificationEnabled(kind, enabled) }
    }

    /** Stored only: rescheduling the notification is NOT-02 (phase 7). */
    fun setNotificationTime(kind: NotificationKind, time: LocalTime) {
        viewModelScope.launch { preferences.setNotificationTime(kind, time) }
    }

    /** Moves the number of recent finished tasks by [delta], staying inside 0..20 (spec 15 section 2). */
    fun stepRecent(delta: Int) {
        viewModelScope.launch {
            // One step at a time: two quick taps read the value the first one stored.
            stepper.withLock {
                val current = preferences.settings().first().recentDoneCount
                preferences.setRecentDoneCount((current + delta).coerceIn(RECENT_DONE_RANGE))
            }
        }
    }

    /** A tap on an available recent: the same switch as a picked file (spec 15 section 3). */
    fun onRecent(path: String) {
        viewModelScope.launch { entryUseCases.switchFile(path) }
    }

    /** The result of the system picker: both null is a cancel (the current file stays, no message). */
    fun onPicked(authority: String?, documentId: String?) {
        viewModelScope.launch {
            _message.value = applyPickedFile(authority, documentId, entryUseCases::switchFile)
        }
    }

    /** "Quitar" on a recent that is no longer available: it leaves the list, the file on disk is not touched. */
    fun removeRecent(path: String) {
        viewModelScope.launch { repository.removeRecent(path) }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer {
                SettingsViewModel(container.preferences, container.repository, container.entryUseCases, container.permission)
            }
        }
    }
}
