package dev.tonatiuham.dotmark.ui

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.DayFilter
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.projection.originalDateLabel
import dev.tonatiuham.dotmark.domain.settings.Accent
import dev.tonatiuham.dotmark.domain.settings.ThemeMode
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.ui.components.ENTRY_ROW_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.lists.EMPTY_STATE_TAG
import dev.tonatiuham.dotmark.ui.lists.FILTER_EMPTY_CLEAR_TAG
import dev.tonatiuham.dotmark.ui.lists.FILTER_EMPTY_TAG
import dev.tonatiuham.dotmark.ui.lists.HOME_DONE_HEADER_TAG
import dev.tonatiuham.dotmark.ui.lists.HOME_NOTES_HEADER_TAG
import dev.tonatiuham.dotmark.ui.lists.HOME_PENDING_HEADER_TAG
import dev.tonatiuham.dotmark.ui.lists.RowCardGap
import dev.tonatiuham.dotmark.ui.lists.notesAmber
import dev.tonatiuham.dotmark.ui.lists.notesCardFill
import dev.tonatiuham.dotmark.ui.morph.windowPixels
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import dev.tonatiuham.dotmark.ui.theme.dotmarkColors
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import kotlin.math.abs

/**
 * The blocks of the home (spec 05 section 3.1.1, ADR-248) in the real app: Pendientes, Notas and Terminadas recientes, each
 * with an icon, a title and a count of its visible first-level entries, read as a heading; no block when it has nothing and
 * none in the group-by-tag mode; the notes in a glass card with a subtle amber tint; and in every list each first-level entry
 * with its children is one card, apart from the next by a small gap. What is shown and its gestures do not change.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h1400dp-xhdpi")
class HomeBlocksUiTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 2)
    private val preferences = InMemoryPreferencesStore()
    private lateinit var viewModel: AppViewModel

    private val journal = listOf(
        "- [ ] uno",
        "- [ ] \$CASA: dos",
        "\t- [ ] dos hija",
        "\t- subnota de dos",
        "- una nota",
        "- [ ] tres",
        "- [x] hecha",
        "\t- [x] hecha hija",
        "- [x] \$CASA: otra hecha",
    )

    private fun launch(
        lines: List<String> = journal,
        theme: ThemeMode = ThemeMode.DARK,
        layout: PaneLayout = PaneLayout.ONE,
        leftHanded: Boolean = false,
    ) {
        val text = (listOf("# 2026", "", dayHeading(today)) + lines).joinToString("\n", postfix = "\n")
        val file = folder.newFile("bujo.md").also { it.writeText(text) }
        runBlocking {
            preferences.setThemeMode(theme)
            preferences.setAccent(Accent.BLUE)
            preferences.setLeftHanded(leftHanded)
        }
        val repository = testRepository(prefs = preferences, watcher = FakeFileWatcher())
        runBlocking { repository.setActiveFile(file.absolutePath) }
        viewModel = AppViewModel(AppContainer(repository, preferences, PermissionChecker { true }, Clock { today }))
        rule.setContent {
            val stored by viewModel.settings.collectAsState()
            DotmarkTheme(themeMode = stored.themeMode, accent = stored.accent) { AppRoot(viewModel, paneLayout = layout) }
        }
        rule.waitUntil(5_000) { rule.onAllNodes(hasTestTag(SHELL_TITLE_TAG)).fetchSemanticsNodes().isNotEmpty() }
        rule.waitUntil(5_000) { rule.onAllNodes(rowCard, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        rule.waitUntil(5_000) { viewModel.settings.value.leftHanded == leftHanded }
        rule.mainClock.advanceTimeBy(2_000)
        rule.waitForIdle()
    }

    private fun count(matcher: SemanticsMatcher): Int = rule.onAllNodes(matcher).fetchSemanticsNodes().size

    private fun headers(tag: String): List<SemanticsNode> = rule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes()

    private fun header(tag: String): SemanticsNode = headers(tag).single()

    private fun textOf(node: SemanticsNode): String =
        node.config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString("") { it.text }

    private fun waitForHeader(tag: String, text: String) =
        rule.waitUntil(5_000) { headers(tag).singleOrNull()?.let(::textOf) == text }

    private fun isHeading(node: SemanticsNode): Boolean = SemanticsProperties.Heading in node.config

    private val rowCard = SemanticsMatcher("an entry row card") {
        it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(ENTRY_ROW_TAG_PREFIX) == true
    }

    /** The card part of the row whose own text is [text]. */
    private fun card(text: String): Rect =
        rule.onNode(rowCard and hasAnyDescendant(hasText(text)), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    private fun px(dp: Float): Float = dp * rule.density.density

    // ---- the blocks --------------------------------------------------------------------------------------------------

    @Test
    fun theHomeShowsItsThreeBlocksInOrderEachWithATitleAndTheCountOfItsFirstLevelEntriesReadAsAHeading() {
        launch()

        val pending = header(HOME_PENDING_HEADER_TAG)
        val notes = header(HOME_NOTES_HEADER_TAG)
        val done = header(HOME_DONE_HEADER_TAG)
        assertEquals("Pendientes · 3", textOf(pending))
        assertEquals("Notas de hoy · 1", textOf(notes))
        assertEquals("Terminadas recientes · 2", textOf(done))
        assertTrue("block headers are headings for TalkBack", isHeading(pending) && isHeading(notes) && isHeading(done))

        // Pendientes, then Notas, then Terminadas recientes, each over its own rows.
        val tops = listOf(
            pending.boundsInRoot.top, card("uno").top, card("tres").top, notes.boundsInRoot.top, card("una nota").top,
            done.boundsInRoot.top, card("hecha").top,
        )
        assertEquals("the blocks and their rows go top to bottom", tops.sorted(), tops)
        assertTrue("a child note of a task stays under it, in Pendientes", card("subnota de dos").top < notes.boundsInRoot.top)
    }

    @Test
    fun eachHeaderHasItsIcon() {
        launch()

        for (tag in listOf(HOME_PENDING_HEADER_TAG, HOME_NOTES_HEADER_TAG, HOME_DONE_HEADER_TAG)) {
            val icons = rule.onAllNodes(hasTestTag("$tag|icon") and hasAnyAncestor(hasTestTag(tag)), useUnmergedTree = true)
                .fetchSemanticsNodes()
            assertEquals("$tag has one icon", 1, icons.size)
            assertEquals("$tag: the icon is 24 dp", px(24f), icons.single().boundsInRoot.width, 0.5f)
        }
    }

    @Test
    fun aBlockWithNothingIsNotShown() {
        launch(listOf("- [ ] sola"))

        assertEquals("Pendientes · 1", textOf(header(HOME_PENDING_HEADER_TAG)))
        assertTrue("no notes, no Notas block", headers(HOME_NOTES_HEADER_TAG).isEmpty())
        assertTrue("no done tasks, no Terminadas recientes block", headers(HOME_DONE_HEADER_TAG).isEmpty())
    }

    @Test
    fun withTheDayNotesOffOrNoRecentDoneTheirBlocksAreNotShown() {
        launch()
        runBlocking {
            preferences.setShowNotes(false)
            preferences.setRecentDoneCount(0)
        }
        rule.waitUntil(5_000) { headers(HOME_NOTES_HEADER_TAG).isEmpty() && headers(HOME_DONE_HEADER_TAG).isEmpty() }

        assertEquals("Pendientes · 3", textOf(header(HOME_PENDING_HEADER_TAG)))
        assertEquals("the child note of a task is still shown", 1, count(hasText("subnota de dos")))
        assertEquals("the day note is not", 0, count(hasText("una nota")))
    }

    @Test
    fun withNothingPendingTheEmptyStateStaysAndOnlyTheRecentDoneBlockIsShown() {
        launch(listOf("- [x] hecha", "- [x] otra hecha"))

        rule.onNodeWithText("No tienes tareas pendientes").assertExists()
        assertTrue(headers(HOME_PENDING_HEADER_TAG).isEmpty())
        assertTrue(headers(HOME_NOTES_HEADER_TAG).isEmpty())
        assertEquals("Terminadas recientes · 2", textOf(header(HOME_DONE_HEADER_TAG)))
        assertEquals(1, count(hasText("Ver todas")))
    }

    @Test
    fun aFilterChangesTheCounts() {
        launch()

        rule.runOnUiThread { viewModel.applyView(TagFilter(included = setOf("CASA")), grouped = false) }

        waitForHeader(HOME_PENDING_HEADER_TAG, "Pendientes · 1")
        waitForHeader(HOME_DONE_HEADER_TAG, "Terminadas recientes · 1")
        assertTrue("no note meets the filter, so no Notas block", headers(HOME_NOTES_HEADER_TAG).isEmpty())
    }

    // ---- Terminadas recientes follows the day filter before it takes the newest N (D-19) -----------------------------------

    private val yesterday = today.minusDays(1)

    /** Four done tasks today (the CASA one is the fourth, outside the newest three), four yesterday (the CASA one is the second). */
    private val daysJournal = listOf(
        "- [ ] \$CASA: pendiente de hoy",
        "- [x] hoy 1", "- [x] hoy 2", "- [x] hoy 3", "- [x] \$CASA: hoy 4",
        "",
        dayHeading(yesterday),
        "- [ ] pendiente de ayer",
        "- [x] ayer 1", "- [x] \$CASA: ayer 2", "- [x] ayer 3", "- [x] \$CASA: ayer 4",
    )

    private fun launchDays() {
        runBlocking { preferences.setRecentDoneCount(3) }
        launch(daysJournal)
    }

    private fun doneRows(): List<String> = listOf("hoy 1", "hoy 2", "hoy 3", "hoy 4", "ayer 1", "ayer 2", "ayer 3", "ayer 4")
        .filter { count(hasText(it)) > 0 }

    @Test
    fun withADayFilterTheRecentDoneBlockTakesTheDaysFirstAndThenTheNewestNAndKeepsTheDateUnderEachTask() {
        launchDays()
        waitForHeader(HOME_DONE_HEADER_TAG, "Terminadas recientes · 3")
        assertEquals("without a filter: the newest three of the file", listOf("hoy 1", "hoy 2", "hoy 3"), doneRows())

        rule.runOnUiThread { viewModel.applyView(TagFilter(), DayFilter.Yesterday, grouped = false) }

        waitForHeader(HOME_DONE_HEADER_TAG, "Terminadas recientes · 3")
        rule.waitUntil(5_000) { doneRows() == listOf("ayer 1", "ayer 2", "ayer 3") }
        // The date is under each done task (D-09) and under the one pending task of the day.
        assertEquals(4, count(hasText(originalDateLabel(yesterday, today))))
        assertEquals("the block stays a flat list: no day heading", 0, count(hasText("Ayer · ${originalDateLabel(yesterday, today)}")))
    }

    @Test
    fun withOnlyTagsTheBlockTakesTheNewestNFirstAndThenFilters() {
        launchDays()
        waitForHeader(HOME_DONE_HEADER_TAG, "Terminadas recientes · 3")

        rule.runOnUiThread { viewModel.applyView(TagFilter(included = setOf("CASA")), grouped = false) }

        // The newest three are hoy 1, 2 and 3: none is CASA, so the tagged tasks outside them do not show.
        rule.waitUntil(5_000) { headers(HOME_DONE_HEADER_TAG).isEmpty() }
        assertEquals(emptyList<String>(), doneRows())
        assertEquals(0, count(hasText("Ver todas")))
    }

    @Test
    fun withADayAndATagTheDayGoesFirstThenNThenTheTag() {
        launchDays()
        waitForHeader(HOME_DONE_HEADER_TAG, "Terminadas recientes · 3")

        rule.runOnUiThread { viewModel.applyView(TagFilter(included = setOf("CASA")), DayFilter.Yesterday, grouped = false) }

        // Yesterday, the newest three (ayer 1, 2, 3), the tag: only ayer 2. Tag before N would also show ayer 4.
        waitForHeader(HOME_DONE_HEADER_TAG, "Terminadas recientes · 1")
        rule.waitUntil(5_000) { doneRows() == listOf("ayer 2") }
    }

    @Test
    fun withADayFilterTheNotesOfTodayShowOnlyWhenTheChosenDaysIncludeToday() {
        launch(listOf("- nota de hoy", "- [ ] pendiente de hoy", "", dayHeading(yesterday), "- [ ] pendiente de ayer"))
        rule.waitUntil(5_000) { headers(HOME_NOTES_HEADER_TAG).size == 1 }

        rule.runOnUiThread { viewModel.applyView(TagFilter(), DayFilter.Yesterday, grouped = false) }

        rule.waitUntil(5_000) { headers(HOME_NOTES_HEADER_TAG).isEmpty() }
        assertEquals(0, count(hasText("nota de hoy")))
        rule.onNodeWithText("pendiente de ayer").assertExists()

        rule.runOnUiThread { viewModel.applyView(TagFilter(), DayFilter.LastSevenDays, grouped = false) }

        rule.waitUntil(5_000) { headers(HOME_NOTES_HEADER_TAG).size == 1 }
        assertEquals(1, count(hasText("nota de hoy")))
    }

    @Test
    fun theBlockUnderTheViewOfADayIsTheOneOfPendientesWithTheSameFilter() {
        launchDays()
        waitForHeader(HOME_DONE_HEADER_TAG, "Terminadas recientes · 3")
        rule.runOnUiThread { viewModel.applyView(TagFilter(included = setOf("CASA")), DayFilter.Yesterday, grouped = false) }
        rule.waitUntil(5_000) { viewModel.recentDone.value?.rows?.map { it.text } == listOf("ayer 2") }
        val onHome = viewModel.recentDone.value!!.rows.map { it.key to it.text }

        rule.runOnUiThread { viewModel.navigate(Screen.Day(yesterday)) }
        rule.waitUntil(5_000) { viewModel.homeUnderDay.value != null }

        assertEquals(onHome, viewModel.homeUnderDay.value!!.second.rows.map { it.key to it.text })
    }

    @Test
    fun withNothingDoneInTheChosenDaysThereIsNoBlockAndNoVerTodas() {
        runBlocking { preferences.setRecentDoneCount(3) }
        launch(listOf("- [x] hoy", "", dayHeading(yesterday), "- [ ] pendiente de ayer"))
        waitForHeader(HOME_DONE_HEADER_TAG, "Terminadas recientes · 1")

        rule.runOnUiThread { viewModel.applyView(TagFilter(), DayFilter.Yesterday, grouped = false) }

        rule.waitUntil(5_000) { headers(HOME_DONE_HEADER_TAG).isEmpty() }
        assertEquals(0, count(hasText("Ver todas")))
        rule.onNodeWithText("pendiente de ayer").assertExists()
    }

    // ---- «Notas de hoy» (ADR-264 D-10, D-18, Q-1) ---------------------------------------------------------------------------

    /** How many cards that hold [text] also hold the date line [label]. */
    private fun cardsWithDate(text: String, label: String): Int = count(
        rowCard and hasAnyDescendant(hasText(text)) and hasAnyDescendant(hasText(label)),
    )

    private fun cardsWithDateUnmerged(text: String, label: String): Int = rule.onAllNodes(
        rowCard and hasAnyDescendant(hasText(text)) and hasAnyDescendant(hasText(label)), useUnmergedTree = true,
    ).fetchSemanticsNodes().size

    @Test
    fun theNotesBlockIsCalledNotasDeHoyIsAHeadingAndItsNotesHaveNoDateWhileThePendingTasksKeepTheirs() {
        launch()

        val notes = header(HOME_NOTES_HEADER_TAG)
        assertEquals("Notas de hoy · 1", textOf(notes))
        assertTrue("the header is a heading for TalkBack", isHeading(notes))
        val label = originalDateLabel(today, today)
        assertEquals("a pending task keeps its date", 1, cardsWithDateUnmerged("tres", label))
        assertEquals("the note of the block has no date line", 0, cardsWithDateUnmerged("una nota", label))
    }

    @Test
    fun aFirstLevelNoteOfAnotherDayWithAPendingTaskUnderItStaysInPendientesWithItsDateAndIsNotCountedInNotasDeHoy() {
        launch(
            listOf("- nota de hoy", "", dayHeading(yesterday), "- nota de ayer", "\t- [ ] tarea bajo la nota"),
        )
        rule.waitUntil(5_000) { headers(HOME_NOTES_HEADER_TAG).size == 1 }

        assertEquals("Notas de hoy · 1", textOf(header(HOME_NOTES_HEADER_TAG)))
        assertEquals("Pendientes · 1", textOf(header(HOME_PENDING_HEADER_TAG)))
        assertTrue("the note of yesterday is above the block", card("nota de ayer").top < header(HOME_NOTES_HEADER_TAG).boundsInRoot.top)
        assertEquals("with its date", 1, cardsWithDateUnmerged("nota de ayer", originalDateLabel(yesterday, today)))
    }

    @Test
    fun withTodaysNotesAndNoPendingTaskTheEmptyStateShowsAboveTheBlockWithNoPendingHeader() {
        launch(listOf("- nota de hoy"))
        rule.waitUntil(5_000) { headers(HOME_NOTES_HEADER_TAG).size == 1 }

        rule.onNodeWithText("No tienes tareas pendientes").assertExists()
        rule.onNodeWithText("Toca + para agregar una.").assertExists()
        assertTrue("no pending header", headers(HOME_PENDING_HEADER_TAG).isEmpty())
        assertEquals("Notas de hoy · 1", textOf(header(HOME_NOTES_HEADER_TAG)))
        val message = rule.onNodeWithTag(EMPTY_STATE_TAG).fetchSemanticsNode().boundsInRoot
        assertTrue("the message is above the block's header", message.bottom <= header(HOME_NOTES_HEADER_TAG).boundsInRoot.top + 0.5f)
        assertEquals("no filter message", 0, count(hasTestTag(FILTER_EMPTY_TAG)))
    }

    @Test
    fun aFilterThatLeavesOnlyTodaysNotesShowsTheFilterMessageAboveTheBlockAndQuitarFiltroBringsTheTasksBack() {
        launch(listOf("- [ ] una tarea", "- \$SOLO: nota de hoy"))
        rule.waitUntil(5_000) { headers(HOME_NOTES_HEADER_TAG).size == 1 }

        rule.runOnUiThread { viewModel.applyView(TagFilter(included = setOf("SOLO")), grouped = false) }

        rule.waitUntil(5_000) { count(hasTestTag(FILTER_EMPTY_TAG)) == 1 }
        rule.onNodeWithText("Ninguna tarea cumple el filtro").assertExists()
        val message = rule.onNodeWithTag(FILTER_EMPTY_TAG).fetchSemanticsNode().boundsInRoot
        assertTrue("the message is above the block's header", message.bottom <= header(HOME_NOTES_HEADER_TAG).boundsInRoot.top + 0.5f)
        assertTrue("no pending header", headers(HOME_PENDING_HEADER_TAG).isEmpty())
        assertEquals("the plain empty state is not shown", 0, count(hasTestTag(EMPTY_STATE_TAG)))

        rule.onNodeWithTag(FILTER_EMPTY_CLEAR_TAG).performClick()

        rule.waitUntil(5_000) { headers(HOME_PENDING_HEADER_TAG).size == 1 }
        rule.onNodeWithText("una tarea").assertExists()
        assertEquals(0, count(hasTestTag(FILTER_EMPTY_TAG)))
    }

    @Test
    fun withTheDayHoyAndPendingTasksOnlyOnOtherDaysTheFilterMessageAndTheBlockShow() {
        launch(listOf("- nota de hoy", "", dayHeading(yesterday), "- [ ] pendiente de ayer"))
        rule.waitUntil(5_000) { headers(HOME_NOTES_HEADER_TAG).size == 1 }

        rule.runOnUiThread { viewModel.applyView(TagFilter(), DayFilter.Today, grouped = false) }

        rule.waitUntil(5_000) { count(hasTestTag(FILTER_EMPTY_TAG)) == 1 }
        rule.onNodeWithText("Ninguna tarea cumple el filtro").assertExists()
        assertEquals("Notas de hoy · 1", textOf(header(HOME_NOTES_HEADER_TAG)))
        assertEquals(0, count(hasText("pendiente de ayer")))
    }

    @Test
    fun withTheDayAyerThereIsNoNotasDeHoyAndWithTheLastSevenDaysThereAreTheTasksAndTheBlockAndNoMessage() {
        launch(listOf("- nota de hoy", "", dayHeading(yesterday), "- [ ] pendiente de ayer"))
        rule.waitUntil(5_000) { headers(HOME_NOTES_HEADER_TAG).size == 1 }

        rule.runOnUiThread { viewModel.applyView(TagFilter(), DayFilter.Yesterday, grouped = false) }
        rule.waitUntil(5_000) { headers(HOME_NOTES_HEADER_TAG).isEmpty() }
        assertEquals(0, count(hasTestTag(FILTER_EMPTY_TAG)))
        assertEquals(0, count(hasTestTag(EMPTY_STATE_TAG)))

        rule.runOnUiThread { viewModel.applyView(TagFilter(), DayFilter.LastSevenDays, grouped = false) }
        rule.waitUntil(5_000) { headers(HOME_NOTES_HEADER_TAG).size == 1 }
        rule.onNodeWithText("pendiente de ayer").assertExists()
        assertEquals("Pendientes · 1", textOf(header(HOME_PENDING_HEADER_TAG)))
        assertEquals(0, count(hasTestTag(FILTER_EMPTY_TAG)))
        assertEquals(0, count(hasTestTag(EMPTY_STATE_TAG)))
    }

    @Test
    fun withNothingLeftAtAllTheWholeScreenSaysNingunaEntradaCumpleElFiltro() {
        launch(listOf("- [ ] tarea de hoy"))

        rule.runOnUiThread { viewModel.applyView(TagFilter(), DayFilter.Yesterday, grouped = false) }

        rule.waitUntil(5_000) { count(hasTestTag(FILTER_EMPTY_TAG)) == 1 }
        rule.onNodeWithText("Ninguna entrada cumple el filtro").assertExists()
        assertEquals(0, count(hasText("Ninguna tarea cumple el filtro")))
    }

    @Test
    fun withTheGroupByTagModeThereAreNoBlocksAndTodaysNotesAreInTheirSectionWithTheirDate() {
        launch(listOf("- \$CASA: nota de hoy", "- [ ] \$CASA: tarea"))

        rule.runOnUiThread { viewModel.applyView(TagFilter(), grouped = true) }
        rule.waitUntil(5_000) { headers(HOME_NOTES_HEADER_TAG).isEmpty() && count(hasText("nota de hoy")) > 0 }

        assertTrue(headers(HOME_PENDING_HEADER_TAG).isEmpty())
        assertEquals(0, count(hasText("Notas de hoy · 1")))
        assertEquals("the note keeps its date in its section", 1, cardsWithDateUnmerged("nota de hoy", originalDateLabel(today, today)))
    }


    @Test
    fun theGroupByTagModeGroupsAsBeforeWithoutTheBlocks() {
        launch()

        rule.runOnUiThread { viewModel.applyView(TagFilter(), grouped = true) }
        rule.waitUntil(5_000) { count(hasText("CASA")) > 0 }

        assertTrue(headers(HOME_PENDING_HEADER_TAG).isEmpty())
        assertTrue(headers(HOME_NOTES_HEADER_TAG).isEmpty())
        assertTrue(headers(HOME_DONE_HEADER_TAG).isEmpty())
        assertTrue("the rows are still there", count(hasText("uno")) > 0 && count(hasText("una nota")) > 0)
    }

    @Test
    fun theBlocksAreAlsoOnTwoPanes() {
        launch(layout = PaneLayout.TWO)

        assertEquals("Pendientes · 3", textOf(header(HOME_PENDING_HEADER_TAG)))
        assertEquals("Notas de hoy · 1", textOf(header(HOME_NOTES_HEADER_TAG)))
        assertEquals("Terminadas recientes · 2", textOf(header(HOME_DONE_HEADER_TAG)))
    }

    private fun checkHeaderInset(leftHanded: Boolean) {
        launch(leftHanded = leftHanded)
        val width = rule.onRoot().fetchSemanticsNode().boundsInRoot.width
        for (tag in listOf(HOME_PENDING_HEADER_TAG, HOME_NOTES_HEADER_TAG, HOME_DONE_HEADER_TAG)) {
            val title = rule.onNode(hasTestTag("$tag|title"), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            if (leftHanded) {
                assertTrue("$tag left-handed: its title starts after the 76 dp inset", title.left >= px(16f + 76f) - 0.5f)
            } else {
                assertTrue("$tag right-handed: its title ends before the 76 dp inset", title.right <= width - px(16f + 76f) + 0.5f)
            }
        }
    }

    @Test
    fun theHeadersKeepTheControlsInsetRightHanded() = checkHeaderInset(leftHanded = false)

    @Test
    fun theHeadersKeepTheControlsInsetLeftHanded() = checkHeaderInset(leftHanded = true)

    // ---- gestures and the edit morph ----------------------------------------------------------------------------------

    @Test
    fun aTapOnTheCircleMovesTheTaskToTheRecentDoneBlockAndTheCountsFollow() {
        launch()

        rule.onNode(
            hasContentDescription("Marcar como hecha") and hasAnyAncestor(rowCard and hasAnyDescendant(hasText("uno"))),
            useUnmergedTree = true,
        ).performClick()

        waitForHeader(HOME_PENDING_HEADER_TAG, "Pendientes · 2")
        waitForHeader(HOME_DONE_HEADER_TAG, "Terminadas recientes · 3")
        rule.waitUntil(5_000) { card("uno").top > header(HOME_DONE_HEADER_TAG).boundsInRoot.top }
    }

    @Test
    fun aNoteOfTheNotesCardOpensItsEditPanel() {
        launch()

        rule.onNodeWithText("una nota").performClick()
        rule.mainClock.advanceTimeBy(1_000)

        rule.waitUntil(5_000) { count(hasText("Guardar cambios")) > 0 }
    }

    // ---- the cards ----------------------------------------------------------------------------------------------------

    private fun assertCards(cards: List<Pair<String, Boolean>>) {
        val gap = px(RowCardGap.value)
        assertTrue("the gap is small but there: ${RowCardGap}", RowCardGap > 0.dp && RowCardGap <= 8.dp)
        cards.zipWithNext().forEach { (above, below) ->
            val between = card(below.first).top - card(above.first).bottom
            if (below.second) {
                assertEquals("'${above.first}' and '${below.first}' are two cards apart by the gap", gap, between, 0.5f)
            } else {
                assertEquals("'${below.first}' is in the card of '${above.first}'", 0f, between, 0.5f)
            }
        }
    }

    @Test
    fun inPendientesEachFirstLevelEntryWithItsChildrenIsOneCardApartFromTheNextByASmallGap() {
        launch()

        // (text, starts a card)
        assertCards(listOf("uno" to true, "dos" to true, "dos hija" to false, "subnota de dos" to false, "tres" to true))
        assertCards(listOf("hecha" to true, "hecha hija" to false, "otra hecha" to true))
    }

    @Test
    fun inTheOtherListsEachFirstLevelEntryWithItsChildrenIsOneCardToo() {
        launch()
        rule.runOnUiThread { viewModel.navigate(Screen.Entries(ListScreen.TERMINADAS)) }
        rule.mainClock.advanceTimeBy(2_000)
        rule.waitUntil(5_000) { count(hasText("hecha hija")) > 0 }

        assertCards(listOf("hecha" to true, "hecha hija" to false, "otra hecha" to true))
    }

    // ---- the look: pixels ---------------------------------------------------------------------------------------------

    private fun near(pixel: Int, color: Color, tolerance: Float = 0.06f): Boolean {
        val c = Color(pixel)
        return abs(c.red - color.red) < tolerance && abs(c.green - color.green) < tolerance && abs(c.blue - color.blue) < tolerance
    }

    /** How far [pixel] is from [base] toward [tint], on the channels where the two differ most. */
    private fun tintOf(pixel: Int, base: Color, tint: Color): Float {
        val c = Color(pixel)
        val channels = listOf(Triple(c.red, base.red, tint.red), Triple(c.green, base.green, tint.green), Triple(c.blue, base.blue, tint.blue))
            .filter { abs(it.third - it.second) > 0.1f }
        return channels.map { (p, b, t) -> (p - b) / (t - b) }.average().toFloat()
    }

    private fun pixelsIn(pixels: Bitmap, r: Rect, color: Color): Int =
        (r.left.toInt() until r.right.toInt()).sumOf { x ->
            (r.top.toInt() until r.bottom.toInt()).count { y -> near(pixels.getPixel(x, y), color, 0.04f) }
        }

    private fun checkNotesCard(theme: ThemeMode) {
        launch(theme = theme)
        val colors = dotmarkColors(theme == ThemeMode.DARK, Accent.BLUE)
        val pixels = windowPixels(rule.activity)

        val notes = header(HOME_NOTES_HEADER_TAG).boundsInRoot
        val y = notes.center.y.toInt()
        val inCard = pixels.getPixel((notes.left + px(4f)).toInt(), y)
        val amber = notesAmber(colors)
        val tint = tintOf(inCard, colors.surface, amber)
        assertTrue("$theme: the notes card is the glass of the cards with a subtle amber tint, 10 to 15 %: $tint", tint in 0.09f..0.16f)

        val note = card("una nota")
        val tintUnder = tintOf(pixels.getPixel((note.left + px(4f)).toInt(), note.center.y.toInt()), colors.surface, amber)
        assertTrue("$theme: the note sits on the same amber card: $tintUnder", tintUnder in 0.09f..0.16f)

        val row = card("uno")
        assertTrue(
            "$theme: a task card has no amber",
            near(pixels.getPixel((row.left + px(4f)).toInt(), row.center.y.toInt()), colors.surface, 0.02f),
        )
        assertTrue("$theme: the notes icon is amber", pixelsIn(pixels, notes, amber) > 20)
        assertEquals("$theme: the Pendientes header has no amber", 0, pixelsIn(pixels, header(HOME_PENDING_HEADER_TAG).boundsInRoot, amber))
        assertEquals("$theme: no \"Nota\" chip", 0, count(hasText("Nota")))
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theNotesCardIsTheCardGlassWithASubtleAmberTintAndNoNotaChipInTheDarkTheme() = checkNotesCard(ThemeMode.DARK)

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theNotesCardIsTheCardGlassWithASubtleAmberTintAndNoNotaChipInTheLightTheme() = checkNotesCard(ThemeMode.LIGHT)

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theNotesCountIsAmberInTheDarkTheme() {
        launch()
        val colors = dotmarkColors(true, Accent.BLUE)
        val pixels = windowPixels(rule.activity)
        // The title text is "Notas" in textPrimary and "· N" in amber: what is amber in it is the count.
        val title = rule.onNode(hasTestTag("$HOME_NOTES_HEADER_TAG|title"), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("the count is amber", pixelsIn(pixels, title, notesAmber(colors)) > 10)
    }

    /** WCAG contrast ratio of [a] over [b]. */
    private fun contrast(a: Color, b: Color): Float {
        val (high, low) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (high + 0.05f) / (low + 0.05f)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theNotesCountIsADarkerAmberInTheLightThemeThatReadsOnItsCard() {
        launch(theme = ThemeMode.LIGHT)
        val colors = dotmarkColors(false, Accent.BLUE)
        // The value ADR-251 (e) records: Latte's Yellow darkened, same hue and saturation, to 4.5:1 on the card.
        val countAmber = Color(0xFF764B0F)
        assertTrue("4.5:1 on the card's light fill", contrast(countAmber, notesCardFill(colors)) >= 4.5f)
        val pixels = windowPixels(rule.activity)
        val title = rule.onNode(hasTestTag("$HOME_NOTES_HEADER_TAG|title"), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("the count is that amber", pixelsIn(pixels, title, countAmber) > 10)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun aCardHasRoundedCornersOnlyAtItsOwnTopAndBottom() {
        launch()
        val colors = dotmarkColors(true, Accent.BLUE)
        val pixels = windowPixels(rule.activity)
        fun at(x: Float, y: Float) = pixels.getPixel(x.toInt(), y.toInt())
        val inset = px(1.5f)

        val parent = card("dos")
        val child = card("subnota de dos")
        assertTrue("the first row of a card is rounded at its top", near(at(parent.left + inset, parent.top + inset), colors.background))
        assertTrue("…and square at its bottom, where its child goes on", near(at(parent.left + inset, parent.bottom - inset), colors.surface))
        val middle = card("dos hija")
        assertTrue("a middle row is square at its top", near(at(middle.left + inset, middle.top + inset), colors.surface))
        assertTrue("…and at its bottom", near(at(middle.left + inset, middle.bottom - inset), colors.surface))
        assertTrue("the last row of a card is square at its top", near(at(child.left + inset, child.top + inset), colors.surface))
        assertTrue("…and rounded at its bottom", near(at(child.left + inset, child.bottom - inset), colors.background))
        assertFalse("a lone card is rounded too", near(at(card("uno").left + inset, card("uno").top + inset), colors.surface))
    }
}
