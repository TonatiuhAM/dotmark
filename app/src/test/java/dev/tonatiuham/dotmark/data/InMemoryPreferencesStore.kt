package dev.tonatiuham.dotmark.data

import dev.tonatiuham.dotmark.domain.settings.Accent
import dev.tonatiuham.dotmark.domain.settings.AppSettings
import dev.tonatiuham.dotmark.domain.settings.NotificationKind
import dev.tonatiuham.dotmark.domain.settings.RECENT_DONE_RANGE
import dev.tonatiuham.dotmark.domain.settings.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.LocalTime

/**
 * Test double with the same observable behavior as [DataStorePreferencesStore]:
 * the active path, the ordered recents and the settings live in memory, and every change is
 * one step under a [Mutex].
 */
class InMemoryPreferencesStore : PreferencesStore {
    private val mutex = Mutex()
    private var active: String? = null
    private var recent: List<String> = emptyList()
    private val settings = MutableStateFlow(AppSettings())

    override suspend fun activeFile(): String? = mutex.withLock { active }

    override suspend fun recents(): List<String> = mutex.withLock { recent }

    override suspend fun useFile(path: String) {
        mutex.withLock {
            active = path
            recent = recentsAfterUse(recent, path)
        }
    }

    override suspend fun removeRecent(path: String) {
        mutex.withLock { recent = recentsAfterRemove(recent, path) }
    }

    override fun settings(): Flow<AppSettings> = settings

    private suspend fun change(transform: (AppSettings) -> AppSettings) {
        mutex.withLock { settings.value = transform(settings.value) }
    }

    override suspend fun setThemeMode(mode: ThemeMode) = change { it.copy(themeMode = mode) }

    override suspend fun setAccent(accent: Accent) = change { it.copy(accent = accent) }

    override suspend fun setLeftHanded(leftHanded: Boolean) = change { it.copy(leftHanded = leftHanded) }

    override suspend fun setNotificationEnabled(kind: NotificationKind, enabled: Boolean) = change { current ->
        current.copy(notifications = current.notifications.map { if (it.kind == kind) it.copy(enabled = enabled) else it })
    }

    override suspend fun setNotificationTime(kind: NotificationKind, time: LocalTime) = change { current ->
        // Same resolution as the DataStore: minutes of the day.
        val minutes = LocalTime.of(time.hour, time.minute)
        current.copy(notifications = current.notifications.map { if (it.kind == kind) it.copy(time = minutes) else it })
    }

    override suspend fun setShowNotes(showNotes: Boolean) = change { it.copy(showNotes = showNotes) }

    override suspend fun setRecentDoneCount(count: Int) =
        change { it.copy(recentDoneCount = count.coerceIn(RECENT_DONE_RANGE)) }

    override suspend fun setLastRitualDate(date: LocalDate?) = change { it.copy(lastRitualDate = date) }
}
