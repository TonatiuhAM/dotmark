package dev.tonatiuham.dotmark.ui

import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.data.ByteDiff
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.DayFilter
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.ui.components.SwipeAction
import dev.tonatiuham.dotmark.ui.filter.ACTIVE_DAY_CHIP_TAG
import dev.tonatiuham.dotmark.ui.filter.CLEAR_FILTER_TAG
import dev.tonatiuham.dotmark.ui.filter.DAY_CALENDAR_TOGGLE_TAG
import dev.tonatiuham.dotmark.ui.filter.DAY_RANGE_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.DAY_REMOVE_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.INLINE_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.FILTER_APPLY_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_EXCLUDE_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.FILTER_INCLUDE_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.INLINE_EXCLUDE_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.INLINE_GROUP_TAG
import dev.tonatiuham.dotmark.ui.filter.INLINE_INCLUDE_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.NAV_FILTERS_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_GEAR_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_RECENT_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_SCREEN_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.layout.NAV_TAG_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.nav.MORE_ENTRY_TAG
import dev.tonatiuham.dotmark.ui.nav.SECTION_CAPSULE_TAG
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_LEFT_HANDED_TAG
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_SCREEN_TAG
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_CONFIRM_TAG
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_TEXT_TAG
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

/** The inner screen of the Fold (932.6 x 704.0 dp, ADR-195); one pane is the layout forced to ONE at a 411 dp width. */
private const val INNER_SCREEN = "w933dp-h704dp"

/** A window tall enough for the whole sidebar, the expanded inline filter, "Fechas" and the recents included (as InlineFilterTest). */
private const val TALL_INNER = "w933dp-h1600dp"

