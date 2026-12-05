package dev.tonatiuham.dotmark.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.tonatiuham.dotmark.domain.settings.Accent
import dev.tonatiuham.dotmark.domain.settings.AppSettings
import dev.tonatiuham.dotmark.domain.settings.NotificationKind
import dev.tonatiuham.dotmark.domain.settings.NotificationSetting
import dev.tonatiuham.dotmark.domain.settings.RECENT_DONE_RANGE
import dev.tonatiuham.dotmark.domain.settings.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.File
import java.io.IOException
import java.time.DateTimeException
import java.time.LocalDate
import java.time.LocalTime

/**
 * Local state of the app: the active file path, the ordered recents (spec 04 section 5, 02 section 4), the
 * options of spec 15 section 2 and the date of the last completed ritual (spec 10). Never task data or file
 * content: nothing here is ever written to the markdown file. Availability of a recent is never stored (D-13).
 */
interface PreferencesStore {
    suspend fun activeFile(): String?

    /** Recent paths, most recent first, at most [MAX_RECENTS]. */
    suspend fun recents(): List<String>

    /** Sets the active file and moves it to the top of the recents in one step. */
    suspend fun useFile(path: String)

    /** Removes a path from the recents only; the active file is not changed. */
    suspend fun removeRecent(path: String)

    /** Every option and the last ritual date; emits the stored values at once on each change (spec 15 section 3). */
    fun settings(): Flow<AppSettings>

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun setAccent(accent: Accent)

    suspend fun setLeftHanded(leftHanded: Boolean)

    suspend fun setNotificationEnabled(kind: NotificationKind, enabled: Boolean)

    suspend fun setNotificationTime(kind: NotificationKind, time: LocalTime)

    suspend fun setShowNotes(showNotes: Boolean)

    /** Stores [count] clamped to [RECENT_DONE_RANGE] (0..20). */
    suspend fun setRecentDoneCount(count: Int)

    /** Stores the date of the last completed ritual, or clears it with null. */
    suspend fun setLastRitualDate(date: LocalDate?)
}

