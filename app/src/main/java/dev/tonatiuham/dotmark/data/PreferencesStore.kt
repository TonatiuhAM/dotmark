package dev.tonatiuham.dotmark.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import java.io.File

/**
 * Local state of the app: only the active file path and the ordered recents
 * (spec 04 section 5, 02 section 4). Never task data or file content.
 * Availability of a recent is never stored (D-13).
 */
interface PreferencesStore {
    suspend fun activeFile(): String?

    /** Recent paths, most recent first, at most [MAX_RECENTS]. */
    suspend fun recents(): List<String>

    /** Sets the active file and moves it to the top of the recents in one step. */
    suspend fun useFile(path: String)

    /** Removes a path from the recents only; the active file is not changed. */
    suspend fun removeRecent(path: String)
}

class DataStorePreferencesStore(
    private val dataStore: DataStore<Preferences>,
) : PreferencesStore {

    override suspend fun activeFile(): String? = dataStore.data.first()[ACTIVE_FILE]

    override suspend fun recents(): List<String> = readRecents(dataStore.data.first())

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

        fun create(file: File, scope: CoroutineScope): DataStorePreferencesStore =
            DataStorePreferencesStore(
                PreferenceDataStoreFactory.create(scope = scope, produceFile = { file }),
            )
    }
}
