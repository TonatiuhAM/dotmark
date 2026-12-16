package dev.tonatiuham.dotmark.ui

import android.app.Activity
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ApplicationProvider
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.RecentFile
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.settings.Accent
import dev.tonatiuham.dotmark.domain.settings.AppSettings
import dev.tonatiuham.dotmark.domain.settings.NotificationKind
import dev.tonatiuham.dotmark.domain.settings.ThemeMode
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_ACCENT_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_LEFT_HANDED_TAG
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_NOTIFICATION_SWITCH_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_NOTIFICATION_TIME_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_PATH_TAG
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_RECENT_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_REMOVE_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_SCREEN_TAG
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_SHOW_NOTES_TAG
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_STEP_DOWN_TAG
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_STEP_UP_TAG
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_STEP_VALUE_TAG
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_THEME_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.settings.SettingsCallbacks
import dev.tonatiuham.dotmark.ui.settings.SettingsScreen
import dev.tonatiuham.dotmark.ui.settings.TIME_PICKER_SAVE_TAG
import dev.tonatiuham.dotmark.ui.settings.TIME_PICKER_SHEET_TAG
import dev.tonatiuham.dotmark.ui.theme.DotmarkColors
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.color
import dev.tonatiuham.dotmark.ui.theme.dotmarkColors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate
import java.time.LocalTime