class DataStorePreferencesStore(
    private val dataStore: DataStore<Preferences>,
) : PreferencesStore {

    /**
     * The stored values; a file that cannot be read (an IO failure) reads as empty, so the app starts with the spec
     * defaults and no active file instead of dying on every launch. Anything else still propagates.
     */
    private val data: Flow<Preferences> = dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    override suspend fun activeFile(): String? = data.first()[ACTIVE_FILE]

    override suspend fun recents(): List<String> = readRecents(data.first())

    override suspend fun useFile(path: String) {
        dataStore.edit { prefs ->
            prefs[ACTIVE_FILE] = path
            writeRecents(prefs, recentsAfterUse(readRecents(prefs), path))
        }
    }

    override suspend fun removeRecent(path: String) {
        dataStore.edit { prefs ->
            writeRecents(prefs, recentsAfterRemove(readRecents(prefs), path))
        }
    }

    override fun settings(): Flow<AppSettings> = data.map(::readSettings)

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.name }
    }

    override suspend fun setAccent(accent: Accent) {
        dataStore.edit { it[ACCENT] = accent.name }
    }

    override suspend fun setLeftHanded(leftHanded: Boolean) {
        dataStore.edit { it[LEFT_HANDED] = leftHanded }
    }

    override suspend fun setNotificationEnabled(kind: NotificationKind, enabled: Boolean) {
        dataStore.edit { it[NOTIFICATION_ENABLED.getValue(kind)] = enabled }
    }

    override suspend fun setNotificationTime(kind: NotificationKind, time: LocalTime) {
        dataStore.edit { it[NOTIFICATION_TIME.getValue(kind)] = time.hour * 60 + time.minute }
    }

    override suspend fun setShowNotes(showNotes: Boolean) {
        dataStore.edit { it[SHOW_NOTES] = showNotes }
    }

    override suspend fun setRecentDoneCount(count: Int) {
        dataStore.edit { it[RECENT_DONE_COUNT] = count.coerceIn(RECENT_DONE_RANGE) }
    }

    override suspend fun setLastRitualDate(date: LocalDate?) {
        dataStore.edit { prefs ->
            if (date != null) prefs[LAST_RITUAL_DATE] = date.toString() else prefs.remove(LAST_RITUAL_DATE)
        }
    }

    /** Unknown or unparseable stored values fall back to the spec defaults instead of throwing (T-04-14). */
    private fun readSettings(prefs: Preferences): AppSettings {
        val defaults = AppSettings()
        return AppSettings(
            themeMode = enumOrDefault(prefs[THEME_MODE], defaults.themeMode),
            accent = enumOrDefault(prefs[ACCENT], defaults.accent),
            leftHanded = prefs[LEFT_HANDED] ?: defaults.leftHanded,
            notifications = NotificationKind.entries.map { kind ->
                NotificationSetting(
                    kind = kind,
                    enabled = prefs[NOTIFICATION_ENABLED.getValue(kind)] ?: true,
                    time = minutesToTime(prefs[NOTIFICATION_TIME.getValue(kind)]) ?: kind.defaultTime,
                )
            },
            showNotes = prefs[SHOW_NOTES] ?: defaults.showNotes,
            recentDoneCount = (prefs[RECENT_DONE_COUNT] ?: defaults.recentDoneCount).coerceIn(RECENT_DONE_RANGE),
            lastRitualDate = prefs[LAST_RITUAL_DATE]?.let {
                try {
                    LocalDate.parse(it)
                } catch (_: DateTimeException) {
                    null
                }
            },
        )
    }

    private inline fun <reified E : Enum<E>> enumOrDefault(name: String?, default: E): E =
        enumValues<E>().firstOrNull { it.name == name } ?: default

    private fun minutesToTime(minutes: Int?): LocalTime? =
        if (minutes != null && minutes in 0 until 24 * 60) LocalTime.of(minutes / 60, minutes % 60) else null

    private fun readRecents(prefs: Preferences): List<String> =
        RECENT_KEYS.mapNotNull { prefs[it] }

    private fun writeRecents(prefs: MutablePreferences, recents: List<String>) {
        RECENT_KEYS.forEachIndexed { index, key ->
            val value = recents.getOrNull(index)
            if (value != null) prefs[key] = value else prefs.remove(key)
        }
    }

    companion object {
        private val ACTIVE_FILE = stringPreferencesKey("active_file")
        private val RECENT_KEYS = (0 until MAX_RECENTS).map { stringPreferencesKey("recent_$it") }

        // On-device format: renaming a key silently resets that setting for the user.
        private val THEME_MODE = stringPreferencesKey("theme_mode")
        private val ACCENT = stringPreferencesKey("accent")
        private val LEFT_HANDED = booleanPreferencesKey("left_handed")
        private val SHOW_NOTES = booleanPreferencesKey("show_notes")
        private val RECENT_DONE_COUNT = intPreferencesKey("recent_done_count")
        private val LAST_RITUAL_DATE = stringPreferencesKey("last_ritual_date")
        private val NOTIFICATION_ENABLED = mapOf(
            NotificationKind.RITUAL to booleanPreferencesKey("notif_ritual_enabled"),
            NotificationKind.AFTERNOON to booleanPreferencesKey("notif_afternoon_enabled"),
            NotificationKind.NIGHT to booleanPreferencesKey("notif_night_enabled"),
        )
        private val NOTIFICATION_TIME = mapOf(
            NotificationKind.RITUAL to intPreferencesKey("notif_ritual_time"),
            NotificationKind.AFTERNOON to intPreferencesKey("notif_afternoon_time"),
            NotificationKind.NIGHT to intPreferencesKey("notif_night_time"),
        )

        fun create(file: File, scope: CoroutineScope): DataStorePreferencesStore =
            DataStorePreferencesStore(
                PreferenceDataStoreFactory.create(
                    // A corrupt file is replaced by an empty one (defaults, no active file) instead of crashing on every launch.
                    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
                    scope = scope,
                    produceFile = { file },
                ),
            )
    }
}
