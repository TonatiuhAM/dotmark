package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import dev.tonatiuham.dotmark.data.ByteDiff
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.data.hasStarted
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.DayFilter
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.ui.filter.ACTIVE_DAY_CHIP_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_APPLY_TAG
import dev.tonatiuham.dotmark.ui.filter.FILTER_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.FILTER_INCLUDE_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.INLINE_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.INLINE_INCLUDE_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.filter.NAV_FILTERS_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_MONTH_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_SCREEN_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.lists.FILTER_EMPTY_CLEAR_TAG
import dev.tonatiuham.dotmark.ui.nav.MORE_ENTRY_TAG
import dev.tonatiuham.dotmark.ui.nav.MoreIconActive
import dev.tonatiuham.dotmark.ui.nav.PillSlot
import dev.tonatiuham.dotmark.ui.nav.PillVisible
import dev.tonatiuham.dotmark.ui.nav.SECTION_CAPSULE_TAG
import dev.tonatiuham.dotmark.ui.lists.FILTER_EMPTY_TEXT
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_TEXT_TAG
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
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
import java.time.YearMonth

private const val INNER_SCREEN = "w933dp-h704dp"

/** A one-pane window (Robolectric's default size): the capsule's form of the navigation. */
private const val ONE_PANE = "w320dp-h470dp"

