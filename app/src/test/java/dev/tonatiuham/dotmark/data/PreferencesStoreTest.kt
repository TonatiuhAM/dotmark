package dev.tonatiuham.dotmark.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PreferencesStoreTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun TestScope.newDataStore(): PreferencesStore =
        DataStorePreferencesStore.create(tmp.newFolder().resolve("prefs.preferences_pb"), backgroundScope)

    // --- tracer ---

    @Test
    fun useFileSetsActiveAndTopRecent() = runTest {
        val store = newDataStore()
        store.useFile("/a.md")
        assertEquals("/a.md", store.activeFile())
        assertEquals(listOf("/a.md"), store.recents())

        val other = newDataStore()
        assertNull(other.activeFile())
        assertEquals(emptyList<String>(), other.recents())
    }

    // --- contract cases, one function per case, run against both stores ---

    private suspend fun emptyStore(store: PreferencesStore) {
        assertNull(store.activeFile())
        assertEquals(emptyList<String>(), store.recents())
        store.removeRecent("/x")
        assertNull(store.activeFile())
        assertEquals(emptyList<String>(), store.recents())
    }

    private suspend fun sixthDropsOldest(store: PreferencesStore) {
        listOf("a", "b", "c", "d", "e", "f").forEach { store.useFile(it) }
        assertEquals(listOf("f", "e", "d", "c", "b"), store.recents())
        assertEquals("f", store.activeFile())
    }

    private suspend fun useAgainMovesToTop(store: PreferencesStore) {
        store.useFile("a")
        store.useFile("b")
        store.useFile("a")
        assertEquals(listOf("a", "b"), store.recents())
        assertEquals("a", store.activeFile())
    }

    private suspend fun removeKeepsActive(store: PreferencesStore) {
        store.useFile("a")
        store.useFile("b")
        assertEquals(listOf("b", "a"), store.recents())
        assertEquals("b", store.activeFile())
        store.removeRecent("b")
        assertEquals(listOf("a"), store.recents())
        assertEquals("b", store.activeFile())
        store.removeRecent("a")
        assertEquals(emptyList<String>(), store.recents())
        assertEquals("b", store.activeFile())
    }

    private suspend fun removeAbsentChangesNothing(store: PreferencesStore) {
        store.useFile("a")
        store.removeRecent("z")
        assertEquals(listOf("a"), store.recents())
        assertEquals("a", store.activeFile())
    }

    private suspend fun concurrentUseKeepsFiveDistinct(store: PreferencesStore) {
        val paths = (0 until 20).map { "/f$it" }
        withContext(Dispatchers.Default) {
            coroutineScope {
                paths.forEach { path -> launch { store.useFile(path) } }
            }
        }
        val recents = store.recents()
        assertEquals(5, recents.size)
        assertEquals(5, recents.toSet().size)
        assertTrue(paths.containsAll(recents))
        assertEquals(recents[0], store.activeFile())
    }

    // --- DataStore ---

    @Test
    fun dataStoreEmptyStore() = runTest { emptyStore(newDataStore()) }

    @Test
    fun dataStoreSixthDropsOldest() = runTest { sixthDropsOldest(newDataStore()) }

    @Test
    fun dataStoreUseAgainMovesToTop() = runTest { useAgainMovesToTop(newDataStore()) }

    @Test
    fun dataStoreRemoveKeepsActive() = runTest { removeKeepsActive(newDataStore()) }

    @Test
    fun dataStoreRemoveAbsentChangesNothing() = runTest { removeAbsentChangesNothing(newDataStore()) }

    @Test
    fun dataStoreConcurrentUseKeepsFiveDistinct() = runTest { concurrentUseKeepsFiveDistinct(newDataStore()) }

    // --- in memory ---

    @Test
    fun inMemoryEmptyStore() = runTest { emptyStore(InMemoryPreferencesStore()) }

    @Test
    fun inMemorySixthDropsOldest() = runTest { sixthDropsOldest(InMemoryPreferencesStore()) }

    @Test
    fun inMemoryUseAgainMovesToTop() = runTest { useAgainMovesToTop(InMemoryPreferencesStore()) }

    @Test
    fun inMemoryRemoveKeepsActive() = runTest { removeKeepsActive(InMemoryPreferencesStore()) }

    @Test
    fun inMemoryRemoveAbsentChangesNothing() = runTest { removeAbsentChangesNothing(InMemoryPreferencesStore()) }

    @Test
    fun inMemoryConcurrentUseKeepsFiveDistinct() = runTest { concurrentUseKeepsFiveDistinct(InMemoryPreferencesStore()) }
}