/**
 * NAV-24 (spec 17 §3.8, §7 criterion 24; specs 03 and 04): no navigation action writes to the file. Every navigation flow of
 * both forms (the capsule's taps and drag, "Más" and its rows, the scrim, back, the circles, hide on scroll, a fold, the
 * "Pantallas" rows, the gear, the inline filter with all its choices and "Quitar filtro", a "Fechas" day and the current
 * file's recent row) leaves the journal byte-identical, compared with [ByteDiff]; the inline filter still gives the sheet's
 * result; and the actions that do write still change only their own lines: "+" adds exactly one line, a right swipe
 * migrates and changes only that row (plus the copy spec 06 adds), and the settings still save a preference without
 * touching the file. Real temp files; synthetic text only.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = INNER_SCREEN)
class NavIntegrityTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 2)
    private val day1 = LocalDate.of(2026, 12, 1)
    private val day0 = LocalDate.of(2026, 11, 30)

    /** The date the app holds: [today] unless a case lets a night pass ([refreshToday]). */
    private var clockToday: LocalDate = today

    private lateinit var file: File
    private lateinit var container: AppContainer
    private lateinit var viewModel: AppViewModel
    private lateinit var before: ByteArray

    private var layout by mutableStateOf(PaneLayout.ONE)

    /** The window width the composition sees; 0 keeps the one of the test window (as SectionCapsuleDragTest). */
    private var configWidthDp by mutableIntStateOf(0)

    /**
     * A second day with an entry of every list (pending, done, migrated, cancelled and a note), then tagged pending and done
     * tasks, a plain task, a note, enough tasks to scroll, and today's heading with one task.
     */
    private val journal = listOf("# 2026", "", dayHeading(day0), "- [ ] pendiente antes", "- [x] hecha antes", "- [>] migrada antes", "- [-] cancelada antes", "- nota antes", "", dayHeading(day1)) +
        listOf("- [ ] \$CASA: limpiar", "- [ ] \$TRABAJO: informe", "- [x] \$CASA: lavar", "- [x] \$TRABAJO: enviar", "- [ ] suelta", "- nota") +
        (1..30).map { "- [ ] tarea $it" } +
        listOf("", dayHeading(today), "- [ ] hoy")

    private fun launch(startLayout: PaneLayout, startWidthDp: Int = 0) {
        layout = startLayout
        configWidthDp = startWidthDp
        file = folder.newFile("bujo.md")
        file.writeBytes(journal.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8))
        val preferences = InMemoryPreferencesStore()
        val repository = testRepository(prefs = preferences, watcher = FakeFileWatcher(), debounceMillis = 50)
        runBlocking { repository.setActiveFile(file.absolutePath) }
        container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { clockToday })
        viewModel = AppViewModel(container)
        rule.setContent {
            val base = LocalConfiguration.current
            val width = configWidthDp
            val config = remember(base, width) { Configuration(base).apply { if (width > 0) screenWidthDp = width } }
            CompositionLocalProvider(LocalConfiguration provides config) { AppRoot(viewModel, paneLayout = layout) }
        }
        waitFor { count(SHELL_TITLE_TAG) > 0 }
        before = file.readBytes()
    }

    /** One pane as on the folded phone, in the inner window with a 411 dp configuration width. */
    private fun launchOnePane() = launch(PaneLayout.ONE, startWidthDp = 411)

    /** Polls [condition] in real time: file reads and writes run on another thread and the test clock does not wait. */
    private fun waitFor(timeoutMillis: Long = 10_000, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMillis
        rule.waitForIdle()
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "condition not met after $timeoutMillis ms" }
            Thread.sleep(10)
            rule.waitForIdle()
        }
    }

    private fun count(tag: String) = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    private fun dp(value: Float) = with(rule.density) { value.dp.toPx() }

    /** The journal is byte for byte what it was at launch; the message carries line indices only, never journal text. */
    private fun assertJournalUnchanged(step: String) {
        rule.waitForIdle()
        val after = file.readBytes()
        val diff = ByteDiff.diff(before, after)
        assertTrue("$step changed the journal: removed ${diff.removed}, added ${diff.added}", diff.removed.isEmpty() && diff.added.isEmpty())
        assertArrayEquals("$step: the journal is byte-identical", before, after)
    }

    /** A late write would show up after the flows: wait a little, then check the bytes and that nothing can be undone. */
    private fun assertNothingWasWritten() {
        Thread.sleep(300)
        assertJournalUnchanged("after every flow")
        assertEquals("nothing to undo", 0, container.undoStack.size)
    }

    private fun back() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private fun segment(name: String): SemanticsNodeInteraction =
        rule.onNode(hasContentDescription(name) and hasAnyAncestor(hasTestTag(SECTION_CAPSULE_TAG)))

    private fun tapSegment(name: String) {
        segment(name).performClick()
        rule.waitForIdle()
    }

    private fun popoverRow(name: String): SemanticsNodeInteraction = rule.onNode(hasText(name) and hasTestTag(MORE_ENTRY_TAG))

    private fun shown(): Screen = viewModel.screen.value

    // ---- One pane ----

    @Test
    fun onePaneNoNavigationActionChangesAByteOfTheJournal() {
        launchOnePane()

        listOf("Notas" to ListScreen.NOTAS, "Terminadas" to ListScreen.TERMINADAS, "Pendientes" to ListScreen.PENDIENTES)
            .forEach { (name, list) ->
                tapSegment(name)
                assertEquals(Screen.Entries(list), shown())
                assertJournalUnchanged("a tap on the $name segment")
            }

        // A drag from Pendientes released over Notas (spec 17 §3.2, D1).
        segment("Pendientes").performTouchInput {
            down(center)
            moveBy(Offset(0f, viewConfiguration.touchSlop + 1f))
            repeat(8) { moveBy(Offset(0f, dp(52f) / 8)) }
            up()
        }
        waitFor { shown() == Screen.Entries(ListScreen.NOTAS) }
        assertJournalUnchanged("a capsule drag")

        listOf("Migradas" to Screen.Entries(ListScreen.MIGRADAS), "Canceladas" to Screen.Entries(ListScreen.CANCELADAS), "Ritual de migración" to Screen.Ritual)
            .forEach { (name, screen) ->
                tapSegment("Más")
                assertTrue("Más opens the popover", viewModel.menuOpen.value)
                assertJournalUnchanged("Más")
                popoverRow(name).performClick()
                rule.waitForIdle()
                assertEquals(screen, shown())
                assertFalse(viewModel.menuOpen.value)
                assertJournalUnchanged("the popover row $name")
            }
        back()
        assertEquals("back leaves the ritual", Screen.Entries(ListScreen.CANCELADAS), shown())
        assertJournalUnchanged("back from the ritual")

        tapSegment("Más")
        val window = rule.onRoot().fetchSemanticsNode().boundsInRoot
        rule.onRoot().performTouchInput { click(Offset(window.width * 0.3f, window.height * 0.4f)) }
        rule.waitForIdle()
        assertFalse("the scrim closed the popover", viewModel.menuOpen.value)
        assertJournalUnchanged("a tap on the scrim")

        tapSegment("Más")
        back()
        assertFalse("back closed the popover", viewModel.menuOpen.value)
        back()
        assertEquals("a second back returns to Pendientes", Screen.Home, shown())
        assertJournalUnchanged("back")

        rule.onNodeWithContentDescription("Configuración").performClick()
        waitFor { count(SETTINGS_SCREEN_TAG) > 0 }
        back()
        assertEquals(Screen.Home, shown())
        assertJournalUnchanged("Configuración and back")

        rule.onNodeWithContentDescription("Filtros").performClick()
        waitFor { count(FILTER_APPLY_TAG) > 0 }
        back()
        waitFor { count(FILTER_APPLY_TAG) == 0 }
        assertJournalUnchanged("Filtros and dismiss")

        rule.onNodeWithTag(SHELL_LIST_TAG).performTouchInput { swipeUp() }
        rule.waitForIdle()
        rule.onNodeWithTag(SHELL_LIST_TAG).performTouchInput { swipeDown() }
        rule.waitForIdle()
        assertEquals("the controls are shown again", 1, count(SECTION_CAPSULE_TAG))
        assertJournalUnchanged("scrolling to hide and show the controls")

        rule.runOnUiThread {
            layout = PaneLayout.TWO
            configWidthDp = 0
        }
        rule.waitForIdle()
        assertEquals("unfolded: the sidebar", 1, count(NAV_PANE_TAG))
        rule.runOnUiThread {
            layout = PaneLayout.ONE
            configWidthDp = 411
        }
        rule.waitForIdle()
        assertEquals("folded: the capsule", 1, count(SECTION_CAPSULE_TAG))
        assertJournalUnchanged("a flip to two panes and back")

        assertNothingWasWritten()
    }

    // ---- Two panes ----

    private fun tap(tag: String) {
        rule.onNodeWithTag(tag).performClick()
        rule.waitForIdle()
    }

    private fun inSidebar(text: String): SemanticsNodeInteraction = rule.onNode(hasText(text) and hasAnyAncestor(hasTestTag(NAV_PANE_TAG)))

    private fun outsideSidebar(text: String): SemanticsNodeInteraction = rule.onNode(hasText(text) and !hasAnyAncestor(hasTestTag(NAV_PANE_TAG)))

    private val entryTexts = listOf("limpiar", "informe", "lavar", "enviar", "suelta")

    /** Which of the tagged and plain entries the content list shows, in order. */
    private fun shownEntries(): List<String> = entryTexts.filter { text ->
        rule.onAllNodes(hasText(text, substring = true) and hasAnyAncestor(hasTestTag(SHELL_LIST_TAG))).fetchSemanticsNodes().isNotEmpty()
    }

    private fun pendientesView() = viewModel.views.value[ViewKey.OfList(ListScreen.PENDIENTES)] ?: ScreenView()

    @Test
    @Config(qualifiers = TALL_INNER)
    fun twoPanesNoSidebarActionChangesAByteAndTheInlineFilterGivesTheSheetsResult() {
        launch(PaneLayout.TWO)
        waitFor { count(NAV_FILTERS_TAG) > 0 && count(NAV_TAG_TAG_PREFIX + "CASA") > 0 }

        val rows = listOf(ListScreen.TERMINADAS, ListScreen.MIGRADAS, ListScreen.CANCELADAS, ListScreen.NOTAS, ListScreen.PENDIENTES)
        rows.forEach { list ->
            tap(NAV_SCREEN_TAG_PREFIX + list.name)
            assertEquals(Screen.Entries(list), shown())
            assertJournalUnchanged("the Pantallas row ${list.name}")
        }
        tap(NAV_SCREEN_TAG_PREFIX + "RITUAL")
        assertEquals(Screen.Ritual, shown())
        assertJournalUnchanged("the Pantallas ritual row")
        tap(NAV_SCREEN_TAG_PREFIX + ListScreen.PENDIENTES.name)

        tap(NAV_GEAR_TAG)
        waitFor { count(SETTINGS_SCREEN_TAG) > 0 }
        back()
        assertEquals(Screen.Home, shown())
        assertJournalUnchanged("the gear and back")

        tap(NAV_FILTERS_TAG)
        waitFor { count(INLINE_INCLUDE_TAG_PREFIX + "CASA") > 0 }
        assertJournalUnchanged("the inline filter expanded")
        tap(INLINE_INCLUDE_TAG_PREFIX + "CASA")
        assertJournalUnchanged("a tag included")
        tap(INLINE_EXCLUDE_TAG_PREFIX + "TRABAJO")
        assertJournalUnchanged("a tag excluded")
        inSidebar("O (alguno)").performClick()
        rule.waitForIdle()
        inSidebar("Y (todos)").performClick()
        rule.waitForIdle()
        assertJournalUnchanged("Y/O")
        tap(INLINE_GROUP_TAG)
        assertTrue("grouped", pendientesView().grouped)
        tap(INLINE_GROUP_TAG)
        assertJournalUnchanged("group by tag")
        waitFor { count(CLEAR_FILTER_TAG) > 0 }
        tap(CLEAR_FILTER_TAG)
        waitFor { !pendientesView().filter.isActive }
        assertJournalUnchanged("Quitar filtro")

        tap(NAV_DAY_TAG_PREFIX + day1)
        assertEquals(Screen.Day(day1), shown())
        assertJournalUnchanged("a Fechas day")
        tap(NAV_RECENT_TAG_PREFIX + file.absolutePath)
        Thread.sleep(200)
        assertJournalUnchanged("the recent row of the current file")
        tap(NAV_SCREEN_TAG_PREFIX + ListScreen.PENDIENTES.name)
        assertEquals(Screen.Home, shown())

        // After that navigation, the inline filter gives what the sheet gives for the same choice (spec 17 §3.3, §7).
        tap(INLINE_INCLUDE_TAG_PREFIX + "CASA")
        tap(INLINE_INCLUDE_TAG_PREFIX + "TRABAJO")
        inSidebar("O (alguno)").performClick()
        rule.waitForIdle()
        tap(INLINE_EXCLUDE_TAG_PREFIX + "CASA")
        waitFor { pendientesView().filter.isActive }
        val inlineView = pendientesView()
        val inlineRows = shownEntries()
        tap(CLEAR_FILTER_TAG)
        waitFor { !pendientesView().filter.isActive }

        rule.runOnUiThread { viewModel.openFilter() }
        waitFor { count(FILTER_APPLY_TAG) > 0 }
        rule.onNodeWithTag(FILTER_INCLUDE_TAG_PREFIX + "CASA").performClick()
        rule.onNodeWithTag(FILTER_INCLUDE_TAG_PREFIX + "TRABAJO").performClick()
        outsideSidebar("O (alguno)").performClick()
        rule.onNodeWithTag(FILTER_EXCLUDE_TAG_PREFIX + "CASA").performClick()
        rule.onNodeWithTag(FILTER_APPLY_TAG).performClick()
        waitFor { count(FILTER_APPLY_TAG) == 0 }
        assertEquals("the sheet gives the same filter and group mode", inlineView, pendientesView())
        assertEquals("and the same rows", inlineRows, shownEntries())
        assertJournalUnchanged("filtering inline and through the sheet")

        assertNothingWasWritten()
    }

    // ---- The day filter and the day sections (ADR-264): reading by day never touches the journal ----

    private val allLists = listOf(ListScreen.PENDIENTES, ListScreen.NOTAS, ListScreen.TERMINADAS, ListScreen.MIGRADAS, ListScreen.CANCELADAS)

    private fun showList(list: ListScreen) {
        rule.runOnUiThread { viewModel.navigate(Screen.Entries(list)) }
        waitFor { shown() == Screen.Entries(list) }
        rule.waitForIdle()
    }

    private fun viewOf(list: ListScreen) = viewModel.views.value.getValue(ViewKey.OfList(list))

    private fun openTheSheet() {
        rule.onNodeWithContentDescription("Filtros").performClick()
        waitFor { count(FILTER_APPLY_TAG) > 0 }
    }

    private fun applyTheSheet() {
        rule.onNodeWithTag(FILTER_APPLY_TAG).performScrollTo().performClick()
        waitFor { count(FILTER_APPLY_TAG) == 0 }
    }

    private fun inTheSheet(tag: String) = rule.onNodeWithTag(tag).performScrollTo().performClick()

    private fun onePaneDayFlowsOf(list: ListScreen) {
        val name = list.name
        listOf("today" to DayFilter.Today, "yesterday" to DayFilter.Yesterday, "last7" to DayFilter.LastSevenDays).forEach { (id, days) ->
            openTheSheet()
            inTheSheet(FILTER_DAY_TAG_PREFIX + id)
            applyTheSheet()
            assertEquals(days, viewOf(list).days)
            assertJournalUnchanged("$name: the shortcut $id")
        }

        // A range of the calendar: the first tap and the second one.
        openTheSheet()
        inTheSheet(FILTER_DAY_TAG_PREFIX + DAY_CALENDAR_TOGGLE_TAG)
        waitFor { count(DAY_RANGE_DAY_TAG_PREFIX + day1) > 0 }
        inTheSheet(DAY_RANGE_DAY_TAG_PREFIX + day1)
        inTheSheet(DAY_RANGE_DAY_TAG_PREFIX + today)
        applyTheSheet()
        assertEquals(DayFilter.Range(day1, today), viewOf(list).days)
        assertJournalUnchanged("$name: a range of the calendar")

        // The day chip takes out only the day.
        waitFor { count(ACTIVE_DAY_CHIP_TAG) == 1 }
        tap(ACTIVE_DAY_CHIP_TAG)
        waitFor { viewOf(list).days == null }
        assertJournalUnchanged("$name: the day chip")

        // «Quitar día» of the filter.
        openTheSheet()
        inTheSheet(FILTER_DAY_TAG_PREFIX + "yesterday")
        applyTheSheet()
        openTheSheet()
        inTheSheet(FILTER_DAY_TAG_PREFIX + DAY_REMOVE_TAG)
        applyTheSheet()
        assertNull(viewOf(list).days)
        assertJournalUnchanged("$name: «Quitar día»")

        // A day with a tag, and «Quitar filtro» takes both.
        openTheSheet()
        inTheSheet(FILTER_DAY_TAG_PREFIX + "yesterday")
        inTheSheet(FILTER_INCLUDE_TAG_PREFIX + "CASA")
        applyTheSheet()
        assertEquals(DayFilter.Yesterday, viewOf(list).days)
        assertEquals(setOf("CASA"), viewOf(list).filter.included)
        assertJournalUnchanged("$name: a day and a tag")
        waitFor { count(CLEAR_FILTER_TAG) > 0 }
        tap(CLEAR_FILTER_TAG)
        waitFor { viewOf(list).days == null && !viewOf(list).filter.isActive }
        assertJournalUnchanged("$name: «Quitar filtro»")
    }

    @Test
    fun onePaneNoDayFilterChoiceOnAnyListChangesAByteOfTheJournal() {
        launchOnePane()

        allLists.forEach { list ->
            showList(list)
            assertJournalUnchanged("showing ${list.name} with its day sections")
            onePaneDayFlowsOf(list)
        }

        assertNothingWasWritten()
    }

    private fun navList() = rule.onNode(hasScrollAction() and hasAnyAncestor(hasTestTag(NAV_PANE_TAG)))

    /** The node tagged [tag] of the sidebar, scrolled to as the panel is a lazy column. */
    private fun inPanel(tag: String): SemanticsNodeInteraction {
        navList().performScrollToNode(hasTestTag(tag))
        rule.waitForIdle()
        return rule.onNodeWithTag(tag)
    }

    private fun tapInPanel(tag: String) {
        inPanel(tag).performClick()
        rule.waitForIdle()
    }

    @Test
    @Config(qualifiers = TALL_INNER)
    fun twoPanesTheSidebarsDayFilterTheTagsAndBothCalendarsChangeNoByteAndGiveThePopoversResult() {
        launch(PaneLayout.TWO)
        waitFor { count(NAV_FILTERS_TAG) > 0 && count(NAV_TAG_TAG_PREFIX + "CASA") > 0 }
        val list = ListScreen.TERMINADAS
        tap(NAV_SCREEN_TAG_PREFIX + list.name)
        assertEquals(Screen.Entries(list), shown())

        tapInPanel(NAV_FILTERS_TAG)
        waitFor { count(INLINE_DAY_TAG_PREFIX + "today") > 0 }
        assertJournalUnchanged("the sidebar's filter unfolded")
        listOf("today" to DayFilter.Today, "yesterday" to DayFilter.Yesterday, "last7" to DayFilter.LastSevenDays).forEach { (id, days) ->
            tapInPanel(INLINE_DAY_TAG_PREFIX + id)
            assertEquals(days, viewOf(list).days)
            assertJournalUnchanged("the sidebar's shortcut $id")
        }

        // The filter's calendar, and a day of «Fechas» in between: neither changes the other, and neither writes.
        tapInPanel(INLINE_DAY_TAG_PREFIX + DAY_CALENDAR_TOGGLE_TAG)
        waitFor { count(DAY_RANGE_DAY_TAG_PREFIX + day1) > 0 }
        tapInPanel(DAY_RANGE_DAY_TAG_PREFIX + day1)
        tapInPanel(DAY_RANGE_DAY_TAG_PREFIX + today)
        assertEquals(DayFilter.Range(day1, today), viewOf(list).days)
        assertJournalUnchanged("the sidebar's calendar")
        tapInPanel(NAV_DAY_TAG_PREFIX + day1)
        assertEquals(Screen.Day(day1), shown())
        assertEquals("a tap in Fechas never changes the filter of a list", DayFilter.Range(day1, today), viewOf(list).days)
        assertJournalUnchanged("a day of Fechas")
        tap(NAV_SCREEN_TAG_PREFIX + list.name)
        assertEquals(Screen.Entries(list), shown())
        assertEquals("the list kept its day", DayFilter.Range(day1, today), viewOf(list).days)

        // A tag of the «Tags» block keeps the day, and the second tap takes out only the tags.
        tapInPanel(NAV_TAG_TAG_PREFIX + "CASA")
        assertEquals(setOf("CASA"), viewOf(list).filter.included)
        assertEquals(DayFilter.Range(day1, today), viewOf(list).days)
        assertJournalUnchanged("a tag of the Tags block with a day")
        tapInPanel(NAV_TAG_TAG_PREFIX + "CASA")
        assertFalse(viewOf(list).filter.isActive)
        assertEquals(DayFilter.Range(day1, today), viewOf(list).days)
        assertJournalUnchanged("the second tap on the tag")

        tapInPanel(INLINE_DAY_TAG_PREFIX + DAY_REMOVE_TAG)
        assertNull(viewOf(list).days)
        assertJournalUnchanged("«Quitar día» of the sidebar")

        // The same choices through the sidebar and through the popover give the same view and the same rows.
        tapInPanel(INLINE_DAY_TAG_PREFIX + "yesterday")
        tapInPanel(INLINE_INCLUDE_TAG_PREFIX + "CASA")
        waitFor { viewOf(list).days == DayFilter.Yesterday && viewOf(list).filter.isActive }
        val inlineView = viewOf(list)
        val inlineRows = shownEntries()
        assertEquals("the day and the tag narrow the list", listOf("lavar"), inlineRows)
        tap(CLEAR_FILTER_TAG)
        waitFor { !viewOf(list).isActive }
        assertJournalUnchanged("«Quitar filtro» of the sidebar")

        rule.runOnUiThread { viewModel.openFilter() }
        waitFor { count(FILTER_APPLY_TAG) > 0 }
        inTheSheet(FILTER_DAY_TAG_PREFIX + "yesterday")
        inTheSheet(FILTER_INCLUDE_TAG_PREFIX + "CASA")
        applyTheSheet()
        waitFor { viewOf(list).isActive }
        assertEquals("the popover gives the same filter", inlineView, viewOf(list))
        assertEquals("and the same rows", inlineRows, shownEntries())
        assertJournalUnchanged("the same choices through the popover")

        assertNothingWasWritten()
    }

    @Test
    fun theNightPassingUnderADayFilterWritesNothing() {
        launchOnePane()
        showList(ListScreen.TERMINADAS)
        rule.runOnUiThread { viewModel.applyView(TagFilter(), DayFilter.Today, grouped = false) }
        waitFor { viewOf(ListScreen.TERMINADAS).days == DayFilter.Today }

        clockToday = today.plusDays(1)
        rule.runOnUiThread { viewModel.refreshToday() }
        waitFor { viewModel.today.value == today.plusDays(1) }
        rule.waitForIdle()

        assertEquals("the shortcut is still «Hoy»", DayFilter.Today, viewOf(ListScreen.TERMINADAS).days)
        assertJournalUnchanged("refreshToday")
        assertNothingWasWritten()
    }

    @Test
    fun underADayFilterACircleTapOnTheFirstRowOfASectionChangesOnlyThatTasksLine() {
        launchOnePane()
        showList(ListScreen.TERMINADAS)
        rule.runOnUiThread { viewModel.applyView(TagFilter(), DayFilter.Yesterday, grouped = false) }
        waitFor { viewOf(ListScreen.TERMINADAS).days == DayFilter.Yesterday && viewModel.content.value?.daySections?.size == 1 }
        val shownList = checkNotNull(viewModel.current.value)
        val first = checkNotNull(viewModel.content.value?.daySections).single().rows.first()
        assertEquals("the first row of the only section is the first of the list", shownList.rows.first().key, first.key)

        rule.runOnUiThread { viewModel.onCircleTap(shownList, first) }
        waitForBytes()

        val old = ByteDiff.lines(before)
        val new = ByteDiff.lines(file.readBytes())
        val diff = ByteDiff.diff(before, file.readBytes())
        assertEquals("only the line of that task changed", listOf(old.indexOf("- [x] \$CASA: lavar\n")), diff.removed)
        assertEquals("and it was replaced by one line", listOf("- [ ] \$CASA: lavar\n"), diff.added.map { new[it] })
    }

    @Test
    fun underADayFilterARightSwipeChangesOnlyTheLinesThatMigratingChangesToday() {
        launchOnePane()
        rule.runOnUiThread { viewModel.applyView(TagFilter(), DayFilter.Yesterday, grouped = false) }
        waitFor { viewOf(ListScreen.PENDIENTES).days == DayFilter.Yesterday && count(ACTIVE_DAY_CHIP_TAG) == 1 }
        val shownList = checkNotNull(viewModel.current.value)
        val first = shownList.rows.first { it.text == "limpiar" }

        rule.runOnUiThread { viewModel.onSwipe(shownList, first, SwipeAction.MIGRATE) }
        waitForBytes()

        val old = ByteDiff.lines(before)
        val new = ByteDiff.lines(file.readBytes())
        val diff = ByteDiff.diff(before, file.readBytes())
        assertEquals("only the swiped row's line changed", listOf(old.indexOf("- [ ] \$CASA: limpiar\n")), diff.removed)
        val added = diff.added.map { new[it] }
        assertEquals("the row is now migrated", 1, added.count { it == "- [>] \$CASA: limpiar\n" })
        assertEquals("the copy is a pending task", 1, added.count { it == "- [ ] \$CASA: limpiar\n" })
        assertTrue("nothing else but the copy's heading and blank separators was added (lines ${diff.added})", added.all { it in setOf("- [>] \$CASA: limpiar\n", "- [ ] \$CASA: limpiar\n", dayHeading(today.plusDays(1)) + "\n", "\n") })
    }

    // ---- The actions that write still change only their own lines ----

    private fun waitForBytes() = waitFor { !file.readBytes().contentEquals(before) }

    @Test
    fun afterNavigatingThePlusAddsExactlyOneLine() {
        launchOnePane()
        tapSegment("Notas")
        tapSegment("Pendientes")
        rule.onNodeWithContentDescription("Agregar").performClick()
        waitFor { count(COMPOSER_TEXT_TAG) > 0 }
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("comprar pan")
        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).performClick()
        waitForBytes()

        val after = file.readBytes()
        val diff = ByteDiff.diff(before, after)
        assertEquals("no line was removed or changed", emptyList<Int>(), diff.removed)
        assertEquals("exactly one line was added", 1, diff.added.size)
        assertEquals("- [ ] comprar pan", ByteDiff.lines(after)[diff.added.single()].trimEnd('\n'))
    }

    @Test
    fun afterNavigatingARightSwipeMigratesAndChangesOnlyThatRowsLine() {
        launchOnePane()
        tapSegment("Notas")
        tapSegment("Pendientes")
        // The first rows start under the circles' room (ADR-247): the row is brought into view first.
        rule.onNodeWithTag(SHELL_LIST_TAG).performScrollToNode(hasText("tarea 1"))
        rule.waitForIdle()
        val y = rule.onNodeWithText("tarea 1").fetchSemanticsNode().boundsInRoot.center.y
        val list = rule.onNodeWithTag(SHELL_LIST_TAG)
        val width = list.fetchSemanticsNode().size.width.toFloat()
        list.performTouchInput { swipe(start = Offset(width * 0.2f, y), end = Offset(width * 0.8f, y), durationMillis = 300) }
        rule.waitForIdle()
        waitForBytes()

        val old = ByteDiff.lines(before)
        val new = ByteDiff.lines(file.readBytes())
        val diff = ByteDiff.diff(before, file.readBytes())
        val row = old.indexOf("- [ ] tarea 1\n")
        assertEquals("only the swiped row's line changed", listOf(row), diff.removed)
        // The added lines are the action's own: the row marked migrated, and the copy spec 06 writes under tomorrow's
        // heading (with its separating blank line). No other line of the file moved or changed.
        val added = diff.added.map { new[it] }
        assertEquals("the row is now migrated", 1, added.count { it == "- [>] tarea 1\n" })
        assertEquals("the copy is a pending task", 1, added.count { it == "- [ ] tarea 1\n" })
        assertEquals("under tomorrow's heading", 1, added.count { it == dayHeading(today.plusDays(1)) + "\n" })
        assertTrue("nothing else but blank separators was added (lines ${diff.added})", added.all { it in setOf("- [>] tarea 1\n", "- [ ] tarea 1\n", dayHeading(today.plusDays(1)) + "\n", "\n") })
    }

    @Test
    fun afterNavigatingTheSettingsStillSaveAPreferenceWithoutTouchingTheFile() {
        launchOnePane()
        tapSegment("Terminadas")
        rule.onNodeWithContentDescription("Configuración").performClick()
        waitFor { count(SETTINGS_SCREEN_TAG) > 0 }
        rule.onNodeWithTag(SETTINGS_LEFT_HANDED_TAG).performScrollTo().performClick()
        waitFor { viewModel.settings.value.leftHanded }
        back()
        assertEquals("back returns to the section the settings were opened from", Screen.Entries(ListScreen.TERMINADAS), shown())
        assertNothingWasWritten()
    }
}
