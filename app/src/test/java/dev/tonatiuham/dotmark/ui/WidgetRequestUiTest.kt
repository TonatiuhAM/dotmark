package dev.tonatiuham.dotmark.ui

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import dev.tonatiuham.dotmark.DotmarkApp
import dev.tonatiuham.dotmark.MainActivity
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.FileRepository
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.DayFilter
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_TEXT_TAG
import dev.tonatiuham.dotmark.ui.sheets.EDIT_TEXT_TAG
import dev.tonatiuham.dotmark.widget.WidgetRequest
import dev.tonatiuham.dotmark.widget.toIntent
import dev.tonatiuham.dotmark.widget.toWidgetRequest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

/**
 * What the app does with a request from the widget (spec 12 §3, §4 and §6; D-09, D-10): it waits for the file, then only
 * navigates. "+" opens the "Crear" panel on Tarea with its field focused, also on a cold start; without a file the request is
 * dropped. A task shows Pendientes with its row as the scroll target, clearing only a Pendientes filter that hid it; "+N más"
 * shows Pendientes and a message only opens the app. The real MainActivity hands a request over once, also while it is open.
 * No request writes: the journal's bytes are the same after every case (T-06-11). Synthetic journal in a temp folder.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp", shadows = [AllFilesAccessEnvironment::class])
class WidgetRequestUiTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private val day = LocalDate.of(2026, 12, 1)

    /** The date the app holds: the day after [day] unless a case sets another. */
    private var clockDay: LocalDate = day.plusDays(1)
    private lateinit var file: File
    private lateinit var original: ByteArray
    private lateinit var repository: FileRepository
    private lateinit var preferences: InMemoryPreferencesStore
    private lateinit var viewModel: AppViewModel

    private fun journal(vararg lines: String) {
        file = folder.newFile("bujo.md")
        original = (listOf("# 2026", "", dayHeading(day)) + lines).joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)
        file.writeBytes(original)
    }

    /** The app's objects over [journal], with the repository not started yet (as at a cold start). */
    private fun app() {
        preferences = InMemoryPreferencesStore()
        repository = testRepository(prefs = preferences, watcher = FakeFileWatcher())
        val container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { clockDay })
        viewModel = AppViewModel(container)
    }

    private fun show() = rule.setContent { AppRoot(viewModel, paneLayout = PaneLayout.ONE) }

    /** The app open on the loaded [journal]. */
    private fun loaded(vararg lines: String) {
        journal(*lines)
        app()
        runBlocking { repository.setActiveFile(file.absolutePath) }
        show()
        waitFor { count(SHELL_TITLE_TAG) == 1 && viewModel.current.value != null }
    }

    private fun request(request: WidgetRequest) = rule.runOnUiThread { viewModel.onWidgetRequest(request) }

    private fun count(tag: String) = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    /** Polls [condition] in real time: the file is read on another thread. */
    private fun waitFor(what: String = "condition", condition: () -> Boolean) {
        val end = System.currentTimeMillis() + 10_000
        rule.waitForIdle()
        while (!condition()) {
            if (System.currentTimeMillis() >= end) throw AssertionError("$what not met")
            Thread.sleep(10)
            rule.waitForIdle()
        }
    }

    /** The "Crear" panel is open on Tarea, with the text field focused (spec 07 §4.1, ADR-094). */
    private fun assertComposerOnTareaFocused() {
        waitFor("the composer is open") { count(COMPOSER_TEXT_TAG) == 1 }
        waitFor("its field is focused") {
            rule.onNodeWithTag(COMPOSER_TEXT_TAG).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) == true
        }
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).assertIsFocused()
        rule.onNode(hasText("Tarea") and isSelectable()).assertIsSelected()
    }

    private fun assertNothingWritten() = assertArrayEquals("the journal is unchanged", original, file.readBytes())

    @Test
    fun createOverALoadedJournalOpensTheComposerOnTareaWithTheFieldFocused() {
        loaded("- [ ] uno", "- [ ] dos")

        request(WidgetRequest.Create)

        assertComposerOnTareaFocused()
        assertEquals("planned on the loaded file", file.absolutePath, viewModel.composer.value?.path)
        assertEquals(Screen.Home, viewModel.screen.value)
        assertNothingWritten()
    }

    @Test
    fun createOnAColdStartOpensTheComposerOnceTheJournalIsLoaded() {
        journal("- [ ] uno")
        app()
        runBlocking { preferences.useFile(file.absolutePath) }
        assertEquals(RepositoryState.Loading, repository.state.value)

        request(WidgetRequest.Create)
        rule.waitForIdle()
        assertNull("nothing opens before the file is loaded", viewModel.composer.value)

        show()

        assertComposerOnTareaFocused()
        assertEquals("planned on the loaded file", file.absolutePath, viewModel.composer.value?.path)
        assertNothingWritten()
    }

    @Test
    fun createWithNoFileIsDroppedAlsoAfterAFileIsChosen() {
        journal("- [ ] uno")
        app()
        show()
        waitFor("no file") { repository.state.value == RepositoryState.NoFile }

        request(WidgetRequest.Create)
        rule.waitForIdle()
        assertNull(viewModel.composer.value)

        runBlocking { repository.setActiveFile(file.absolutePath) }
        waitFor("the file is loaded") { viewModel.current.value != null && count(SHELL_TITLE_TAG) == 1 }
        rule.waitForIdle()

        assertNull("the dropped request does not come back", viewModel.composer.value)
        assertEquals(0, count(COMPOSER_TEXT_TAG))
        assertNothingWritten()
    }

    @Test
    fun createWithTheEditPanelOfARowOpenClosesItFirst() {
        loaded("- [ ] uno", "- [ ] dos")
        rule.onAllNodesWithText("uno").onFirst().performClick()
        waitFor("the edit panel is open") { count(EDIT_TEXT_TAG) == 1 }

        request(WidgetRequest.Create)

        assertComposerOnTareaFocused()
        assertNull(viewModel.editTarget.value)
        waitFor("the edit panel is gone") { count(EDIT_TEXT_TAG) == 0 }
        assertNothingWritten()
    }

    private val home = ViewKey.OfList(ListScreen.PENDIENTES)

    /** The row key of the Pendientes row that reads [text], from the list the app shows. */
    private fun keyOf(text: String): String = checkNotNull(viewModel.current.value).rows.single { it.text == text }.key

    private fun onUi(action: () -> Unit) = rule.runOnUiThread { action() }

    /**
     * Pendientes takes its scroll target as soon as it shows the row, then clears it (plan 06-04). The cases that read the
     * target a request sets hold the composition still from then on, with the main clock paused; the view model runs as ever.
     */
    private fun holdTheList() {
        rule.mainClock.autoAdvance = false
    }

    /**
     * When Pendientes has no pending task and a message above «Notas de hoy», that message is one more item above the rows:
     * the list scrolls to the row at the position it really has (ADR-264 Q-1).
     */
    @Test
    fun theRowAskedForIsBroughtIntoViewWhenTheMessageIsAboveTheNotesBlock() {
        loaded("", dayHeading(day.plusDays(1)), "- nota de hoy")
        waitFor("the notes of today in Pendientes") { viewModel.content.value?.screen == Screen.Home && viewModel.content.value?.list?.rows?.size == 1 }
        val list = checkNotNull(viewModel.content.value).list
        val note = list.rows.single()
        val section = EntriesSection(Screen.Home, list, null, false, ScreenView(), null, day.plusDays(1))
        assertTrue("no pending task: the message item is above the block", section.blocks.pending.rows.isEmpty())

        val request = checkNotNull(widgetScrollRequest(section, note.key))

        // title, the message, the header of «Notas de hoy», then the note
        assertEquals(3, request.index)
        assertEquals(note.key, request.key)
    }

    private val tagged = arrayOf("- [ ] uno", "- [ ] \$CASA: dos", "- [x] hecha", "- [ ] tres")

    @Test
    fun aTaskFromTheSettingsADayAndTerminadasShowsPendientesWithItsRowAsTheTarget() {
        loaded(*tagged)
        val key = keyOf("dos")
        holdTheList()

        for (from in listOf(Screen.Settings, Screen.Day(day), Screen.Entries(ListScreen.TERMINADAS))) {
            onUi {
                viewModel.scrollTargetHandled()
                viewModel.navigate(from)
            }
            rule.waitForIdle()

            request(WidgetRequest.Task(key))

            waitFor("Pendientes from $from") { viewModel.screen.value == Screen.Home }
            assertEquals("the target from $from", key, viewModel.scrollTarget.value)
        }
        assertNothingWritten()
    }

    @Test
    fun aTaskHiddenByThePendientesFilterClearsOnlyThatFilterAndTheGroupingStays() {
        loaded(*tagged)
        val key = keyOf("uno")
        onUi {
            viewModel.applyView(TagFilter(included = setOf("CASA")), grouped = true)
            viewModel.navigate(Screen.Settings)
        }
        holdTheList()

        request(WidgetRequest.Task(key))

        waitFor("Pendientes") { viewModel.screen.value == Screen.Home }
        assertEquals(key, viewModel.scrollTarget.value)
        assertEquals("the filter that hid it is gone", TagFilter(), viewModel.views.value.getValue(home).filter)
        assertTrue("group-by-tag stays (UI-SPEC R-4)", viewModel.views.value.getValue(home).grouped)
        assertTrue("the row is in the list", checkNotNull(viewModel.current.value).rows.any { it.key == key })
        assertNothingWritten()
    }

    @Test
    fun aTaskTheFilterDoesNotHideKeepsTheFilter() {
        loaded(*tagged)
        val key = keyOf("dos")
        val filter = TagFilter(included = setOf("CASA"))
        onUi {
            viewModel.applyView(filter, grouped = false)
            viewModel.navigate(Screen.Settings)
        }
        holdTheList()

        request(WidgetRequest.Task(key))

        waitFor("Pendientes") { viewModel.screen.value == Screen.Home }
        assertEquals(key, viewModel.scrollTarget.value)
        assertEquals("the filter stays", filter, viewModel.views.value.getValue(home).filter)
        assertNothingWritten()
    }

    // ---- A day filter on Pendientes (ADR-264 Q-6, ADR-258): each part is asked on its own whether it hides the row ----

    private val dec13 = LocalDate.of(2026, 12, 13)
    private val dec15 = LocalDate.of(2026, 12, 15)

    /** Today is the 15th. A task of the 13th that has CASA, one of today with TRABAJO and a note of today. */
    private fun loadedTwoDays() {
        clockDay = dec15
        file = folder.newFile("bujo.md")
        original = listOf(
            "# 2026", "",
            dayHeading(dec15), "- [ ] \$TRABAJO: tarea de hoy", "- nota de hoy", "",
            dayHeading(dec13), "- [ ] \$CASA: tarea del 13",
        ).joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)
        file.writeBytes(original)
        app()
        runBlocking { repository.setActiveFile(file.absolutePath) }
        show()
        waitFor { count(SHELL_TITLE_TAG) == 1 && viewModel.current.value != null }
    }

    /** The widget taps the task of the 13th while Pendientes holds [days] and [tags], from the settings, with the group mode on. */
    private fun tapTheTaskOfThe13th(days: DayFilter?, tags: TagFilter): String {
        loadedTwoDays()
        val key = keyOf("tarea del 13")
        onUi {
            viewModel.applyView(tags, days, grouped = true)
            viewModel.navigate(Screen.Settings)
        }
        holdTheList()

        request(WidgetRequest.Task(key))

        waitFor("Pendientes") { viewModel.screen.value == Screen.Home }
        assertEquals("the row is the target", key, viewModel.scrollTarget.value)
        assertTrue("the group mode stays", viewModel.views.value.getValue(home).grouped)
        assertNothingWritten()
        return key
    }

    @Test
    fun aDayThatHidesTheTaskGoesAndNothingElseDoes() {
        tapTheTaskOfThe13th(DayFilter.Today, TagFilter())

        val view = viewModel.views.value.getValue(home)
        assertNull("«Hoy» hides the task of the 13th, so the day goes", view.days)
        assertEquals(TagFilter(), view.filter)
    }

    @Test
    fun aDayThatHidesTheTaskGoesAndATagThatKeepsItStays() {
        val casa = TagFilter(included = setOf("CASA"))

        tapTheTaskOfThe13th(DayFilter.Today, casa)

        val view = viewModel.views.value.getValue(home)
        assertNull("«Hoy» hides the task of the 13th, so the day goes", view.days)
        assertEquals("CASA does not hide it, so the tag stays", casa, view.filter)
    }

    @Test
    fun aDayAndATagThatBothHideTheTaskBothGo() {
        tapTheTaskOfThe13th(DayFilter.Today, TagFilter(included = setOf("TRABAJO")))

        val view = viewModel.views.value.getValue(home)
        assertNull("«Hoy» hides it, so the day goes", view.days)
        assertEquals("TRABAJO hides it too, so the tags go", TagFilter(), view.filter)
    }

    @Test
    fun aTagThatHidesTheTaskGoesAndADayThatKeepsItStays() {
        val range = DayFilter.Range(dec13, dec13)

        tapTheTaskOfThe13th(range, TagFilter(included = setOf("TRABAJO")))

        val view = viewModel.views.value.getValue(home)
        assertEquals("the range of the 13th does not hide it, so the day stays", range, view.days)
        assertEquals("TRABAJO hides it, so the tags go", TagFilter(), view.filter)
    }

    @Test
    fun aDayThatDoesNotHideTheTaskAndNoTagsChangeNothing() {
        tapTheTaskOfThe13th(DayFilter.LastSevenDays, TagFilter())

        val view = viewModel.views.value.getValue(home)
        assertEquals("«Últimos 7 días» includes the 13th, so nothing goes", DayFilter.LastSevenDays, view.days)
        assertEquals(TagFilter(), view.filter)
    }

    @Test
    fun aDayAndATagThatKeepTheTaskStayBoth() {
        val casa = TagFilter(included = setOf("CASA"))

        tapTheTaskOfThe13th(DayFilter.LastSevenDays, casa)

        val view = viewModel.views.value.getValue(home)
        assertEquals(DayFilter.LastSevenDays, view.days)
        assertEquals(casa, view.filter)
    }

    @Test
    fun aKeyThatIsNotInPendientesChangesNoPartOfTheFilter() {
        loadedTwoDays()
        val casa = TagFilter(included = setOf("CASA"))
        onUi {
            viewModel.applyView(casa, DayFilter.Today, grouped = true)
            viewModel.navigate(Screen.Settings)
        }

        request(WidgetRequest.Task("not-a-row"))

        waitFor("Pendientes") { viewModel.screen.value == Screen.Home }
        assertNull("no target for a stale key", viewModel.scrollTarget.value)
        assertEquals("neither the day, nor the tags, nor the group mode", ScreenView(casa, grouped = true, days = DayFilter.Today), viewModel.views.value.getValue(home))
        assertNothingWritten()
    }

    @Test
    fun theDayFilterOfAnotherListNeverMovesWithTheWidget() {
        loadedTwoDays()
        val key = keyOf("tarea del 13")
        onUi {
            viewModel.navigate(Screen.Entries(ListScreen.TERMINADAS))
            viewModel.applyView(TagFilter(), DayFilter.Today, grouped = false)
            viewModel.navigate(Screen.Home)
            viewModel.applyView(TagFilter(), DayFilter.Today, grouped = false)
            viewModel.navigate(Screen.Entries(ListScreen.TERMINADAS))
        }
        holdTheList()

        request(WidgetRequest.Task(key))

        waitFor("Pendientes") { viewModel.screen.value == Screen.Home }
        assertNull(viewModel.views.value.getValue(home).days)
        assertEquals("the widget never follows or changes another list", DayFilter.Today, viewModel.views.value.getValue(ViewKey.OfList(ListScreen.TERMINADAS)).days)
        assertNothingWritten()
    }

    /** What the sidebar remembers of its last tag tap, read from the view model's private field (it has no other trace). */
    private fun rememberedPanelTag(): Any? =
        AppViewModel::class.java.getDeclaredField("panelTag").apply { isAccessible = true }.get(viewModel)

    @Test
    fun theSidebarsMemoryOfATagIsForgottenOnlyWhenTheTagsAreRemoved() {
        // The day goes, the tag stays: the tap of the sidebar is still the one that made the filter.
        loadedTwoDays()
        val key = keyOf("tarea del 13")
        onUi {
            viewModel.applyView(TagFilter(), DayFilter.Today, grouped = false)
            viewModel.onTagTap("CASA")
            viewModel.navigate(Screen.Settings)
        }
        assertNotNull("a tap of the sidebar is remembered", rememberedPanelTag())
        holdTheList()

        request(WidgetRequest.Task(key))

        waitFor("Pendientes") { viewModel.screen.value == Screen.Home }
        assertNull("the day went", viewModel.views.value.getValue(home).days)
        assertEquals(setOf("CASA"), viewModel.views.value.getValue(home).filter.included)
        assertNotNull("only the day went: the memory of the tag stays", rememberedPanelTag())
    }

    @Test
    fun theSidebarsMemoryOfATagIsForgottenWhenTheWidgetRemovesTheTags() {
        loadedTwoDays()
        val key = keyOf("tarea del 13")
        onUi {
            viewModel.onTagTap("TRABAJO")
            viewModel.navigate(Screen.Settings)
        }
        assertNotNull(rememberedPanelTag())
        holdTheList()

        request(WidgetRequest.Task(key))

        waitFor("Pendientes") { viewModel.screen.value == Screen.Home }
        assertFalse(viewModel.views.value.getValue(home).filter.isActive)
        assertNull("the tags went, so did their memory", rememberedPanelTag())
    }

    @Test
    fun aTaskThatIsNotInPendientesShowsPendientesAndChangesNothingElse() {
        loaded(*tagged)
        val filter = TagFilter(included = setOf("CASA"))
        onUi {
            viewModel.applyView(filter, grouped = true)
            viewModel.navigate(Screen.Settings)
        }

        request(WidgetRequest.Task("not-a-row"))

        waitFor("Pendientes") { viewModel.screen.value == Screen.Home }
        assertNull("no target for a stale key", viewModel.scrollTarget.value)
        assertEquals("the filter is unchanged", ScreenView(filter, grouped = true), viewModel.views.value.getValue(home))
        assertNothingWritten()
    }

    @Test
    fun pendingShowsPendientesWithNothingOpenOverIt() {
        loaded(*tagged)
        rule.onAllNodesWithText("uno").onFirst().performClick()
        waitFor("the edit panel is open") { count(EDIT_TEXT_TAG) == 1 }
        onUi { viewModel.navigate(Screen.Entries(ListScreen.TERMINADAS)) }

        request(WidgetRequest.Pending)

        waitFor("Pendientes") { viewModel.screen.value == Screen.Home }
        assertNull(viewModel.editTarget.value)
        assertNull(viewModel.composer.value)
        assertNull(viewModel.scrollTarget.value)
        waitFor("the edit panel is gone") { count(EDIT_TEXT_TAG) == 0 }
        assertNothingWritten()
    }

    @Test
    fun pendingClearsTheTargetATaskLeft() {
        loaded(*tagged)
        holdTheList()
        request(WidgetRequest.Task(keyOf("uno")))
        waitFor("the target") { viewModel.scrollTarget.value != null }
        onUi { viewModel.navigate(Screen.Settings) }

        request(WidgetRequest.Pending)

        waitFor("Pendientes") { viewModel.screen.value == Screen.Home }
        assertNull("no target", viewModel.scrollTarget.value)
        assertNothingWritten()
    }

    @Test
    fun scrollTargetHandledClearsTheTarget() {
        loaded(*tagged)
        holdTheList()
        request(WidgetRequest.Task(keyOf("tres")))
        waitFor("the target") { viewModel.scrollTarget.value != null }

        onUi { viewModel.scrollTargetHandled() }

        assertNull(viewModel.scrollTarget.value)
    }

    @Test
    fun openKeepsTheScreen() {
        loaded(*tagged)
        onUi { viewModel.navigate(Screen.Settings) }

        request(WidgetRequest.Open)
        rule.waitForIdle()

        assertEquals(Screen.Settings, viewModel.screen.value)
        assertNothingWritten()
    }

    // The real MainActivity, over the container of DotmarkApp and a temp journal set as the active file before the launch.
    // A scenario is closed only when its case passed: closing it after a failure can wait for the activity forever, and
    // Robolectric tears every activity down after the test anyway.

    private val app: DotmarkApp get() = ApplicationProvider.getApplicationContext()

    private fun activeJournal(vararg lines: String) {
        journal(*lines)
        runBlocking { app.container.repository.setActiveFile(file.absolutePath) }
    }

    private fun launcher() = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setClass(app, MainActivity::class.java)

    /** The activity's own view model (the same key as `by viewModels`, so the instance it already has). */
    private fun viewModelOf(scenario: ActivityScenario<MainActivity>): AppViewModel {
        var found: AppViewModel? = null
        scenario.onActivity { found = ViewModelProvider(it, AppViewModel.factory(app.container))[AppViewModel::class.java] }
        return checkNotNull(found)
    }

    private fun ActivityScenario<MainActivity>.deliver(intent: Intent) =
        onActivity { InstrumentationRegistry.getInstrumentation().callActivityOnNewIntent(it, intent) }

    private fun ActivityScenario<MainActivity>.loadedViewModel(): AppViewModel {
        val opened = viewModelOf(this)
        waitFor("the app shows the journal") { count(SHELL_TITLE_TAG) == 1 && opened.current.value != null }
        return opened
    }

    @Test
    fun mainActivityLaunchedWithCreateOpensTheComposerOnlyOnce() {
        activeJournal("- [ ] uno")
        ActivityScenario.launch<MainActivity>(WidgetRequest.Create.toIntent(app)).let { scenario ->
            waitFor("the composer is open") { count(COMPOSER_TEXT_TAG) == 1 }
            scenario.onActivity { assertNull("the request was taken out of the intent", it.intent.toWidgetRequest()) }
            scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            waitFor("the composer is closed") { count(COMPOSER_TEXT_TAG) == 0 }

            scenario.recreate()

            val opened = scenario.loadedViewModel()
            rule.waitForIdle()
            assertNull("a recreation does not open it again", opened.composer.value)
            assertEquals(0, count(COMPOSER_TEXT_TAG))
            scenario.close()
        }
        assertNothingWritten()
    }

    @Test
    fun mainActivityHandlesAPendingRequestThatArrivesWhileItIsOpen() {
        activeJournal("- [ ] uno")
        // Opened from the widget's message, so the intent the activity keeps still matches the scenario's (ActivityScenario
        // tracks its activity by Intent.filterEquals, and a launcher intent would not match the widget's action).
        ActivityScenario.launch<MainActivity>(WidgetRequest.Open.toIntent(app)).let { scenario ->
            val opened = scenario.loadedViewModel()
            assertEquals("a message only opens the app", Screen.Home, opened.screen.value)
            onUi { opened.navigate(Screen.Settings) }
            rule.waitForIdle()

            scenario.deliver(WidgetRequest.Pending.toIntent(app))

            waitFor("Pendientes") { opened.screen.value == Screen.Home }
            scenario.onActivity { assertNotNull(it.intent) }
            scenario.onActivity { assertNull("handled once", it.intent.toWidgetRequest()) }
            scenario.close()
        }
        assertNothingWritten()
    }

    @Test
    fun mainActivityChangesNothingForALauncherIntent() {
        activeJournal("- [ ] uno")
        ActivityScenario.launch<MainActivity>(launcher()).let { scenario ->
            val opened = scenario.loadedViewModel()
            assertEquals(Screen.Home, opened.screen.value)
            assertNull(opened.composer.value)
            onUi { opened.navigate(Screen.Settings) }
            rule.waitForIdle()

            scenario.deliver(launcher())
            rule.waitForIdle()

            assertEquals(Screen.Settings, opened.screen.value)
            assertNull(opened.composer.value)
            scenario.close()
        }
        assertNothingWritten()
    }
}
