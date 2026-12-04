package dev.tonatiuham.dotmark.data

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Test double with the same observable behavior as [DataStorePreferencesStore]:
 * the active path and the ordered recents live in memory, and every change is
 * one step under a [Mutex].
 */
class InMemoryPreferencesStore : PreferencesStore {
    private val mutex = Mutex()
    private var active: String? = null
    private var recent: List<String> = emptyList()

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
}