/**
 * LAY-04, the day view and the Fechas section (D-01..D-04) on the inner screen: Fechas is one month calendar with arrows
 * between the months that have entries (C-01, ADR-208), a tap on a highlighted day shows its entries in file order under its label with the row selected, the view is as interactive as a list
 * (circle, swipe, undo, "+" under today), a write from a stale model is discarded and rolled back, and back or another
 * panel row leaves the day. Real temp files; synthetic text only.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = INNER_SCREEN)
class DayViewTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 2)
    private val november = LocalDate.of(2026, 11, 28)
    private val d1 = LocalDate.of(2026, 12, 1)
    private val future = LocalDate.of(2026, 12, 4)

    private lateinit var file: File
    private lateinit var viewModel: AppViewModel
    private lateinit var watcher: FakeFileWatcher

    private fun bytesOf(lines: List<String>): ByteArray = lines.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)

    /** A November day, the day of the tests (every state, a tagged task with a child), today and a future migration day. */
    private val journal = listOf(
        "# 2026", "",
        dayHeading(november), "- [ ] de noviembre", "",
        dayHeading(d1), "- [ ] a", "- [x] b", "- [-] c", "- [ ] \$CASA: d", "\t- [ ] hija de d", "",
        dayHeading(today), "- [ ] hoy", "",
        dayHeading(future), "- [ ] futura",
    )

    private fun launch(lines: List<String> = journal, onePane: Boolean = false) {
        file = folder.newFile("bujo.md")
        file.writeBytes(bytesOf(lines))
        val preferences = InMemoryPreferencesStore()
        watcher = FakeFileWatcher()
        val repository = testRepository(prefs = preferences, watcher = watcher, debounceMillis = 50)
        runBlocking { repository.setActiveFile(file.absolutePath) }
        val container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { today })
        viewModel = AppViewModel(container)
        rule.setContent { AppRoot(viewModel) }
        waitFor { repository.hasStarted(watcher) }
        if (onePane) {
            waitFor { countTag(SHELL_TITLE_TAG) > 0 }
            return
        }
        // The Tags section sits above Fechas, so the lower days are below the fold of the 704 dp window (a lazy panel
        // does not compose them): the panel scrolls to the day the tests use.
        waitFor { countTag(SHELL_TITLE_TAG) > 0 && countTag("navSection:Fechas") > 0 }
        navList().performScrollToNode(hasTestTag(NAV_DAY_TAG_PREFIX + d1))
        waitFor { countTag(NAV_DAY_TAG_PREFIX + d1) > 0 }
    }

    private fun count(text: String): Int = rule.onAllNodesWithText(text).fetchSemanticsNodes().size

    private fun countTag(tag: String): Int = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    private fun described(description: String): Int =
        rule.onAllNodesWithContentDescription(description).fetchSemanticsNodes().size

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

    private fun waitForText(text: String) = waitFor { count(text) > 0 }

    private fun waitForBytes(original: ByteArray) = waitFor { !file.readBytes().contentEquals(original) }

    private fun fileLines(): List<String> = file.readText().removeSuffix("\n").split("\n")

    private fun navList() = rule.onNode(hasScrollAction() and hasAnyAncestor(hasTestTag(NAV_PANE_TAG)))

    private fun top(tag: String) = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.top

    private fun topOfText(text: String) = rule.onNodeWithText(text).fetchSemanticsNode().boundsInRoot.top

    /** The lazy panel composes only what is on screen: scrolls to the row with [tag] before a test reads or taps it. */
    private fun reveal(tag: String) {
        navList().performScrollToNode(hasTestTag(tag))
        rule.waitForIdle()
    }

    /** Taps "Mes anterior" or "Mes siguiente" until the calendar shows [month]. */
    private fun showMonth(month: YearMonth) {
        navList().performScrollToNode(hasTestTagPrefix(NAV_MONTH_TAG_PREFIX))
        rule.waitForIdle()
        var taps = 0
        while (countTag(NAV_MONTH_TAG_PREFIX + month) == 0) {
            check(taps++ < 12) { "the calendar never reached $month" }
            val arrow = if (month < shownMonth()) "Mes anterior" else "Mes siguiente"
            rule.onNodeWithContentDescription(arrow).performClick()
            rule.waitForIdle()
        }
    }

    /** The month the calendar shows, read from its month tag. */
    private fun shownMonth(): YearMonth = rule.onAllNodes(hasTestTagPrefix(NAV_MONTH_TAG_PREFIX)).fetchSemanticsNodes().single()
        .config[SemanticsProperties.TestTag].removePrefix(NAV_MONTH_TAG_PREFIX).let { YearMonth.parse(it) }

    private fun hasTestTagPrefix(prefix: String) =
        androidx.compose.ui.test.SemanticsMatcher("test tag starts with $prefix") {
            it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(prefix) == true
        }

    private fun showDay(date: LocalDate) {
        reveal(NAV_DAY_TAG_PREFIX + date)
        rule.onNodeWithTag(NAV_DAY_TAG_PREFIX + date).performClick()
        waitFor { viewModel.screen.value == Screen.Day(date) && viewModel.content.value != null }
        rule.waitForIdle()
    }

    /** Swipes the row whose text is [text] by [fraction] of the list width; negative is a left swipe. */
    private fun swipeRow(text: String, fraction: Float) {
        val y = rule.onNodeWithText(text).fetchSemanticsNode().boundsInRoot.center.y
        val list = rule.onNodeWithTag(SHELL_LIST_TAG)
        val width = list.fetchSemanticsNode().size.width.toFloat()
        list.performTouchInput {
            val startX = if (fraction > 0f) width * 0.2f else width * 0.9f
            swipe(start = Offset(startX, y), end = Offset(startX + width * fraction, y), durationMillis = 300)
        }
        rule.waitForIdle()
    }

    private fun pressBack() {
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    @Test
    fun fechasIsAMonthCalendarWithTheFutureDayHighlightedAndTheMonthLabelInTheHeader() {
        launch()

        rule.onNodeWithTag(NAV_MONTH_TAG_PREFIX + YearMonth.of(2026, 12)).assertTextEquals("Diciembre 2026")
        for (day in listOf(future, today, d1)) {
            rule.onNodeWithTag(NAV_DAY_TAG_PREFIX + day).assertContentDescriptionEquals(viewModel.dateLabel(day))
        }
        assertEquals("the section header is there once", 1, countTag("navSection:Fechas"))
        assertEquals("one month at a time, not a list of months", 1, rule.onAllNodes(hasTestTagPrefix(NAV_MONTH_TAG_PREFIX)).fetchSemanticsNodes().size)
        assertTrue("Fechas follows Pantallas", top("navSection:Fechas") > top(NAV_SCREEN_TAG_PREFIX + "RITUAL"))
        assertTrue("the calendar is under the Fechas header", top("navSection:Fechas") < top(NAV_MONTH_TAG_PREFIX + YearMonth.of(2026, 12)))
    }

    @Test
    fun theArrowsGoToTheMonthsWithEntriesAndStopDimmedAtTheEnds() {
        launch()
        rule.onNodeWithContentDescription("Mes siguiente").assertIsNotEnabled()

        showMonth(YearMonth.of(2026, 11))

        rule.onNodeWithTag(NAV_MONTH_TAG_PREFIX + YearMonth.of(2026, 11)).assertTextEquals("Noviembre 2026")
        rule.onNodeWithTag(NAV_DAY_TAG_PREFIX + november).assertContentDescriptionEquals(viewModel.dateLabel(november))
        rule.onNodeWithContentDescription("Mes anterior").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Mes siguiente").assertIsEnabled()
    }

    @Test
    fun tappingTheNovemberDayShowsItAndItsCellIsSelectedAfterGoingToDecemberAndBack() {
        launch()
        showMonth(YearMonth.of(2026, 11))

        showDay(november)

        rule.onNodeWithTag(SHELL_TITLE_TAG).assertTextEquals(viewModel.dateLabel(november))
        rule.onNodeWithTag(NAV_DAY_TAG_PREFIX + november).assertIsSelected()
        showMonth(YearMonth.of(2026, 12))
        assertEquals("the November cell is not on the December grid", 0, countTag(NAV_DAY_TAG_PREFIX + november))
        showMonth(YearMonth.of(2026, 11))
        rule.onNodeWithTag(NAV_DAY_TAG_PREFIX + november).assertIsSelected()
    }

    @Test
    fun whenAnExternalEditRemovesTheLastEntryOfTheShownMonthTheCalendarShowsTheNewestMonth() {
        launch()
        showMonth(YearMonth.of(2026, 11))

        file.writeBytes(bytesOf(journal.filterNot { it.contains("noviembre") || it == dayHeading(november) }))
        watcher.emit(null)

        waitFor { countTag(NAV_MONTH_TAG_PREFIX + YearMonth.of(2026, 12)) > 0 }
        assertEquals("the emptied month is gone", 0, countTag(NAV_MONTH_TAG_PREFIX + YearMonth.of(2026, 11)))
    }

    @Test
    fun tappingADayShowsItsLabelAndItsEntriesInFileOrderAndSelectsTheRow() {
        launch()
        val before = file.readBytes()

        showDay(d1)

        rule.onNodeWithTag(SHELL_TITLE_TAG).assertTextEquals("01.Dic.Mar")
        rule.onNodeWithTag(NAV_DAY_TAG_PREFIX + d1).assertIsSelected()
        val shown = listOf("a", "b", "c", "d", "hija de d")
        assertEquals("rows follow the file order", shown.sortedBy { topOfText(it) }, shown)
        assertTrue("the child is indented under its parent", rule.onNodeWithText("hija de d").fetchSemanticsNode().boundsInRoot.left >
            rule.onNodeWithText("d").fetchSemanticsNode().boundsInRoot.left)
        assertEquals("only the shown day's entries", 0, count("hoy") + count("de noviembre") + count("futura"))
        reveal(NAV_SCREEN_TAG_PREFIX + ListScreen.PENDIENTES.name)
        val pendientesRow = rule.onNodeWithTag(NAV_SCREEN_TAG_PREFIX + ListScreen.PENDIENTES.name).fetchSemanticsNode()
        assertTrue("no list is selected in the panel while a day is shown", pendientesRow.config.getOrNull(SemanticsProperties.Selected) != true)
        assertArrayEquals("opening a day writes nothing", before, file.readBytes())
    }

    @Test
    fun theCircleTapWritesOnlyThatLineAndRightSwipeMigratesAndUndoRestoresTheBytes() {
        launch()
        showDay(d1)
        val original = file.readBytes()

        rule.onAllNodesWithContentDescription("Marcar como hecha")[0].performClick()
        waitForBytes(original)

        val diff = ByteDiff.diff(original, file.readBytes())
        assertEquals(1, diff.removed.size)
        assertEquals("- [ ] a", ByteDiff.lines(original)[diff.removed.single()].trimEnd('\n'))
        assertEquals("- [x] a", ByteDiff.lines(file.readBytes())[diff.added.single()].trimEnd('\n'))
        waitForText("Tarea completada")
        rule.onNodeWithText("Deshacer").performClick()
        waitFor { file.readBytes().contentEquals(original) }

        swipeRow("d", 0.6f)
        waitForBytes(original)
        assertTrue("the original is now [>]", "- [>] \$CASA: d" in fileLines())
        assertTrue("its copy sits under tomorrow's heading", dayHeading(today.plusDays(1)) in fileLines())
        waitForText("Tarea migrada")
        rule.onNodeWithText("Deshacer").performClick()
        waitFor { file.readBytes().contentEquals(original) }
    }

    @Test
    fun plusStillCreatesTheEntryUnderTodayNotUnderTheShownDay() {
        launch()
        showDay(d1)
        val original = file.readBytes()

        rule.onNodeWithContentDescription("Agregar").performClick()
        waitFor { countTag(COMPOSER_TEXT_TAG) > 0 }
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("nueva")
        rule.onNodeWithText("Agregar tarea").performClick()
        waitForBytes(original)

        val lines = fileLines()
        val added = lines.indexOf("- [ ] nueva")
        assertTrue("the entry exists", added >= 0)
        assertTrue("after today's heading", added > lines.indexOf(dayHeading(today)))
        assertTrue("before the future heading, so inside today's block", added < lines.indexOf(dayHeading(future)))
        assertEquals("the shown day does not list it", 0, count("nueva"))
    }

    @Test
    fun aWriteBuiltFromAStaleModelIsDiscardedAndTheRowRollsBack() {
        launch()
        showDay(d1)
        val pending = described("Marcar como hecha")
        // An editor outside the app rewrites the target line; the screen has not heard of it (no watcher event).
        val rewritten = bytesOf(journal.map { if (it == "- [ ] a") "- [ ] a editada" else it })
        file.writeBytes(rewritten)

        rule.onAllNodesWithContentDescription("Marcar como hecha")[0].performClick()

        waitForText("No se aplicó el cambio: el archivo cambió mientras tanto.")
        waitFor { described("Marcar como hecha") == pending }
        assertEquals(0, count("Deshacer"))
        assertArrayEquals("nothing was written over the external edit", rewritten, file.readBytes())
    }

    @Test
    fun backFromTheDayShowsPendientesAndAnotherPanelRowLeavesIt() {
        launch()
        showDay(d1)

        pressBack()
        waitFor { viewModel.screen.value == Screen.Home }
        rule.onNodeWithTag(SHELL_TITLE_TAG).assertTextEquals("Pendientes")
        reveal(NAV_SCREEN_TAG_PREFIX + ListScreen.PENDIENTES.name)
        rule.onNodeWithTag(NAV_SCREEN_TAG_PREFIX + ListScreen.PENDIENTES.name).assertIsSelected()

        showDay(d1)
        reveal(NAV_SCREEN_TAG_PREFIX + ListScreen.TERMINADAS.name)
        rule.onNodeWithTag(NAV_SCREEN_TAG_PREFIX + ListScreen.TERMINADAS.name).performClick()
        waitFor { viewModel.screen.value == Screen.Entries(ListScreen.TERMINADAS) }
        rule.onNodeWithTag(SHELL_TITLE_TAG).assertTextEquals("Terminadas")
    }

    @Test
    fun noPantallasRowIsSelectedWhileADayIsShownAndNoMenuOpensOnTwoPanes() {
        launch()
        showDay(d1)
        // On two panes there is no "Más" popover (spec 17 sections 3.3 and 6): a menu state is closed at once and nothing is drawn.
        rule.runOnUiThread { viewModel.openMenu() }
        waitFor { !viewModel.menuOpen.value }
        assertEquals("no popover pane is drawn", 0, rule.onAllNodes(hasPaneTitle("Más")).fetchSemanticsNodes().size)

        // The sidebar's six "Pantallas" rows are the selector there, and none is selected while a day is shown (spec 17 3.5).
        reveal(NAV_SCREEN_TAG_PREFIX + ListScreen.PENDIENTES.name)
        val rows = rule.onAllNodes(hasTestTagPrefix(NAV_SCREEN_TAG_PREFIX)).fetchSemanticsNodes()
        assertEquals("the six rows are shown", 6, rows.size)
        val selected = rows.count { it.config.getOrNull(SemanticsProperties.Selected) == true }
        assertEquals("no list is selected while a day is shown", 0, selected)
    }

    @Test
    @Config(qualifiers = ONE_PANE)
    fun thePopoverOpenedFromTheDayHasNoActiveRowAndNoPill() {
        // Spec 17 §3.5, UI-SPEC "Day view (no active section)": the capsule shows, all four segments inactive, no pill.
        launch(onePane = true)
        rule.runOnUiThread { viewModel.navigate(Screen.Day(d1)) }
        waitFor { viewModel.screen.value == Screen.Day(d1) && viewModel.content.value != null }
        rule.onNodeWithTag(SHELL_TITLE_TAG).assertTextEquals(viewModel.dateLabel(d1))
        val capsule = rule.onNodeWithTag(SECTION_CAPSULE_TAG).fetchSemanticsNode()
        assertEquals("the capsule reports no pill", false, capsule.config.getOrNull(PillVisible))
        assertEquals("and no slot", null, capsule.config.getOrNull(PillSlot))
        val inCapsule = hasAnyAncestor(hasTestTag(SECTION_CAPSULE_TAG))
        val segments = rule.onAllNodes(inCapsule and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)).fetchSemanticsNodes()
        assertEquals("the four segments are shown", 4, segments.size)
        assertEquals("no segment is selected on a day", 0, segments.count { it.config.getOrNull(SemanticsProperties.Selected) == true })
        val more = rule.onNode(hasContentDescription("Más") and inCapsule)
        assertEquals("Más has no section to name", null, more.fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription))

        // The "Más" popover opened from the day has no active row (UI-SPEC "Icons", popover rows) and the pill stays hidden.
        more.performClick()
        rule.waitForIdle()
        assertTrue("the popover is open", viewModel.menuOpen.value)
        assertEquals("one popover pane", 1, rule.onAllNodes(hasPaneTitle("Más")).fetchSemanticsNodes().size)
        val rows = rule.onAllNodesWithTag(MORE_ENTRY_TAG).fetchSemanticsNodes()
        assertEquals("the popover has its three rows", 3, rows.size)
        assertEquals("no row's icon is active while a day is shown", 0, rows.count { it.config.getOrNull(MoreIconActive) == true })
        assertEquals("no row is selected", 0, rows.count { it.config.getOrNull(SemanticsProperties.Selected) == true })
        val open = rule.onNodeWithTag(SECTION_CAPSULE_TAG).fetchSemanticsNode()
        assertEquals("the pill stays hidden with the popover open", false, open.config.getOrNull(PillVisible))
        assertEquals("the day is still shown", Screen.Day(d1), viewModel.screen.value)
    }

    private fun hasPaneTitle(title: String) =
        androidx.compose.ui.test.SemanticsMatcher("has the pane title $title") {
            it.config.getOrNull(SemanticsProperties.PaneTitle) == title
        }

    @Test
    fun aFilterThatMatchesNothingOnTheDayShowsTheFilterEmptyStateAndQuitarFiltroBringsTheRowsBack() {
        launch()
        showDay(d1)
        // The shared day filter, set on one day, leaves another day with nothing to show.
        rule.runOnUiThread { viewModel.applyView(TagFilter(included = setOf("CASA")), grouped = false) }
        showDay(today)
        waitForText(FILTER_EMPTY_TEXT)
        rule.onNodeWithTag(FILTER_EMPTY_CLEAR_TAG).performClick()
        waitForText("hoy")
    }

    @Test
    fun inReadOnlyTheTitleOfTheDayViewIsTheDayLabel() {
        launch()
        showDay(d1)

        file.writeBytes(byteArrayOf(0xC3.toByte(), 0x28, 0x0A))
        watcher.emit(null)

        waitFor { viewModel.repositoryState.value is RepositoryState.ReadOnly }
        waitFor { countTag(SHELL_TITLE_TAG) > 0 }
        rule.onNodeWithTag(SHELL_TITLE_TAG).assertTextEquals("01.Dic.Mar")
    }


    // ---- A day opened from «Fechas» has no day filter, in both surfaces (06.1-07, ADR-264 D-20) -----------------------

    /** What the day part of a filter says: its area label, its shortcuts and the row of the calendar. */
    private val dayPartTexts = listOf("Día", "Hoy", "Ayer", "Últimos 7 días", "Otro día o rango")

    private val dayPartTags = listOf("today", "yesterday", "last7", "calendar")

    private fun inThePanel(text: String) = hasText(text) and hasAnyAncestor(hasTestTag(NAV_PANE_TAG))

    private fun panelCount(text: String): Int = rule.onAllNodes(inThePanel(text)).fetchSemanticsNodes().size

    private fun viewOfList(list: ListScreen) = viewModel.views.value.getValue(ViewKey.OfList(list))

    private fun expandTheSidebarFilter() {
        reveal(NAV_FILTERS_TAG)
        if (rule.onNodeWithTag(NAV_FILTERS_TAG).fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)?.startsWith("Desplegado") != true) {
            rule.onNodeWithTag(NAV_FILTERS_TAG).performClick()
        }
        rule.waitForIdle()
    }

    /** The shown day, which is never under a section heading: a heading with a date in it that is not the title. */
    private val dayHeadingNode = isHeading() and hasText(".Dic.", substring = true) and hasTestTag(SHELL_TITLE_TAG).not()

    @Test
    @Config(qualifiers = "w411dp-h1400dp-xhdpi")
    fun onOnePaneTheFilterOfADayHasNoDayPartAndItsTagsStillWork() {
        launch(onePane = true)
        // On a list the popover does offer the day part, so that its absence below means something.
        rule.runOnUiThread { viewModel.openFilter() }
        waitFor { countTag(FILTER_APPLY_TAG) > 0 }
        assertEquals(1, count("Día"))
        assertEquals(dayPartTags.size, dayPartTags.count { countTag(FILTER_DAY_TAG_PREFIX + it) == 1 })
        rule.runOnUiThread { viewModel.closeFilter() }
        waitFor { countTag(FILTER_APPLY_TAG) == 0 }

        rule.runOnUiThread { viewModel.navigate(Screen.Day(d1)) }
        waitFor { viewModel.screen.value == Screen.Day(d1) && viewModel.content.value != null }
        rule.runOnUiThread { viewModel.openFilter() }
        waitFor { countTag(FILTER_APPLY_TAG) > 0 }

        for (text in dayPartTexts) assertEquals("«$text» is not offered inside a day", 0, count(text))
        for (tag in dayPartTags) assertEquals(0, countTag(FILTER_DAY_TAG_PREFIX + tag))
        assertEquals("the tags are there", listOf(1, 1, 1), listOf("Incluir", "Excluir", "Agrupar por tag").map(::count))
        rule.onNodeWithTag(FILTER_INCLUDE_TAG_PREFIX + "CASA").performClick()
        rule.onNodeWithTag(FILTER_APPLY_TAG).performClick()
        waitFor { countTag(FILTER_APPLY_TAG) == 0 }
        assertEquals(ScreenView(TagFilter(setOf("CASA"))), viewModel.views.value.getValue(ViewKey.OfDay))
        assertEquals("the day shows the rows with the tag", 1, count("d"))
        assertEquals(0, count("a"))
    }

    @Test
    fun onTwoPanesTheSidebarFilterOfADayHasNoDayPartAndTheListHasItBackWithItsDay() {
        launch()
        expandTheSidebarFilter()
        // The baseline: on a list the panel's filter offers the day part, one of each.
        waitFor { panelCount("Día") == 1 }
        assertEquals(dayPartTags.size, dayPartTags.count { countTag(INLINE_DAY_TAG_PREFIX + it) == 1 })
        rule.runOnUiThread { viewModel.applyView(TagFilter(), DayFilter.Yesterday, false) }
        waitFor { count("hoy") == 0 }

        showDay(d1)

        waitFor { panelCount("Día") == 0 }
        for (text in dayPartTexts) assertEquals("«$text» is not offered inside a day", 0, panelCount(text))
        for (tag in dayPartTags) assertEquals(0, countTag(INLINE_DAY_TAG_PREFIX + tag))
        reveal(INLINE_INCLUDE_TAG_PREFIX + "CASA")
        assertEquals("the tags, the combiner and the group mode are there", listOf(1, 1, 1, 1), listOf("Incluir", "Excluir", "Y (todos)", "Agrupar por tag").map(::panelCount))
        rule.onNodeWithTag(INLINE_INCLUDE_TAG_PREFIX + "CASA").performClick()
        waitFor { viewModel.views.value.getValue(ViewKey.OfDay).filter == TagFilter(setOf("CASA")) }
        assertNull("the day view holds no day", viewModel.views.value.getValue(ViewKey.OfDay).days)
        assertEquals("Pendientes kept its own", DayFilter.Yesterday, viewOfList(ListScreen.PENDIENTES).days)

        rule.runOnUiThread { viewModel.navigate(Screen.Home) }
        waitFor { viewModel.screen.value == Screen.Home }
        reveal(INLINE_DAY_TAG_PREFIX + "yesterday")
        waitFor { panelCount("Día") == 1 }
        rule.onNodeWithTag(INLINE_DAY_TAG_PREFIX + "yesterday").assertIsSelected()
        assertEquals(ScreenView(days = DayFilter.Yesterday), viewOfList(ListScreen.PENDIENTES))
    }

    @Test
    fun aDayGivenToTheViewModelWhileADayIsOpenIsNeverKeptAndTheDayShowsAllItsEntries() {
        launch()
        showDay(d1)

        rule.runOnUiThread { viewModel.applyView(TagFilter(), DayFilter.Today, false) }
        rule.runOnUiThread { viewModel.applyView(TagFilter(), grouped = false) }
        rule.waitForIdle()

        assertEquals(ScreenView(), viewModel.views.value.getValue(ViewKey.OfDay))
        assertEquals(Screen.Day(d1), viewModel.screen.value)
        for (row in listOf("a", "b", "c", "d", "hija de d")) assertEquals("$row is shown", 1, count(row))
        assertEquals(0, countTag(ACTIVE_DAY_CHIP_TAG))
    }

    @Test
    fun openingADayFromFechasWhilePendientesHasADayFilterShowsTheWholeDayInFileOrderAndKeepsThatFilter() {
        launch()
        rule.runOnUiThread { viewModel.applyView(TagFilter(), DayFilter.Today, false) }
        waitFor { count("hoy") == 1 && count("a") == 0 }

        showDay(d1)

        val shown = listOf("a", "b", "c", "d", "hija de d")
        for (row in shown) assertEquals("$row is shown", 1, count(row))
        assertEquals("in file order", shown.sortedBy { topOfText(it) }, shown)
        assertEquals("no section heading", 0, rule.onAllNodes(dayHeadingNode).fetchSemanticsNodes().size)
        assertEquals("no day chip", 0, countTag(ACTIVE_DAY_CHIP_TAG))
        assertEquals("the filter of Pendientes is kept", DayFilter.Today, viewOfList(ListScreen.PENDIENTES).days)
        assertNull(viewModel.views.value.getValue(ViewKey.OfDay).days)
    }
}
