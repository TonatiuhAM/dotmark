package dev.tonatiuham.dotmark.data

/** Test double with the same observable behavior as [DataStorePreferencesStore]. */
class InMemoryPreferencesStore : PreferencesStore {
    override suspend fun activeFile(): String? = TODO("not implemented yet")

    override suspend fun recents(): List<String> = TODO("not implemented yet")

    override suspend fun useFile(path: String): Unit = TODO("not implemented yet")

    override suspend fun removeRecent(path: String): Unit = TODO("not implemented yet")
}