/**
 * SET-01 and SET-02 end to end over real temp files: the Configuración circle opens the settings, the eight sections come in the order
 * of spec 15 section 2, theme and accent re-theme the app live, the list options apply to the lists, the recents are
 * switched or removed, the system picker result is gated, back returns to where the settings were opened, the time
 * applies only with "Guardar hora" and the two permissions send the user to the system screens. Synthetic text only.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SettingsScreenTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 4)
    private lateinit var file: File
    private lateinit var preferences: InMemoryPreferencesStore
    private lateinit var container: AppContainer
    private lateinit var viewModel: AppViewModel
    private var granted = true
    private var colors: DotmarkColors? = null

    private fun bytesOf(lines: List<String>): ByteArray = lines.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)

    private fun newJournal(name: String, vararg lines: String): File =
        folder.newFile(name).also { it.writeBytes(bytesOf(listOf("# 2026", "", dayHeading(today)) + lines)) }

    /** Opens the app with the theme wrapped as [MainActivity] does it, so the settings change the theme live. */
    private fun launch(vararg lines: String) {
        file = newJournal("bujo.md", *lines)
        preferences = InMemoryPreferencesStore()
        val repository = testRepository(prefs = preferences, watcher = FakeFileWatcher(), debounceMillis = 50)
        runBlocking { repository.setActiveFile(file.absolutePath) }
        container = AppContainer(repository, preferences, PermissionChecker { granted }, Clock { today })
        viewModel = AppViewModel(container)
        rule.setContent {
            val stored by viewModel.settings.collectAsState()
            DotmarkTheme(themeMode = stored.themeMode, accent = stored.accent) {
                val current = LocalDotmarkColors.current
                SideEffect { colors = current }
                AppRoot(viewModel)
            }
        }
        waitFor { count(SHELL_TITLE_TAG, byTag = true) > 0 }
    }

    private fun count(text: String, byTag: Boolean = false): Int =
        if (byTag) {
            rule.onAllNodesWithTag(text).fetchSemanticsNodes().size
        } else {
            rule.onAllNodesWithText(text).fetchSemanticsNodes().size
        }

    /** Polls [condition] in real time: file writes run on another thread, so the test clock alone could give up early. */
    private fun waitFor(timeoutMillis: Long = 10_000, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMillis
        rule.waitForIdle()
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "condition not met after $timeoutMillis ms" }
            Thread.sleep(10)
            rule.waitForIdle()
        }
    }

    private fun stored(): AppSettings = runBlocking { preferences.settings().first() }

    private fun openSettings() {
        rule.onNodeWithContentDescription("Configuración").performClick()
        waitFor { count(SETTINGS_SCREEN_TAG, byTag = true) > 0 }
    }

    private fun back() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private fun title(): String = textOf(SHELL_TITLE_TAG) ?: error("no title")

    private fun top(text: String): Float = rule.onNodeWithText(text).fetchSemanticsNode().positionInRoot.y

    private fun click(tag: String) {
        rule.onNodeWithTag(tag).performScrollTo().performClick()
        rule.waitForIdle()
    }

    @Test
    fun theRailOpensTheSettingsWithTheEightSectionsInTheOrderOfSpec15() {
        launch("- [ ] una")

        openSettings()

        rule.onNodeWithText("Configuración").assertIsDisplayed()
        val sections = listOf(
            "Archivo activo", "Modo zurdo", "Tema", "Color de acento", "Notificaciones",
            "Mostrar las notas de hoy en Pendientes", "Terminadas recientes en el home", "Permiso de almacenamiento",
        )
        val tops = sections.map(::top)
        assertEquals("top to bottom, in the order of the table", tops.sorted(), tops)
        assertEquals("no section repeats a position", tops.size, tops.toSet().size)
        listOf("Claro", "Oscuro", "Automático", "Ritual de migración", "Revisión de la tarde", "Revisión de la noche")
            .forEach { assertEquals(it, 1, count(it)) }
        assertEquals("09:00", stored().notification(NotificationKind.RITUAL).time.toString())
    }

    @Test
    fun oscuroAndAnAccentSwatchReThemeTheAppAtOnceAndKeepEachOther() {
        launch("- [ ] una")
        openSettings()
        assertEquals("Automático starts light under test", dotmarkColors(dark = false, Accent.MAUVE).background, colors!!.background)

        click(SETTINGS_THEME_TAG_PREFIX + "DARK")

        waitFor { colors!!.background == dotmarkColors(dark = true, Accent.MAUVE).background }
        assertEquals(ThemeMode.DARK, stored().themeMode)

        click(SETTINGS_ACCENT_TAG_PREFIX + "TEAL")

        waitFor { colors!!.accent == Accent.TEAL.color() }
        assertEquals("the accent leaves the theme as chosen", dotmarkColors(dark = true, Accent.TEAL).background, colors!!.background)
        assertEquals(Accent.TEAL, stored().accent)
        back()
        assertEquals("Pendientes", title())
        rule.onNodeWithContentDescription("Agregar").assertIsDisplayed()
        assertEquals(Accent.TEAL.color(), colors!!.accent)
    }

    @Test
    fun showNotesOffHidesTheNotesAndTheStepperAtZeroHidesVerTodas() {
        launch("- [ ] tarea del día", "- nota del día", "- [x] hecha")
        // The rows start under the circles' room (ADR-247): the last items are scrolled to.
        rule.onNodeWithText("nota del día").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag(SHELL_LIST_TAG).performScrollToNode(hasText("Ver todas"))
        rule.onNodeWithText("Ver todas").assertIsDisplayed()
        // Back at the top, the controls the scroll hid are there again. With the block headers (ADR-248) the list is long enough
        // to hide them, so it goes back up as a finger takes it, which shows them.
        rule.onNodeWithTag(SHELL_LIST_TAG).performScrollToNode(hasTestTag(SHELL_TITLE_TAG))
        rule.onNodeWithTag(SHELL_LIST_TAG).performTouchInput { swipeDown() }
        rule.mainClock.advanceTimeBy(2_000)
        rule.waitForIdle()
        openSettings()

        click(SETTINGS_SHOW_NOTES_TAG)
        repeat(5) { click(SETTINGS_STEP_DOWN_TAG) }

        assertTrue(!stored().showNotes)
        assertEquals(0, stored().recentDoneCount)
        rule.onNodeWithTag(SETTINGS_STEP_VALUE_TAG).assertTextEquals("0")
        rule.onNodeWithTag(SETTINGS_STEP_DOWN_TAG).assertIsNotEnabled()
        back()
        waitFor { count("nota del día") == 0 && count("Ver todas") == 0 }
        rule.onNodeWithText("tarea del día").assertIsDisplayed()
    }

    @Test
    fun aStoredOffStillMeansOffUnderTheNewLabelOfTheNotesSetting() {
        launch("- [ ] tarea del día", "- nota del día")
        runBlocking { preferences.setShowNotes(false) }
        waitFor { !viewModel.settings.value.showNotes }

        openSettings()

        assertEquals("the new label is the only one", 1, count("Mostrar las notas de hoy en Pendientes"))
        assertEquals("the old label is gone", 0, count("Mostrar notas en " + "las listas"))
        val state = rule.onNodeWithTag(SETTINGS_SHOW_NOTES_TAG).fetchSemanticsNode().config.getOrNull(SemanticsProperties.ToggleableState)
        assertEquals("the stored value is shown as off", androidx.compose.ui.state.ToggleableState.Off, state)
        assertTrue("the stored value is still off", !stored().showNotes)
        back()
        waitFor { count("nota del día") == 0 }
        rule.onNodeWithText("tarea del día").assertIsDisplayed()
    }

    @Test
    fun theNotesSwitchHidesTodaysNotesInPendientesAndChangesNothingInNotas() {
        launch("- [ ] tarea del día", "- nota del día")
        openSettings()

        click(SETTINGS_SHOW_NOTES_TAG)
        assertTrue(!stored().showNotes)
        back()
        waitFor { count("nota del día") == 0 }
        rule.onNodeWithText("tarea del día").assertIsDisplayed()

        rule.runOnUiThread { viewModel.navigate(Screen.Entries(ListScreen.NOTAS)) }
        waitFor { count("nota del día") > 0 }
        rule.onNodeWithText("nota del día").assertIsDisplayed()
    }

    @Test
    fun theStepperDisablesItsPlusAtTwenty() {
        launch("- [ ] una")
        runBlocking { preferences.setRecentDoneCount(19) }
        openSettings()

        click(SETTINGS_STEP_UP_TAG)

        rule.onNodeWithTag(SETTINGS_STEP_VALUE_TAG).assertTextEquals("20")
        rule.onNodeWithTag(SETTINGS_STEP_UP_TAG).assertIsNotEnabled()
        assertEquals(20, stored().recentDoneCount)
    }

    @Test
    fun changingOneSettingKeepsTheOtherStoredOnes() {
        launch("- [ ] una")
        runBlocking { preferences.setAccent(Accent.PEACH) }
        openSettings()
        val before = stored()

        click(SETTINGS_THEME_TAG_PREFIX + "LIGHT")
        click(SETTINGS_LEFT_HANDED_TAG)

        assertEquals(before.copy(themeMode = ThemeMode.LIGHT, leftHanded = true), stored())
        assertEquals(Accent.PEACH, stored().accent)
    }

    @Test
    fun aDeletedRecentIsDimmedAndNotClickableAndQuitarRemovesIt() {
        launch("- [ ] una")
        val other = newJournal("otro.md", "- [ ] dos")
        runBlocking {
            container.repository.setActiveFile(other.absolutePath)
            assertTrue(file.delete())
            container.repository.refresh()
        }
        openSettings()

        val gone = SETTINGS_RECENT_TAG_PREFIX + file.absolutePath
        rule.onNodeWithTag(gone).assertHasNoClickAction()
        rule.onNodeWithTag(SETTINGS_RECENT_TAG_PREFIX + other.absolutePath).assertHasClickAction()
        // The remove button is a small one with no text (spec 15 section 4.1), read "Quitar" and the path (ADR-209).
        assertEquals(1, removeButtons())

        click(SETTINGS_REMOVE_TAG_PREFIX + file.absolutePath)

        waitFor { count(gone, byTag = true) == 0 }
        assertEquals(0, removeButtons())
        rule.onNodeWithTag(SETTINGS_RECENT_TAG_PREFIX + other.absolutePath).assertIsDisplayed()
    }

    private fun removeButtons(): Int = rule.onAllNodes(
        androidx.compose.ui.test.SemanticsMatcher("read Quitar and a path") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().any { it.startsWith("Quitar ") }
        },
    ).fetchSemanticsNodes().size

    @Test
    fun tappingAnAvailableRecentSwitchesTheActiveFile() {
        launch("- [ ] una")
        val other = newJournal("otro.md", "- [ ] dos")
        runBlocking { container.repository.setActiveFile(other.absolutePath) }
        openSettings()
        waitFor { count(SETTINGS_PATH_TAG, byTag = true) > 0 }
        assertEquals(other.absolutePath, textOf(SETTINGS_PATH_TAG))

        click(SETTINGS_RECENT_TAG_PREFIX + file.absolutePath)

        waitFor { textOf(SETTINGS_PATH_TAG) == file.absolutePath }
        back()
        waitFor { count("una") > 0 }
    }

    private fun textOf(tag: String): String? =
        rule.onAllNodesWithTag(tag).fetchSemanticsNodes().firstOrNull()
            ?.config?.getOrNull(SemanticsProperties.Text)?.joinToString { it.text }

    @Test
    fun backFromTheSettingsReturnsToTheScreenTheyWereOpenedFrom() {
        launch("- [ ] una")
        rule.runOnUiThread { viewModel.navigate(Screen.Entries(ListScreen.TERMINADAS)) }
        rule.waitForIdle()
        assertEquals("Terminadas", title())

        openSettings()
        back()

        assertEquals("Terminadas", title())
    }

    @Test
    fun aTwoHundredCharacterPathShowsOnOneLine() {
        val path = "/storage/emulated/0/" + "a".repeat(180) + ".md"
        rule.setContent {
            DotmarkTheme {
                SettingsScreen(
                    settings = AppSettings(),
                    activePath = path,
                    recentFiles = listOf(RecentFile(path, available = true)),
                    message = null,
                    storageGranted = true,
                    notificationsBlocked = false,
                    callbacks = SettingsCallbacks(),
                )
            }
        }

        val results = mutableListOf<TextLayoutResult>()
        rule.onNodeWithTag(SETTINGS_PATH_TAG).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action
            ?.invoke(results)
        assertEquals(1, results.single().lineCount)
        assertEquals("the text itself is kept whole", path, textOf(SETTINGS_PATH_TAG))
        results.clear()
        rule.onNodeWithTag(SETTINGS_RECENT_TAG_PREFIX + path).assertHasClickAction()
    }

    /** The text a recent row draws: the first text under its tag, in the unmerged tree (the "Quitar" text comes after it). */
    private fun labelOf(tag: String): String =
        rule.onAllNodes(
            androidx.compose.ui.test.hasAnyAncestor(androidx.compose.ui.test.hasTestTag(tag)) and
                androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(SemanticsProperties.Text),
            useUnmergedTree = true,
        ).fetchSemanticsNodes().first().config[SemanticsProperties.Text].joinToString { it.text }

    private fun composeSettingsWithRecents(recents: List<RecentFile>, activePath: String?, callbacks: SettingsCallbacks = SettingsCallbacks()) {
        rule.setContent {
            DotmarkTheme {
                SettingsScreen(
                    settings = AppSettings(),
                    activePath = activePath,
                    recentFiles = recents,
                    message = null,
                    storageGranted = true,
                    notificationsBlocked = false,
                    callbacks = callbacks,
                )
            }
        }
    }

    @Test
    fun theRecentsShowTheFileNameAndOnlyRepeatedNamesShowTheirFolderAndTheActivePathKeepsTheFullPath() {
        val recents = listOf(
            RecentFile("/s/notas/j.md", available = true),
            RecentFile("/s/trabajo/j.md", available = true),
            RecentFile("/s/k.md", available = true),
        )
        composeSettingsWithRecents(recents, activePath = "/s/notas/j.md")

        assertEquals(listOf("notas/j.md", "trabajo/j.md", "k.md"), recents.map { labelOf(SETTINGS_RECENT_TAG_PREFIX + it.path) })
        assertEquals("the active path line keeps the full path (Q8)", "/s/notas/j.md", textOf(SETTINGS_PATH_TAG))
    }

    @Test
    fun aRecentRowIsReadByTalkBackAsItsFullPathAndAnUnavailableOnesQuitarStaysQuitarWithTheFullPath() {
        composeSettingsWithRecents(
            listOf(RecentFile("/a/gone.md", available = false), RecentFile("/a/here.md", available = true)),
            activePath = null,
        )

        assertEquals("gone.md", labelOf(SETTINGS_RECENT_TAG_PREFIX + "/a/gone.md"))
        rule.onNodeWithContentDescription("/a/gone.md").assertExists()
        rule.onNodeWithContentDescription("/a/here.md").assertExists()
        rule.onNodeWithContentDescription("Quitar /a/gone.md").assertHasClickAction()
        assertEquals("no recent draws its full path as text", 0, count("/a/gone.md") + count("/a/here.md"))
    }

    @Test
    fun tappingTheRowLabelledWithAFileNameOpensItsExactStoredPath() {
        val opened = mutableListOf<String>()
        composeSettingsWithRecents(
            listOf(RecentFile("/s/notas/j.md", available = true), RecentFile("/s/trabajo/j.md", available = true), RecentFile("/s/k.md", available = true)),
            activePath = null,
            callbacks = SettingsCallbacks(onRecent = { opened += it }),
        )

        click(SETTINGS_RECENT_TAG_PREFIX + "/s/k.md")
        rule.onNodeWithText("trabajo/j.md").performScrollTo().performClick()

        assertEquals(listOf("/s/k.md", "/s/trabajo/j.md"), opened)
    }

    @Test
    fun theTimeAppliesOnlyWithGuardarHoraAndBackKeepsTheStoredOne() {
        val times = mutableListOf<Pair<NotificationKind, LocalTime>>()
        rule.setContent {
            DotmarkTheme {
                SettingsScreen(
                    settings = AppSettings(),
                    activePath = null,
                    recentFiles = emptyList(),
                    message = null,
                    storageGranted = true,
                    notificationsBlocked = false,
                    callbacks = SettingsCallbacks(onNotificationTime = { kind, time -> times += kind to time }),
                )
            }
        }

        click(SETTINGS_NOTIFICATION_TIME_TAG_PREFIX + "NIGHT")
        rule.onNodeWithTag(TIME_PICKER_SHEET_TAG).assertIsDisplayed()
        rule.onNodeWithText("Guardar hora").assertIsDisplayed()
        // On the small test window the sheet covers the scrim, so the sheet is closed with back, the other way out.
        back()
        waitFor { count(TIME_PICKER_SAVE_TAG, byTag = true) == 0 }
        assertTrue("closing the sheet stores nothing", times.isEmpty())

        click(SETTINGS_NOTIFICATION_TIME_TAG_PREFIX + "NIGHT")
        rule.onNodeWithText("Guardar hora").performClick()
        waitFor { count(TIME_PICKER_SAVE_TAG, byTag = true) == 0 }
        assertEquals(listOf(NotificationKind.NIGHT to LocalTime.of(19, 0)), times)
    }

    @Test
    fun theStepperButtonsAreReadAsReducirYAumentarTerminadasRecientesAndKeepTheirGlyphs() {
        rule.setContent {
            DotmarkTheme {
                SettingsScreen(
                    settings = AppSettings(),
                    activePath = "/a/b.md",
                    recentFiles = emptyList(),
                    message = null,
                    storageGranted = true,
                    notificationsBlocked = false,
                    callbacks = SettingsCallbacks(),
                )
            }
        }

        fun config(tag: String) = rule.onNodeWithTag(tag).performScrollTo().fetchSemanticsNode().config

        assertEquals("Reducir terminadas recientes", config(SETTINGS_STEP_DOWN_TAG)[SemanticsProperties.ContentDescription].single())
        assertEquals("Aumentar terminadas recientes", config(SETTINGS_STEP_UP_TAG)[SemanticsProperties.ContentDescription].single())
        // Sighted users still see the glyphs (the minus sign of the mockup, spec 15 section 4.1), and both stay clickable buttons.
        rule.onNodeWithTag(SETTINGS_STEP_DOWN_TAG).assertTextContains("−")
        rule.onNodeWithTag(SETTINGS_STEP_UP_TAG).assertTextContains("+")
        assertEquals(Role.Button, config(SETTINGS_STEP_UP_TAG)[SemanticsProperties.Role])
    }

    @Test
    fun theControlsThatOnlyHaveAGlyphOrATimeSayWhatTheyBelongTo() {
        rule.setContent {
            DotmarkTheme {
                SettingsScreen(
                    settings = AppSettings(),
                    activePath = "/a/b.md",
                    recentFiles = listOf(RecentFile("/a/gone.md", available = false)),
                    message = null,
                    storageGranted = true,
                    notificationsBlocked = false,
                    callbacks = SettingsCallbacks(),
                )
            }
        }

        fun description(tag: String) = rule.onNodeWithTag(tag).performScrollTo().fetchSemanticsNode()
            .config[SemanticsProperties.ContentDescription].single()

        assertEquals("Teal", description(SETTINGS_ACCENT_TAG_PREFIX + "TEAL"))
        assertEquals("Rosewater", description(SETTINGS_ACCENT_TAG_PREFIX + "ROSEWATER"))
        assertEquals("Ritual de migración", description(SETTINGS_NOTIFICATION_SWITCH_TAG_PREFIX + "RITUAL"))
        assertEquals("Revisión de la noche 19:00", description(SETTINGS_NOTIFICATION_TIME_TAG_PREFIX + "NIGHT"))
        assertEquals("Quitar /a/gone.md", description(SETTINGS_REMOVE_TAG_PREFIX + "/a/gone.md"))
        // The visible text is still what it was: the time button keeps its "09:00" for sighted users.
        rule.onNodeWithTag(SETTINGS_NOTIFICATION_TIME_TAG_PREFIX + "RITUAL").performScrollTo().assertTextContains("09:00")
    }

    @Test
    fun turningANotificationOnRequestsTheNotificationPermissionAndStoresTheSwitch() {
        launch("- [ ] una")
        openSettings()
        val switch = SETTINGS_NOTIFICATION_SWITCH_TAG_PREFIX + "AFTERNOON"
        click(switch)
        assertTrue("turning it off stores it and asks for nothing", !stored().notification(NotificationKind.AFTERNOON).enabled)
        assertNull(shadowOf(rule.activity).lastRequestedPermission)

        click(switch)

        assertTrue(stored().notification(NotificationKind.AFTERNOON).enabled)
        val request = shadowOf(rule.activity).lastRequestedPermission
        assertNotNull("POST_NOTIFICATIONS was requested", request)
        assertEquals(listOf("android.permission.POST_NOTIFICATIONS"), request.requestedPermissions.toList())
    }

    @Test
    fun blockedNotificationsShowTheLineAndConcederOpensTheNotificationSettingsOfTheApp() {
        val manager = ApplicationProvider.getApplicationContext<android.app.Application>()
            .getSystemService(NotificationManager::class.java)
        shadowOf(manager).setNotificationsEnabled(false)
        launch("- [ ] una")
        openSettings()

        rule.onNodeWithText("Las notificaciones están desactivadas en el sistema.").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Conceder").performScrollTo().performClick()

        val started = shadowOf(rule.activity.application).nextStartedActivity
        assertEquals(Settings.ACTION_APP_NOTIFICATION_SETTINGS, started.action)
        assertEquals(rule.activity.packageName, started.getStringExtra(Settings.EXTRA_APP_PACKAGE))
    }

    @Test
    fun enabledNotificationsShowNoBlockLine() {
        launch("- [ ] una")
        openSettings()

        assertEquals(0, count("Las notificaciones están desactivadas en el sistema."))
    }

    @Test
    fun theStoragePermissionIsReadAgainOnResumeAndConcederAccesoOrAdministrarOpensTheAllFilesScreen() {
        granted = false
        launch("- [ ] una")
        openSettings()
        rule.onNodeWithText("No concedido").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Conceder acceso").performScrollTo().performClick()
        assertTheAllFilesScreenOpened()

        granted = true
        rule.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        waitFor { count("Concedido") == 1 }

        // Granted, the button is "Administrar" and opens the same screen (spec 15 section 4.1, ADR-245).
        rule.onNodeWithText("Administrar").performScrollTo().performClick()
        assertTheAllFilesScreenOpened()
    }

    private fun assertTheAllFilesScreenOpened() {
        val started = shadowOf(rule.activity.application).nextStartedActivity
        assertEquals(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, started.action)
        assertEquals("package:" + rule.activity.packageName, started.dataString)
    }

    // ---- the system picker ---------------------------------------------------------------------------------------

    private fun openPicker(): Intent {
        rule.onNodeWithText("Elegir otro").performScrollTo().performClick()
        rule.waitForIdle()
        val started = shadowOf(rule.activity).nextStartedActivityForResult
        assertNotNull("the document picker was launched", started)
        return started.intent
    }

    private fun deliver(request: Intent, authority: String, documentId: String) {
        val uri = Uri.Builder().scheme("content").authority(authority).appendPath("document").appendPath(documentId).build()
        rule.runOnUiThread { shadowOf(rule.activity).receiveResult(request, Activity.RESULT_OK, Intent().setData(uri)) }
        rule.waitForIdle()
    }

    @Test
    fun elegirOtroOpensTheDocumentPickerForTheFourMarkdownTypes() {
        launch("- [ ] una")
        openSettings()

        val request = openPicker()

        assertEquals(Intent.ACTION_OPEN_DOCUMENT, request.action)
        assertEquals(
            listOf("text/markdown", "text/x-markdown", "text/plain", "application/octet-stream"),
            request.getStringArrayExtra(Intent.EXTRA_MIME_TYPES)!!.toList(),
        )
    }

    @Test
    fun aPickedLocalMarkdownFileBecomesTheActiveOneAndAnEmptyOneShowsTheEmptyLists() {
        launch("- [ ] una")
        val empty = folder.newFile("vacio.md")
        openSettings()
        val request = openPicker()

        deliver(request, "com.android.externalstorage.documents", "raw:" + empty.absolutePath)

        waitFor { textOf(SETTINGS_PATH_TAG) == empty.absolutePath }
        assertEquals(0, count("Elige un archivo .md."))
        back()
        waitFor { count("No tienes tareas pendientes") > 0 }
        assertArrayEquals("the picked file is only read", ByteArray(0), empty.readBytes())
    }

    @Test
    fun aPickedNonMarkdownOrNonLocalFileShowsItsShortMessageAndKeepsTheCurrentFile() {
        launch("- [ ] una")
        val text = folder.newFile("notas.txt")
        openSettings()

        deliver(openPicker(), "com.android.externalstorage.documents", "raw:" + text.absolutePath)
        waitFor { count("Elige un archivo .md.") > 0 }
        assertEquals(file.absolutePath, textOf(SETTINGS_PATH_TAG))

        deliver(openPicker(), "com.google.android.apps.docs.storage", "document:1")
        waitFor { count("No se pudo usar ese archivo. Elige uno del almacenamiento del teléfono.") > 0 }
        assertEquals(file.absolutePath, textOf(SETTINGS_PATH_TAG))
    }

    @Test
    fun cancellingThePickerKeepsTheCurrentFileAndShowsNoMessage() {
        launch("- [ ] una")
        openSettings()
        val request = openPicker()

        rule.runOnUiThread { shadowOf(rule.activity).receiveResult(request, Activity.RESULT_CANCELED, null) }
        rule.waitForIdle()

        assertEquals(file.absolutePath, textOf(SETTINGS_PATH_TAG))
        assertEquals(0, count("Elige un archivo .md."))
        assertEquals(0, count("No se pudo usar ese archivo. Elige uno del almacenamiento del teléfono."))
    }
}
