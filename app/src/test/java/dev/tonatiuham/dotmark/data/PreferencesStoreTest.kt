package dev.tonatiuham.dotmark.data

import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PreferencesStoreTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun TestScope.newStore(): DataStorePreferencesStore =
        DataStorePreferencesStore.create(tmp.newFolder().resolve("prefs.preferences_pb"), backgroundScope)

    @Test
    fun useFileSetsActiveAndTopRecent() = runTest {
        val store = newStore()
        store.useFile("/a.md")
        assertEquals("/a.md", store.activeFile())
        assertEquals(listOf("/a.md"), store.recents())

        val other = newStore()
        assertEquals(null, other.activeFile())
        assertEquals(emptyList<String>(), other.recents())
    }
}
