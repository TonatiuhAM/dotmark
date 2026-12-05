package dev.tonatiuham.dotmark.ui.settings

import androidx.lifecycle.ViewModel
import dev.tonatiuham.dotmark.data.FileRepository
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.PreferencesStore
import dev.tonatiuham.dotmark.data.RecentFile
import dev.tonatiuham.dotmark.domain.EntryUseCases
import dev.tonatiuham.dotmark.domain.UseCaseResult
import dev.tonatiuham.dotmark.domain.settings.Accent
import dev.tonatiuham.dotmark.domain.settings.AppSettings
import dev.tonatiuham.dotmark.domain.settings.NotificationKind
import dev.tonatiuham.dotmark.domain.settings.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalTime

/** API skeleton: every function is a no-op until the implementation of the next commit. */
class SettingsViewModel(
    private val preferences: PreferencesStore,
    private val repository: FileRepository,
    private val entryUseCases: EntryUseCases,
    private val permissionChecker: PermissionChecker,
) : ViewModel() {
    val settings: StateFlow<AppSettings> = MutableStateFlow(AppSettings())
    val activePath: StateFlow<String?> = MutableStateFlow(null)
    val recentFiles: StateFlow<List<RecentFile>> = MutableStateFlow(emptyList())
    val message: StateFlow<String?> = MutableStateFlow(null)
    val storageGranted: StateFlow<Boolean> = MutableStateFlow(false)

    fun clearMessage() = Unit
    fun refreshPermission() = Unit
    fun setTheme(mode: ThemeMode) = Unit
    fun setAccent(accent: Accent) = Unit
    fun setLeftHanded(leftHanded: Boolean) = Unit
    fun setShowNotes(showNotes: Boolean) = Unit
    fun setNotificationEnabled(kind: NotificationKind, enabled: Boolean) = Unit
    fun setNotificationTime(kind: NotificationKind, time: LocalTime) = Unit
    fun stepRecent(delta: Int) = Unit
    fun onRecent(path: String) = Unit
    fun onPicked(authority: String?, documentId: String?) = Unit
    fun removeRecent(path: String) = Unit
}

/** API skeleton. */
suspend fun applyPickedFile(
    authority: String?,
    documentId: String?,
    switchFile: suspend (String) -> UseCaseResult,
): String? = null
