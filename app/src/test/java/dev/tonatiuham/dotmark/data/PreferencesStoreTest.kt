package dev.tonatiuham.dotmark.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.tonatiuham.dotmark.domain.settings.Accent
import dev.tonatiuham.dotmark.domain.settings.AppSettings
import dev.tonatiuham.dotmark.domain.settings.NotificationKind
import dev.tonatiuham.dotmark.domain.settings.NotificationSetting
import dev.tonatiuham.dotmark.domain.settings.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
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
import java.time.LocalDate
import java.time.LocalTime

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

    @Test
    fun aCorruptPreferencesFileReadsAsEmptyDefaultsAndStaysUsable() = runTest {
        val file = tmp.newFolder().resolve("prefs.preferences_pb")
        file.writeBytes(ByteArray(64) { (it * 31 + 7).toByte() })
        val store = DataStorePreferencesStore.create(file, backgroundScope)

        assertNull(store.activeFile())
        assertEquals(emptyList<String>(), store.recents())
        assertEquals(AppSettings(), store.settings().first())

        store.useFile("/a.md")
        assertEquals("/a.md", store.activeFile())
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

    // --- settings (SET-01, SET-02, RIT-02) ---

    private suspend fun settingsDefaults(store: PreferencesStore) {
        val settings = store.settings().first()
        assertEquals(
            AppSettings(
                themeMode = ThemeMode.AUTOMATIC,
                accent = Accent.MAUVE,
                leftHanded = false,
                notifications = listOf(
                    NotificationSetting(NotificationKind.RITUAL, true, LocalTime.of(9, 0)),
                    NotificationSetting(NotificationKind.AFTERNOON, true, LocalTime.of(14, 0)),
                    NotificationSetting(NotificationKind.NIGHT, true, LocalTime.of(19, 0)),
                ),
                showNotes = true,
                recentDoneCount = 5,
                lastRitualDate = null,
            ),
            settings,
        )
    }

    private suspend fun settersEmitNewValues(store: PreferencesStore) {
        store.setThemeMode(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, store.settings().first().themeMode)
        store.setAccent(Accent.RED)
        assertEquals(Accent.RED, store.settings().first().accent)
        store.setLeftHanded(true)
        assertTrue(store.settings().first().leftHanded)
        store.setShowNotes(false)
        assertEquals(false, store.settings().first().showNotes)
        store.setNotificationEnabled(NotificationKind.AFTERNOON, false)
        store.setNotificationTime(NotificationKind.NIGHT, LocalTime.of(21, 45))
        val settings = store.settings().first()
        assertEquals(NotificationSetting(NotificationKind.RITUAL, true, LocalTime.of(9, 0)), settings.notification(NotificationKind.RITUAL))
        assertEquals(NotificationSetting(NotificationKind.AFTERNOON, false, LocalTime.of(14, 0)), settings.notification(NotificationKind.AFTERNOON))
        assertEquals(NotificationSetting(NotificationKind.NIGHT, true, LocalTime.of(21, 45)), settings.notification(NotificationKind.NIGHT))
    }

    private suspend fun recentDoneCountIsClamped(store: PreferencesStore) {
        store.setRecentDoneCount(25)
        assertEquals(20, store.settings().first().recentDoneCount)
        store.setRecentDoneCount(-1)
        assertEquals(0, store.settings().first().recentDoneCount)
        store.setRecentDoneCount(0)
        assertEquals(0, store.settings().first().recentDoneCount)
        store.setRecentDoneCount(20)
        assertEquals(20, store.settings().first().recentDoneCount)
    }

    private suspend fun concurrentSettingChangesBothPersist(store: PreferencesStore) {
        withContext(Dispatchers.Default) {
            coroutineScope {
                launch { store.setThemeMode(ThemeMode.LIGHT) }
                launch { store.setAccent(Accent.TEAL) }
                launch { store.setLeftHanded(true) }
                launch { store.setShowNotes(false) }
                launch { store.setRecentDoneCount(7) }
                launch { store.setNotificationEnabled(NotificationKind.NIGHT, false) }
                launch { store.setLastRitualDate(LocalDate.of(2026, 12, 4)) }
            }
        }
        val settings = store.settings().first()
        assertEquals(ThemeMode.LIGHT, settings.themeMode)
        assertEquals(Accent.TEAL, settings.accent)
        assertTrue(settings.leftHanded)
        assertEquals(false, settings.showNotes)
        assertEquals(7, settings.recentDoneCount)
        assertEquals(false, settings.notification(NotificationKind.NIGHT).enabled)
        assertEquals(LocalDate.of(2026, 12, 4), settings.lastRitualDate)
    }

    private suspend fun ritualDateRoundTripsAndClears(store: PreferencesStore) {
        store.setLastRitualDate(LocalDate.of(2026, 12, 4))
        assertEquals(LocalDate.of(2026, 12, 4), store.settings().first().lastRitualDate)
        store.setLastRitualDate(null)
        assertNull(store.settings().first().lastRitualDate)
    }

    private suspend fun settingsDoNotTouchFileState(store: PreferencesStore) {
        store.useFile("/a.md")
        store.setThemeMode(ThemeMode.DARK)
        store.setLastRitualDate(LocalDate.of(2026, 12, 4))
        assertEquals("/a.md", store.activeFile())
        assertEquals(listOf("/a.md"), store.recents())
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

    @Test
    fun dataStoreSettingsDefaults() = runTest { settingsDefaults(newDataStore()) }

    @Test
    fun dataStoreSettersEmitNewValues() = runTest { settersEmitNewValues(newDataStore()) }

    @Test
    fun dataStoreRecentDoneCountIsClamped() = runTest { recentDoneCountIsClamped(newDataStore()) }

    @Test
    fun dataStoreConcurrentSettingChangesBothPersist() = runTest { concurrentSettingChangesBothPersist(newDataStore()) }

    @Test
    fun dataStoreRitualDateRoundTripsAndClears() = runTest { ritualDateRoundTripsAndClears(newDataStore()) }

    @Test
    fun dataStoreSettingsDoNotTouchFileState() = runTest { settingsDoNotTouchFileState(newDataStore()) }

    @Test
    fun dataStoreSettingsAreReadBackByASecondInstanceOverTheSameFile() = runTest {
        val file = tmp.newFolder().resolve("prefs.preferences_pb")
        val firstScope = Job()
        val first = DataStorePreferencesStore.create(file, CoroutineScope(firstScope))
        first.setThemeMode(ThemeMode.LIGHT)
        first.setAccent(Accent.PEACH)
        first.setLeftHanded(true)
        first.setNotificationTime(NotificationKind.RITUAL, LocalTime.of(7, 30))
        first.setNotificationEnabled(NotificationKind.NIGHT, false)
        first.setShowNotes(false)
        first.setRecentDoneCount(12)
        first.setLastRitualDate(LocalDate.of(2026, 12, 4))
        val expected = first.settings().first()
        firstScope.cancelAndJoin()

        val second = DataStorePreferencesStore.create(file, backgroundScope)
        assertEquals(expected, second.settings().first())
        assertEquals(ThemeMode.LIGHT, expected.themeMode)
        assertEquals(LocalTime.of(7, 30), expected.notification(NotificationKind.RITUAL).time)
        assertEquals(12, expected.recentDoneCount)
    }

    @Test
    fun dataStoreRitualDateIsStoredAsIsoUnderItsOwnKey() = runTest {
        val raw = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { tmp.newFolder().resolve("prefs.preferences_pb") },
        )
        val store = DataStorePreferencesStore(raw)
        store.setLastRitualDate(LocalDate.of(2026, 12, 4))
        assertEquals("2026-12-04", raw.data.first()[stringPreferencesKey("last_ritual_date")])
        assertNull(raw.data.first()[stringPreferencesKey("active_file")])
    }

    @Test
    fun dataStoreUnparseableStoredValuesReadAsDefaults() = runTest {
        val raw = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { tmp.newFolder().resolve("prefs.preferences_pb") },
        )
        val store = DataStorePreferencesStore(raw)
        raw.edit {
            it[stringPreferencesKey("last_ritual_date")] = "garbage"
            it[stringPreferencesKey("theme_mode")] = "SEPIA"
            it[stringPreferencesKey("accent")] = "NOT_A_COLOR"
            it[intPreferencesKey("notif_ritual_time")] = 99999
            it[intPreferencesKey("recent_done_count")] = 400
        }
        val settings = store.settings().first()
        assertNull(settings.lastRitualDate)
        assertEquals(ThemeMode.AUTOMATIC, settings.themeMode)
        assertEquals(Accent.MAUVE, settings.accent)
        assertEquals(LocalTime.of(9, 0), settings.notification(NotificationKind.RITUAL).time)
        assertEquals(20, settings.recentDoneCount)
    }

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

    @Test
    fun inMemorySettingsDefaults() = runTest { settingsDefaults(InMemoryPreferencesStore()) }

    @Test
    fun inMemorySettersEmitNewValues() = runTest { settersEmitNewValues(InMemoryPreferencesStore()) }

    @Test
    fun inMemoryRecentDoneCountIsClamped() = runTest { recentDoneCountIsClamped(InMemoryPreferencesStore()) }

    @Test
    fun inMemoryConcurrentSettingChangesBothPersist() = runTest { concurrentSettingChangesBothPersist(InMemoryPreferencesStore()) }

    @Test
    fun inMemoryRitualDateRoundTripsAndClears() = runTest { ritualDateRoundTripsAndClears(InMemoryPreferencesStore()) }

    @Test
    fun inMemorySettingsDoNotTouchFileState() = runTest { settingsDoNotTouchFileState(InMemoryPreferencesStore()) }
}
