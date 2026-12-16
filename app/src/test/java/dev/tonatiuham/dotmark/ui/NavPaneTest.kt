package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.FaultyFileOps
import dev.tonatiuham.dotmark.data.FileOps
import dev.tonatiuham.dotmark.data.FileRepository
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.NioFileOps
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.RecentFile
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.data.hasStarted
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.projection.MonthGroup
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.ui.filter.INLINE_GROUP_TAG
import dev.tonatiuham.dotmark.ui.filter.NAV_FILTERS_TAG
import dev.tonatiuham.dotmark.ui.layout.CONTENT_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_MONTH_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_RECENT_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_REMOVE_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_SCREEN_ROWS_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_SCREEN_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_SECTION_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_TAG_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NavPane
import dev.tonatiuham.dotmark.ui.layout.NAV_GEAR_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_HEADER_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_SIDEBAR_TAG
import dev.tonatiuham.dotmark.ui.layout.SELECTION_MARKER_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.nav.PillSlot
import dev.tonatiuham.dotmark.ui.nav.PillVisible
import dev.tonatiuham.dotmark.ui.ritual.RITUAL_ACTION_MIGRATE
import dev.tonatiuham.dotmark.ui.ritual.RITUAL_SCREEN_TAG
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_NOTIFICATION_TIME_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_SCREEN_TAG
import dev.tonatiuham.dotmark.ui.settings.TIME_PICKER_SAVE_TAG
import dev.tonatiuham.dotmark.ui.settings.TIME_PICKER_SHEET_TAG
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_TEXT_TAG
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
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
import java.io.File
import java.time.LocalDate
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

private const val INNER_SCREEN = "w933dp-h704dp"

/** The inner screen in portrait: 704 x 933 dp, so the left panel is 234.7 dp wide (ADR-195, ADR-202). */
private const val INNER_PORTRAIT = "w704dp-h933dp"

/** A window tall enough for the whole panel to be composed at once, in two panes. */
private const val TALL_INNER = "w933dp-h1600dp"

/**
 * LAY-04, the left panel on the inner screen: the Tags section (D-05..D-07) as chips between Pantallas and Fechas, a tap that
 * filters the screen shown (and a second tap that clears it), a tap from the settings that opens Pendientes, the empty sections
 * that show their header and nothing else, "Archivos recientes" (D-16, Q7), the panel around the ritual and the settings (D-13),
 * its inert state under a sheet or "Ver qué pasó" (Q10), its read-only form (Q6) and its legibility at 234 dp (Q8).
 * Real temp files; synthetic text only.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = INNER_SCREEN)
class NavPaneTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 2)
    private val d1 = LocalDate.of(2026, 12, 1)

    private lateinit var file: File
    private lateinit var second: File
    private lateinit var repository: FileRepository
    private lateinit var viewModel: AppViewModel

    private fun bytesOf(lines: List<String>): ByteArray = lines.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)

    /** Three tags written out of alphabetical order, one entry each, and an untagged one. */
    private val journal = listOf(
        "# 2026", "",
        dayHeading(d1), "- [ ] \$TRABAJO: informe", "- [ ] \$CASA: limpiar", "- [ ] \$AMIGOS: cena", "- [ ] suelta",
    )

    /**
     * Composes the app over a file with [lines] (or [bytes]). With [withSecondFile] another file is the previous recent, in
     * [secondDirectory]; with [ritualDone] the stored ritual date is today, so the ritual row shows its mark.
     */
    private fun launch(
        lines: List<String> = journal,
        bytes: ByteArray = bytesOf(lines),
        withSecondFile: Boolean = false,
        secondDirectory: File = folder.root,
        secondName: String = "otro.md",
        ritualDone: Boolean = false,
        // A panel longer than the window does not compose the calendar's header until it is scrolled to.
        waitForCalendar: Boolean = true,
        ops: FileOps = NioFileOps(),
    ) {
        file = folder.newFile("bujo.md")
        file.writeBytes(bytes)
        second = File(secondDirectory, secondName)
        val preferences = InMemoryPreferencesStore()
        val watcher = FakeFileWatcher()
        repository = testRepository(ops = ops, prefs = preferences, watcher = watcher, debounceMillis = 50)
        runBlocking {
            if (withSecondFile) {
                second.writeBytes(bytesOf(listOf("# 2026", "", dayHeading(d1), "- [ ] del otro archivo")))
                repository.setActiveFile(second.absolutePath)
            }
            repository.setActiveFile(file.absolutePath)
            if (ritualDone) preferences.setLastRitualDate(today)
        }
        val container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { today })
        viewModel = AppViewModel(container)
        rule.setContent { AppRoot(viewModel) }
        waitFor { countTag(SHELL_TITLE_TAG) > 0 && countTag(NAV_SECTION_TAG_PREFIX + if (waitForCalendar) "Fechas" else "Pantallas") > 0 && repository.hasStarted(watcher) }
    }

    private fun count(text: String): Int = rule.onAllNodesWithText(text).fetchSemanticsNodes().size

    private fun countTag(tag: String): Int = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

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

    private fun chip(tag: String) = rule.onNodeWithTag(NAV_TAG_TAG_PREFIX + tag)

    /** The chips of the Tags section: the nodes whose test tag starts with the chip prefix. */
    private fun chipCount(): Int = rule.onAllNodes(hasTestTagPrefix(NAV_TAG_TAG_PREFIX)).fetchSemanticsNodes().size

    private fun hasTestTagPrefix(prefix: String) =
        SemanticsMatcher("test tag starts with $prefix") { it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(prefix) == true }

    private fun top(tag: String) = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.top

    private fun bounds(tag: String) = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun dp(px: Float) = px / rule.density.density

    private fun pendientesView() = viewModel.views.value.getValue(ViewKey.OfList(ListScreen.PENDIENTES))

    private fun navList() = rule.onNode(hasScrollAction() and hasAnyAncestor(hasTestTag(NAV_PANE_TAG)))

    /** The panel is lazy: scrolls to the row with [tag] before a test reads or taps it. */
    private fun reveal(tag: String) {
        navList().performScrollToNode(hasTestTag(tag))
        rule.waitForIdle()
    }

    private fun recent(path: String) = rule.onNodeWithTag(NAV_RECENT_TAG_PREFIX + path)

    private fun loadedPath() = (repository.state.value as? RepositoryState.Loaded)?.path

    /**
     * What TalkBack reaches, read from the nodes Compose gives it: an ancestor with `hideFromAccessibility` does not hide a node
     * (review WR-01).
     */
    private val reached = rule.reachedByTalkBack()

    /** TalkBack reaches nothing tagged [tag], nor anything inside it. */
    private fun assertHidden(tag: String) = rule.assertNotReachedByTalkBack(hasTestTag(tag) or hasAnyAncestor(hasTestTag(tag)))

    /** Where the node tagged [tag] is now: what is hidden from TalkBack is no longer in the tree, so it is read before. */
    private fun placeOf(tag: String): Offset = bounds(tag).center

    /** A finger taps [place], whatever is there. */
    private fun tapAt(place: Offset) {
        rule.onRoot().performTouchInput { click(place) }
    }

    private fun hasPaneTitle(title: String) =
        SemanticsMatcher("has the pane title $title") { it.config.getOrNull(SemanticsProperties.PaneTitle) == title }

    @Test
    fun theTagsOfTheFileAreChipsInAlphabeticalOrderBetweenPantallasAndFechas() {
        launch()
        waitFor { countTag(NAV_TAG_TAG_PREFIX + "CASA") > 0 }

        val bounds = listOf("AMIGOS", "CASA", "TRABAJO").map { it to rule.onNodeWithTag(NAV_TAG_TAG_PREFIX + it).fetchSemanticsNode().boundsInRoot }
        assertEquals("alphabetical, wrapping like text", bounds.sortedWith(compareBy({ it.second.top }, { it.second.left })), bounds)
        assertEquals("only the tags of the file", 3, chipCount())
        assertEquals("the Tags header is there once", 1, countTag(NAV_SECTION_TAG_PREFIX + "Tags"))
        val ritual = top(NAV_SCREEN_TAG_PREFIX + "RITUAL")
        val header = top(NAV_SECTION_TAG_PREFIX + "Tags")
        val fechas = top(NAV_SECTION_TAG_PREFIX + "Fechas")
        assertTrue("Tags follows Pantallas and precedes Fechas", ritual < header && header < fechas)
        assertTrue("the chips are under the Tags header and above Fechas", bounds.all { header < it.second.top && it.second.bottom < fechas })
    }

    @Test
    fun tappingATagFiltersTheShownListAndTappingItAgainClearsTheFilterWritingNothing() {
        launch()
        waitFor { countTag(NAV_TAG_TAG_PREFIX + "TRABAJO") > 0 }
        val before = file.readBytes()
        chip("TRABAJO").assertIsNotSelected()
        assertEquals("every entry is listed before the tap", listOf(1, 1, 1, 1), listOf("informe", "limpiar", "cena", "suelta").map { count(it) })

        chip("TRABAJO").performClick()

        waitFor { count("limpiar") == 0 }
        assertEquals("only the tagged entries", 1, count("informe"))
        assertEquals(0, count("cena") + count("suelta"))
        chip("TRABAJO").assertIsSelected()
        chip("CASA").assertIsNotSelected()
        assertEquals(setOf("TRABAJO"), pendientesView().filter.included)

        chip("TRABAJO").performClick()

        waitFor { count("limpiar") == 1 }
        assertEquals("every entry is listed again", listOf(1, 1, 1, 1), listOf("informe", "limpiar", "cena", "suelta").map { count(it) })
        chip("TRABAJO").assertIsNotSelected()
        assertArrayEquals("a tag tap never writes", before, file.readBytes())
    }

    @Test
    fun aTagTapFromTheSettingsShowsPendientesFilteredByIt() {
        launch()
        waitFor { countTag(NAV_TAG_TAG_PREFIX + "CASA") > 0 }
        rule.runOnUiThread { viewModel.navigate(Screen.Settings) }
        waitFor { viewModel.screen.value == Screen.Settings }

        chip("CASA").performClick()

        waitFor { viewModel.screen.value == Screen.Home && count("limpiar") > 0 }
        assertEquals(TagFilter(included = setOf("CASA")), pendientesView().filter)
        assertEquals(0, count("informe") + count("cena") + count("suelta"))
        chip("CASA").assertIsSelected()
        rule.onNodeWithTag(SHELL_TITLE_TAG).assertTextEquals("Pendientes")
    }

    @Test
    fun aFileWithAHeadingAndNoTagsShowsTheTagsHeaderAndNoChip() {
        launch(listOf("# 2026", "", dayHeading(d1), "- [ ] sin tags"))

        assertEquals(1, countTag(NAV_SECTION_TAG_PREFIX + "Tags"))
        assertEquals("no chip and no placeholder", 0, chipCount())
        assertEquals(1, countTag(NAV_DAY_TAG_PREFIX + d1))
    }

    @Test
    fun aFileWithNoDayShowsTheFechasHeaderAndNoRow() {
        launch(listOf("# 2026"))

        assertEquals(1, countTag(NAV_SECTION_TAG_PREFIX + "Tags"))
        assertEquals(1, countTag(NAV_SECTION_TAG_PREFIX + "Fechas"))
        assertEquals(0, countTag(NAV_DAY_TAG_PREFIX + d1))
        assertEquals("no calendar: only the header (ADR-205)", 0, rule.onAllNodes(hasTestTagPrefix(NAV_MONTH_TAG_PREFIX)).fetchSemanticsNodes().size)
    }

    @Test
    fun everyChipBoxIsAtLeast48DpSquare() {
        launch()
        waitFor { countTag(NAV_TAG_TAG_PREFIX + "CASA") > 0 }

        for (tag in listOf("AMIGOS", "CASA", "TRABAJO")) {
            chip(tag).assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        }
    }

    // ---- Archivos recientes (D-16, Q7, ADR-196) ---------------------------------------------------------------------

    @Test
    @Config(qualifiers = TALL_INNER)
    fun archivosRecientesIsTheLastSectionWithTheActiveFileOnTopSelectedAndNoElegirOtro() {
        launch(withSecondFile = true)
        waitFor { countTag(NAV_RECENT_TAG_PREFIX + file.absolutePath) > 0 }

        val headers = listOf("Pantallas", "Tags", "Fechas", "Archivos recientes").map { top(NAV_SECTION_TAG_PREFIX + it) }
        assertEquals("the four headers in order", headers.sorted(), headers)
        assertTrue("the active file is on top", top(NAV_RECENT_TAG_PREFIX + file.absolutePath) < top(NAV_RECENT_TAG_PREFIX + second.absolutePath))
        assertTrue("the rows follow the last header", headers.last() < top(NAV_RECENT_TAG_PREFIX + file.absolutePath))
        recent(file.absolutePath).assertIsSelected()
        recent(second.absolutePath).assertIsNotSelected()
        recent(second.absolutePath).assertHeightIsAtLeast(48.dp)
        assertEquals("'Elegir otro' stays in the settings", 0, count("Elegir otro"))
        assertEquals("no message text", 0, count("No se encontró"))
    }

    @Test
    @Config(qualifiers = TALL_INNER)
    fun onlyFiveRecentRowsShowWhenThereAreMore() {
        val recents = (1..7).map { RecentFile("/storage/emulated/0/archivo$it.md", available = true) }
        rule.setContent {
            DotmarkTheme {
                NavPane(
                    shown = Screen.Home,
                    ritualDoneToday = false,
                    ritualEnabled = true,
                    tags = emptyList(),
                    selectedTags = emptySet(),
                    tagColor = { Color.Gray },
                    days = emptyList(),
                    dateLabel = { it.toString() },
                    onScreen = {},
                    onRitual = {},
                    onTag = {},
                    onDay = {},
                    recents = recents,
                    activePath = recents.first().path,
                    onRecent = {},
                    onRemoveRecent = {},
                    today = LocalDate.of(2026, 12, 15),
                )
            }
        }
        waitFor { countTag(NAV_RECENT_TAG_PREFIX + recents.first().path) > 0 }

        assertEquals("the cap is five", 5, rule.onAllNodes(hasTestTagPrefix(NAV_RECENT_TAG_PREFIX)).fetchSemanticsNodes().size)
        assertEquals(0, countTag(NAV_RECENT_TAG_PREFIX + recents[5].path))
        assertEquals(1, countTag(NAV_RECENT_TAG_PREFIX + recents[4].path))
    }

    /** The text a recent row draws: the first text under its tag, in the unmerged tree (the "Quitar" text comes after it). */
    private fun labelOf(path: String): String {
        val tag = NAV_RECENT_TAG_PREFIX + path
        return rule.onAllNodes(hasAnyAncestor(hasTestTag(tag)) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
            .fetchSemanticsNodes().first().config[SemanticsProperties.Text].joinToString { it.text }
    }

    private fun composePane(recents: List<RecentFile>, activePath: String?, onRecent: (String) -> Unit = {}) {
        rule.setContent {
            DotmarkTheme {
                NavPane(
                    shown = Screen.Home,
                    ritualDoneToday = false,
                    ritualEnabled = true,
                    tags = emptyList(),
                    selectedTags = emptySet(),
                    tagColor = { Color.Gray },
                    days = emptyList(),
                    dateLabel = { it.toString() },
                    onScreen = {},
                    onRitual = {},
                    onTag = {},
                    onDay = {},
                    recents = recents,
                    activePath = activePath,
                    onRecent = onRecent,
                    onRemoveRecent = {},
                    today = LocalDate.of(2026, 12, 15),
                )
            }
        }
        waitFor { countTag(NAV_RECENT_TAG_PREFIX + recents.first().path) > 0 }
    }

    @Test
    @Config(qualifiers = TALL_INNER)
    fun everyRecentShowsOnlyItsFileNameWithTheExtensionAndTalkBackReadsTheFullPath() {
        val recents = listOf(
            RecentFile("/storage/emulated/0/notas/bullet-journal.md", available = true),
            RecentFile("/storage/emulated/0/otros/k.md", available = true),
        )
        composePane(recents, activePath = recents.first().path)

        assertEquals(listOf("bullet-journal.md", "k.md"), recents.map { labelOf(it.path) })
        assertEquals("no recent draws its full path as text", 0, count(recents[0].path) + count(recents[1].path))
        rule.onNodeWithContentDescription(recents[0].path).assertExists()
        rule.onNodeWithContentDescription(recents[1].path).assertExists()
    }

    @Test
    @Config(qualifiers = TALL_INNER)
    fun listedRecentsWithTheSameNameShowTheirFolderAndTheTapOpensTheExactPath() {
        val recents = listOf(
            RecentFile("/s/notas/j.md", available = true),
            RecentFile("/s/trabajo/j.md", available = true),
            RecentFile("/s/k.md", available = true),
        )
        val opened = mutableListOf<String>()
        composePane(recents, activePath = recents.first().path, onRecent = { opened += it })

        assertEquals(listOf("notas/j.md", "trabajo/j.md", "k.md"), recents.map { labelOf(it.path) })

        recent("/s/trabajo/j.md").performClick()
        recent("/s/k.md").performClick()

        assertEquals(listOf("/s/trabajo/j.md", "/s/k.md"), opened)
    }

    @Test
    @Config(qualifiers = TALL_INNER)
    fun anUnavailableRecentShowsItsNameAndItsQuitarKeepsTheFullPath() {
        val recents = listOf(RecentFile("/s/gone.md", available = false), RecentFile("/s/k.md", available = true))
        composePane(recents, activePath = "/s/k.md")

        assertEquals("gone.md", labelOf("/s/gone.md"))
        rule.onNodeWithContentDescription("Quitar /s/gone.md").assertHasClickAction()
    }

    @Test
    @Config(qualifiers = TALL_INNER)
    fun theLabelsAreComputedOverTheFiveListedRecentsOnly() {
        val recents = (1..5).map { RecentFile("/s/dir$it/f$it.md", available = true) } + RecentFile("/other/f1.md", available = true)
        composePane(recents, activePath = recents.first().path)

        assertEquals("a sixth recent that is not listed does not rename the first", "f1.md", labelOf(recents.first().path))
    }

    @Test
    @Config(qualifiers = INNER_PORTRAIT)
    fun twoFilesWithTheSameNameAreToldApartByTheirFolderInThePanel() {
        val directory = folder.newFolder("segunda")
        launch(withSecondFile = true, secondDirectory = directory, secondName = "bujo.md")
        reveal(NAV_RECENT_TAG_PREFIX + second.absolutePath)

        assertEquals(file.parentFile!!.name + "/bujo.md", labelOf(file.absolutePath))
        assertEquals("segunda/bujo.md", labelOf(second.absolutePath))
    }

    @Test
    fun theActiveRecentIsOneScreenReaderNodeThatSaysItsPathAndThatItIsSelected() {
        launch(withSecondFile = true)
        reveal(NAV_RECENT_TAG_PREFIX + second.absolutePath)

        // Review WR-02: TalkBack stops on merged nodes. The active row carries no click (a tap does nothing), so its
        // "selected" state must sit on the same merged node as its full path, or a screen reader reads the path alone.
        recent(file.absolutePath).assertIsSelected().assertContentDescriptionEquals(file.absolutePath)
        recent(second.absolutePath).assertIsNotSelected().assertContentDescriptionEquals(second.absolutePath)
    }

    @Test
    fun anUnavailableRecentIsOneScreenReaderNodeWithItsPathAndItsQuitarStaysItsOwnButton() {
        launch(withSecondFile = true)
        assertTrue(second.delete())
        runBlocking { repository.refresh() }
        reveal(NAV_RECENT_TAG_PREFIX + second.absolutePath)
        waitFor { countTag(NAV_REMOVE_TAG_PREFIX + second.absolutePath) > 0 }

        recent(second.absolutePath).assertIsNotSelected().assertContentDescriptionEquals(second.absolutePath)
        rule.onNodeWithTag(NAV_REMOVE_TAG_PREFIX + second.absolutePath).assertHasClickAction()
    }

    @Test
    @Config(qualifiers = INNER_PORTRAIT)
    fun theActiveFileRowShowsOnlyItsName() {
        launch(withSecondFile = true)
        reveal(NAV_RECENT_TAG_PREFIX + second.absolutePath)

        assertEquals("bujo.md", labelOf(file.absolutePath))
        assertEquals("otro.md", labelOf(second.absolutePath))
    }

    @Test
    fun tappingAnotherAvailableRecentShowsItsContentAndMarksItSelected() {
        launch(withSecondFile = true)
        reveal(NAV_RECENT_TAG_PREFIX + second.absolutePath)
        val before = file.readBytes()

        recent(second.absolutePath).performClick()

        waitFor { loadedPath() == second.absolutePath && count("del otro archivo") > 0 }
        assertEquals("the first file's entries are gone", 0, count("informe"))
        reveal(NAV_RECENT_TAG_PREFIX + second.absolutePath)
        recent(second.absolutePath).assertIsSelected()
        recent(file.absolutePath).assertIsNotSelected()
        assertArrayEquals("switching the file never writes the old one", before, file.readBytes())
    }

    @Test
    fun tappingTheActiveFileDoesNothing() {
        launch(withSecondFile = true)
        reveal(NAV_RECENT_TAG_PREFIX + file.absolutePath)

        recent(file.absolutePath).performClick()
        rule.waitForIdle()

        assertEquals(file.absolutePath, loadedPath())
        assertEquals(1, count("informe"))
        recent(file.absolutePath).assertIsSelected()
    }

    @Test
    fun anUnavailableRecentIsDimmedDoesNothingOnATapAndItsQuitarRemovesTheRowWritingNoFile() {
        launch(withSecondFile = true)
        val path = second.absolutePath
        val before = file.readBytes()
        assertTrue(second.delete())
        runBlocking { repository.refresh() }
        reveal(NAV_RECENT_TAG_PREFIX + path)
        waitFor { countTag(NAV_REMOVE_TAG_PREFIX + path) > 0 }

        recent(path).assertHasNoClickAction()
        recent(path).performClick()
        rule.waitForIdle()
        assertEquals("the active file stays", file.absolutePath, loadedPath())
        assertEquals("no message text", 0, count("No se encontró"))

        rule.onNodeWithTag(NAV_REMOVE_TAG_PREFIX + path).performClick()

        waitFor { countTag(NAV_RECENT_TAG_PREFIX + path) == 0 }
        assertFalse("Quitar never creates or deletes a file", second.exists())
        assertArrayEquals(before, file.readBytes())
    }

    // ---- The panel around the ritual and the settings (D-13) --------------------------------------------------------

    @Test
    fun theRitualOpensInTheContentPaneWithThePanelVisibleAndAPanelTapLeavesItWritingNothing() {
        launch()
        val before = file.readBytes()

        rule.runOnUiThread { viewModel.openRitual() }
        waitFor { countTag(RITUAL_SCREEN_TAG) > 0 }

        val content = bounds(CONTENT_PANE_TAG)
        val ritual = bounds(RITUAL_SCREEN_TAG)
        assertTrue("the ritual fills the content pane", ritual.left >= content.left - 1f && ritual.right <= content.right + 1f)
        assertEquals("the panel stays visible", 1, countTag(NAV_PANE_TAG))
        rule.onNodeWithTag(NAV_SCREEN_TAG_PREFIX + "RITUAL").assertIsSelected()

        rule.onNodeWithTag(NAV_SCREEN_TAG_PREFIX + ListScreen.TERMINADAS.name).performClick()

        waitFor { viewModel.screen.value == Screen.Entries(ListScreen.TERMINADAS) }
        waitFor { countTag(RITUAL_SCREEN_TAG) == 0 }
        rule.onNodeWithTag(SHELL_TITLE_TAG).assertTextEquals("Terminadas")
        assertArrayEquals("leaving the ritual from the panel writes nothing", before, file.readBytes())
    }

    @Test
    fun aRitualDecisionStillWritingWhenThePanelLeavesTheRitualStillShowsItsResult() {
        // Review IN-01: leaving the ritual from the panel disposes its screen; the decision's write goes on in the repository
        // and its result ("Tarea migrada" with "Deshacer") must still reach the app instead of being dropped.
        val ops = FaultyFileOps()
        val writing = CountDownLatch(1)
        val release = CountDownLatch(1)
        ops.beforeReplace = { _, _ ->
            writing.countDown()
            release.await(10, TimeUnit.SECONDS)
        }
        try {
            launch(ops = ops)
            rule.runOnUiThread { viewModel.openRitual() }
            waitFor { countTag(RITUAL_SCREEN_TAG) > 0 && count(RITUAL_ACTION_MIGRATE) > 0 }

            rule.onAllNodesWithText(RITUAL_ACTION_MIGRATE).onFirst().performClick()
            assertTrue("the migration is writing", writing.await(5, TimeUnit.SECONDS))
            rule.onNodeWithTag(NAV_SCREEN_TAG_PREFIX + ListScreen.TERMINADAS.name).performClick()
            waitFor { viewModel.screen.value == Screen.Entries(ListScreen.TERMINADAS) && countTag(RITUAL_SCREEN_TAG) == 0 }

            release.countDown()

            waitFor { count("Tarea migrada") > 0 }
            assertTrue("the undo offer comes with it", count("Deshacer") > 0)
        } finally {
            release.countDown()
        }
    }

    @Test
    fun tappingADayDuringTheRitualShowsThatDayAndWritesNothing() {
        launch()
        val before = file.readBytes()
        rule.runOnUiThread { viewModel.openRitual() }
        waitFor { countTag(RITUAL_SCREEN_TAG) > 0 }
        reveal(NAV_DAY_TAG_PREFIX + d1)

        rule.onNodeWithTag(NAV_DAY_TAG_PREFIX + d1).performClick()

        waitFor { viewModel.screen.value == Screen.Day(d1) && countTag(RITUAL_SCREEN_TAG) == 0 }
        assertArrayEquals(before, file.readBytes())
    }

    @Test
    fun theSettingsFillTheContentPaneWithThePanelVisibleAndBackReturnsToWhereTheyWereOpened() {
        launch()
        rule.runOnUiThread { viewModel.navigate(Screen.Entries(ListScreen.TERMINADAS)) }
        waitFor { viewModel.screen.value == Screen.Entries(ListScreen.TERMINADAS) }

        rule.onNodeWithContentDescription("Configuración").performClick()
        waitFor { countTag(SETTINGS_SCREEN_TAG) > 0 }

        val content = bounds(CONTENT_PANE_TAG)
        val settings = bounds(SETTINGS_SCREEN_TAG)
        assertTrue("the settings fill the content pane", settings.left >= content.left - 1f && settings.right <= content.right + 1f)
        assertEquals("the panel stays visible and usable", 1, countTag(NAV_PANE_TAG))
        rule.onNodeWithTag(NAV_SCREEN_TAG_PREFIX + ListScreen.PENDIENTES.name).assertHasClickAction()

        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }

        waitFor { viewModel.screen.value == Screen.Entries(ListScreen.TERMINADAS) }
        waitFor { countTag(SETTINGS_SCREEN_TAG) == 0 }
    }

    // ---- The panel under an overlay of the content pane (Q10, ADR-204) ----------------------------------------------

    /** The places of the "Terminadas" row and the CASA chip, read while the panel is in reach. */
    private fun panelPlaces(): List<Offset> =
        listOf(placeOf(NAV_SCREEN_TAG_PREFIX + ListScreen.TERMINADAS.name), placeOf(NAV_TAG_TAG_PREFIX + "CASA"))

    private fun assertPanelIsInert(places: List<Offset>) {
        val before = file.readBytes()
        assertHidden(NAV_SIDEBAR_TAG)
        assertHidden(NAV_SCREEN_TAG_PREFIX + ListScreen.TERMINADAS.name)
        assertHidden(NAV_TAG_TAG_PREFIX + "CASA")

        places.forEach(::tapAt)
        rule.waitForIdle()

        assertEquals("a panel tap under an overlay changes nothing", Screen.Home, viewModel.screen.value)
        assertFalse("and sets no filter", pendientesView().filter.isActive)
        assertArrayEquals(before, file.readBytes())
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun anOpenSheetMakesThePanelInertAndHiddenFromAccessibilityAndClosingItBringsItBack() {
        launch()
        waitFor { countTag(NAV_TAG_TAG_PREFIX + "CASA") > 0 }
        rule.onNodeWithTag(NAV_SCREEN_TAG_PREFIX + ListScreen.TERMINADAS.name).assert(reached)
        val places = panelPlaces()

        rule.onNodeWithContentDescription("Agregar").performClick()
        waitFor { countTag(COMPOSER_TEXT_TAG) > 0 }

        assertPanelIsInert(places)
        assertTrue("the composer is still open", countTag(COMPOSER_TEXT_TAG) > 0)

        rule.runOnUiThread { viewModel.closeSheet() }
        waitFor { countTag(COMPOSER_TEXT_TAG) == 0 }
        rule.onNodeWithTag(NAV_SCREEN_TAG_PREFIX + ListScreen.TERMINADAS.name).assert(reached)
        rule.onNodeWithTag(NAV_SCREEN_TAG_PREFIX + ListScreen.TERMINADAS.name).performClick()
        waitFor { viewModel.screen.value == Screen.Entries(ListScreen.TERMINADAS) }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theTimeSheetOfTheSettingsMakesThePanelInertAndClosingItBringsItBack() {
        launch()
        waitFor { countTag(NAV_TAG_TAG_PREFIX + "CASA") > 0 }
        rule.runOnUiThread { viewModel.openSettings() }
        waitFor { countTag(SETTINGS_SCREEN_TAG) > 0 }

        // Review WR-03: the settings draw their own time sheet over the content pane; the panel must be inert under it too
        // (ADR-204, Q10), so a panel tap neither leaves the settings with the sheet open nor sets a filter.
        val places = panelPlaces()
        rule.onNodeWithTag(SETTINGS_NOTIFICATION_TIME_TAG_PREFIX + "NIGHT").performScrollTo().performClick()
        waitFor { countTag(TIME_PICKER_SHEET_TAG) > 0 }

        val before = file.readBytes()
        assertHidden(NAV_SIDEBAR_TAG)
        assertHidden(NAV_SCREEN_TAG_PREFIX + ListScreen.TERMINADAS.name)
        assertHidden(NAV_TAG_TAG_PREFIX + "CASA")
        places.forEach(::tapAt)
        rule.waitForIdle()
        assertEquals("a panel tap under the time sheet changes nothing", Screen.Settings, viewModel.screen.value)
        assertFalse("and sets no filter", pendientesView().filter.isActive)
        assertTrue("the time sheet is still open", countTag(TIME_PICKER_SHEET_TAG) > 0)
        assertArrayEquals(before, file.readBytes())

        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        waitFor { countTag(TIME_PICKER_SAVE_TAG) == 0 }
        rule.onNodeWithTag(NAV_SCREEN_TAG_PREFIX + ListScreen.TERMINADAS.name).assert(reached)
        rule.onNodeWithTag(NAV_SCREEN_TAG_PREFIX + ListScreen.TERMINADAS.name).performClick()
        waitFor { viewModel.screen.value == Screen.Entries(ListScreen.TERMINADAS) }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun openingTheMenuStateOnTwoPanesClosesItAndThePanelStaysUsable() {
        launch()
        waitFor { countTag(NAV_TAG_TAG_PREFIX + "CASA") > 0 }

        // Spec 17 section 6, NAV-18: on two panes there is no menu; a menu state opened there (by a fold or a stale call) is
        // closed at once, nothing is drawn for it and the panel never turns inert because of it.
        rule.runOnUiThread { viewModel.openMenu() }
        waitFor { !viewModel.menuOpen.value }
        assertEquals("no popover pane is drawn", 0, rule.onAllNodes(hasPaneTitle("Más")).fetchSemanticsNodes().size)
        val terminadas = rule.onNodeWithTag(NAV_SCREEN_TAG_PREFIX + ListScreen.TERMINADAS.name)
        terminadas.assert(reached)
        terminadas.performClick()
        waitFor { viewModel.screen.value == Screen.Entries(ListScreen.TERMINADAS) }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theWhatHappenedPanelMakesThePanelInert() {
        launch()
        waitFor { countTag(NAV_TAG_TAG_PREFIX + "CASA") > 0 }
        // An editor outside the app rewrites every entry, so the next action on one of them is discarded.
        file.writeBytes(
            bytesOf(
                listOf(
                    "# 2026", "", dayHeading(d1),
                    "- [ ] \$TRABAJO: informe editada", "- [ ] \$CASA: limpiar editada", "- [ ] \$AMIGOS: cena editada", "- [ ] suelta editada",
                ),
            ),
        )
        val places = panelPlaces()
        rule.onAllNodesWithContentDescription("Marcar como hecha")[0].performClick()
        waitFor { count("Ver qué pasó") > 0 }
        rule.onNodeWithText("Ver qué pasó").performClick()
        waitFor { count("Qué se intentó") > 0 }

        assertPanelIsInert(places)
        assertTrue("the panel is still open", count("Qué se intentó") > 0)
    }

    // ---- The floating sidebar (spec 17 sections 3.3 and 3.4, ADR-230 R-1 and R-3, G-05-1) -----------------------------

    /** "Pantallas" of the old rail and the one-pane Filtros circle; neither exists on two panes (spec 17 §3.1, §3.3). */
    private fun railCount() =
        rule.onAllNodesWithContentDescription("Filtros").fetchSemanticsNodes().size +
            rule.onAllNodesWithContentDescription("Pantallas").fetchSemanticsNodes().size

    private fun contentList() = rule.onNode(hasTestTag(SHELL_LIST_TAG))

    /** Many tags, so the panel is longer than its window and scrolls, and many tasks, so the content list scrolls too. */
    private val longJournal = listOf("# 2026", "", dayHeading(d1)) +
        (1..24).map { "- [ ] \$ETIQUETA${it.toString().padStart(2, '0')}: tarea $it" }

    /** A finger held down on [list] that drags by [dy] in ten steps and is not released: the list scrolls while it stays down. */
    private fun dragHeld(list: SemanticsNodeInteraction, dy: Float) {
        list.performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(0f, dy), delayMillis = 16) }
        }
        rule.waitForIdle()
    }

    private fun release(list: SemanticsNodeInteraction) {
        list.performTouchInput { up() }
        rule.waitForIdle()
    }

    private fun plusCount() = rule.onAllNodesWithContentDescription("Agregar").fetchSemanticsNodes().size

    /** The sidebar, its header and its gear, which never move or hide (R-1, R-3). */
    private fun fixedParts() = listOf(bounds(NAV_SIDEBAR_TAG), bounds(NAV_HEADER_TAG), bounds(NAV_GEAR_TAG))

    @Test
    fun theSidebarFloatsInsideTheNavigationPaneWithAnEightDpMarginAndNothingOverIt() {
        launch()
        val pane = bounds(NAV_PANE_TAG)
        val sidebar = bounds(NAV_SIDEBAR_TAG)
        val margin = 8f * rule.density.density
        // Robolectric has no system bars, so the margin is the whole inset (P-4).
        assertEquals("left margin", pane.left + margin, sidebar.left, 1f)
        assertEquals("top margin", pane.top + margin, sidebar.top, 1f)
        assertEquals("right margin", pane.right - margin, sidebar.right, 1f)
        assertEquals("bottom margin", pane.bottom - margin, sidebar.bottom, 1f)

        // Nothing from outside the sidebar is drawn over it: no rail, no "+", no menu (G-05-1).
        val foreign = rule.onAllNodes(hasClickAction() and !hasAnyAncestor(hasTestTag(NAV_SIDEBAR_TAG)))
            .fetchSemanticsNodes()
            .filter { it.boundsInRoot.overlaps(sidebar) }
        assertEquals("no control outside the sidebar overlaps it: $foreign", 0, foreign.size)
        assertEquals("no rail control exists", 0, railCount())
    }

    @Test
    fun theFixedHeaderHoldsPantallasAndTheGearAndTheListScrollsBelowIt() {
        launch(longJournal, waitForCalendar = false)
        waitFor { countTag(NAV_TAG_TAG_PREFIX + "ETIQUETA01") > 0 }
        val header = bounds(NAV_HEADER_TAG)
        assertEquals("the header row is 48 dp tall", 48f, dp(header.height), 0.5f)

        val title = rule.onNodeWithTag(NAV_SECTION_TAG_PREFIX + "Pantallas")
        title.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        title.assert(hasAnyAncestor(hasTestTag(NAV_HEADER_TAG)))
        val gear = rule.onNodeWithTag(NAV_GEAR_TAG)
        gear.assertContentDescriptionEquals("Configuración").assertHasClickAction()
        gear.assert(hasAnyAncestor(hasTestTag(NAV_HEADER_TAG)))
        val gearBounds = bounds(NAV_GEAR_TAG)
        assertEquals("the gear is 48 dp wide", 48f, dp(gearBounds.width), 0.5f)
        assertEquals("the gear is 48 dp tall", 48f, dp(gearBounds.height), 0.5f)
        assertEquals("the gear is at the end of the header", header.right, gearBounds.right, 1f)
        assertTrue("the title is before the gear", bounds(NAV_SECTION_TAG_PREFIX + "Pantallas").left < gearBounds.left)

        // The list scrolls below the header to its end: the header never moves and no row goes above its bottom edge.
        repeat(12) {
            navList().performTouchInput {
                down(center)
                moveBy(Offset(0f, -120f), delayMillis = 16)
                up()
            }
            rule.waitForIdle()
            assertEquals("the header does not scroll", header, bounds(NAV_HEADER_TAG))
            assertEquals("the gear does not scroll", gearBounds, bounds(NAV_GEAR_TAG))
            // The six rows are one list item (R-2), so a row scrolled wholly out of the list stays composed while a sibling
            // is still on screen; the list clips it to nothing (empty bounds). Every row that shows is below the header.
            rule.onAllNodes(hasTestTagPrefix(NAV_SCREEN_TAG_PREFIX)).fetchSemanticsNodes().forEach { row ->
                val shown = row.boundsInRoot
                assertTrue("a Pantallas row never scrolls under the header ($shown)", shown.isEmpty || shown.top >= header.bottom - 1f)
            }
        }
        assertEquals("the list reached its end", 1, countTag(NAV_SECTION_TAG_PREFIX + "Archivos recientes"))
    }

    @Test
    fun theGearShowsTheSettingsInTheContentPaneAndWritesNothing() {
        launch()
        val before = file.readBytes()

        rule.onNodeWithTag(NAV_GEAR_TAG).performClick()
        waitFor { countTag(SETTINGS_SCREEN_TAG) > 0 }

        assertEquals(Screen.Settings, viewModel.screen.value)
        val content = bounds(CONTENT_PANE_TAG)
        val settings = bounds(SETTINGS_SCREEN_TAG)
        assertTrue("the settings show in the content pane", settings.left >= content.left - 1f && settings.right <= content.right + 1f)
        assertEquals("the sidebar stays", 1, countTag(NAV_SIDEBAR_TAG))
        assertArrayEquals("the gear writes nothing", before, file.readBytes())
    }

    @Test
    fun scrollingTheSidebarHidesNothing() {
        launch(longJournal, waitForCalendar = false)
        waitFor { countTag(NAV_TAG_TAG_PREFIX + "ETIQUETA01") > 0 }
        assertEquals("no rail in the sidebar", 0, railCount())
        val fixed = fixedParts()

        // Content moves up while the finger moves up: the user scrolls the sidebar down, and nothing hides (R-1).
        dragHeld(navList(), dy = -10f)
        assertEquals("the sidebar, its header and its gear stay while it scrolls down", fixed, fixedParts())
        assertTrue("its rows stay", rule.onAllNodes(hasTestTagPrefix(NAV_TAG_TAG_PREFIX)).fetchSemanticsNodes().isNotEmpty())
        assertEquals("the + is not part of the sidebar's scroll", 1, plusCount())

        navList().performTouchInput { repeat(10) { moveBy(Offset(0f, 10f), delayMillis = 16) } }
        rule.waitForIdle()
        assertEquals("and while it scrolls up", fixed, fixedParts())
        release(navList())
        assertEquals("and when the scroll stops", fixed, fixedParts())
        assertEquals("still no rail", 0, railCount())
    }

    @Test
    fun scrollingTheContentListHidesOnlyThePlus() {
        launch(longJournal, waitForCalendar = false)
        waitFor { countTag(NAV_TAG_TAG_PREFIX + "ETIQUETA01") > 0 && count("tarea 1") > 0 }
        assertEquals(1, plusCount())
        val fixed = fixedParts()

        dragHeld(contentList(), dy = -40f)
        assertEquals("the + hides with the content list", 0, plusCount())
        assertEquals("the sidebar never hides (R-1)", fixed, fixedParts())
        release(contentList())
        assertEquals("the + returns when the scroll stops", 1, plusCount())
        assertEquals(fixed, fixedParts())
        assertEquals("no rail anywhere", 0, railCount())
    }

    @Test
    fun theHeaderAndGearShowWithTheRitualAndTheSettings() {
        launch()
        waitFor { countTag(NAV_TAG_TAG_PREFIX + "CASA") > 0 }

        rule.runOnUiThread { viewModel.openRitual() }
        waitFor { viewModel.screen.value == Screen.Ritual && countTag(RITUAL_SCREEN_TAG) > 0 }
        assertEquals("the header stays with the ritual", 1, countTag(NAV_HEADER_TAG))
        rule.onNodeWithTag(NAV_SECTION_TAG_PREFIX + "Pantallas").assertExists()
        rule.onNodeWithTag(NAV_GEAR_TAG).assertHasClickAction()
        assertEquals("no rail with the ritual", 0, railCount())

        rule.onNodeWithTag(NAV_GEAR_TAG).performClick()
        waitFor { viewModel.screen.value == Screen.Settings && countTag(SETTINGS_SCREEN_TAG) > 0 }
        assertEquals("the header stays with the settings", 1, countTag(NAV_HEADER_TAG))
        rule.onNodeWithTag(NAV_GEAR_TAG).assertHasClickAction()
        assertEquals("no rail with the settings", 0, railCount())
    }

    /** The gear and the "Filtros" row are inert and hidden from accessibility: a tap opens neither the settings nor the options. */
    private fun assertGearAndFiltrosAreInert(screenBefore: Screen, places: List<Offset>) {
        assertHidden(NAV_GEAR_TAG)
        assertHidden(NAV_FILTERS_TAG)
        places.forEach(::tapAt)
        rule.waitForIdle()
        assertEquals("a gear tap under an overlay opens no settings", screenBefore, viewModel.screen.value)
        assertEquals("a Filtros tap under an overlay does not expand it", 0, countTag(INLINE_GROUP_TAG))
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theGearAndTheFiltrosRowAreInertAndHiddenUnderASheetAndUnderVerQuePaso() {
        launch()
        waitFor { countTag(NAV_TAG_TAG_PREFIX + "CASA") > 0 }
        rule.onNodeWithTag(NAV_GEAR_TAG).assert(reached)
        rule.onNodeWithTag(NAV_FILTERS_TAG).assert(reached)
        // The places of the gear and of the "Filtros" row, read while they are in reach.
        val places = listOf(placeOf(NAV_GEAR_TAG), placeOf(NAV_FILTERS_TAG))

        rule.onNodeWithContentDescription("Agregar").performClick()
        waitFor { countTag(COMPOSER_TEXT_TAG) > 0 }
        assertGearAndFiltrosAreInert(Screen.Home, places)
        assertTrue("the composer is still open", countTag(COMPOSER_TEXT_TAG) > 0)

        rule.runOnUiThread { viewModel.closeSheet() }
        waitFor { countTag(COMPOSER_TEXT_TAG) == 0 }
        rule.onNodeWithTag(NAV_GEAR_TAG).assert(reached)
        rule.onNodeWithTag(NAV_FILTERS_TAG).assert(reached)

        // An editor outside the app rewrites every entry, so the next action on one of them is discarded.
        file.writeBytes(
            bytesOf(
                listOf(
                    "# 2026", "", dayHeading(d1),
                    "- [ ] \$TRABAJO: informe editada", "- [ ] \$CASA: limpiar editada", "- [ ] \$AMIGOS: cena editada", "- [ ] suelta editada",
                ),
            ),
        )
        rule.onAllNodesWithContentDescription("Marcar como hecha")[0].performClick()
        waitFor { count("Ver qué pasó") > 0 }
        rule.onNodeWithText("Ver qué pasó").performClick()
        waitFor { count("Qué se intentó") > 0 }
        assertGearAndFiltrosAreInert(Screen.Home, places)
        assertTrue("the panel is still open", count("Qué se intentó") > 0)
    }

    // ---- ReadOnly (Q6, ADR-201) ------------------------------------------------------------------------------------

    @Test
    fun aReadOnlyFilePanelShowsPantallasAndRecentsAndOnlyTheHeadersOfTagsAndFechas() {
        // "café" in ISO-8859-1: the byte 0xE9 is not valid UTF-8 (ADR-148).
        val bytes = ("# 2026\n\n" + dayHeading(d1) + "\n- [ ] \$CASA: caf").toByteArray(Charsets.UTF_8) +
            byteArrayOf(0xE9.toByte(), '\n'.code.toByte())
        launch(bytes = bytes, withSecondFile = true)
        assertTrue(repository.state.value is RepositoryState.ReadOnly)

        for (name in listOf("Pantallas", "Tags", "Fechas")) assertEquals(1, countTag(NAV_SECTION_TAG_PREFIX + name))
        assertEquals(
            "the five lists and the ritual have their rows",
            6,
            rule.onAllNodes(hasTestTagPrefix(NAV_SCREEN_TAG_PREFIX)).fetchSemanticsNodes().size,
        )
        assertEquals("no tag chip", 0, chipCount())
        assertEquals("no day row", 0, countTag(NAV_DAY_TAG_PREFIX + d1))
        reveal(NAV_RECENT_TAG_PREFIX + second.absolutePath)
        assertEquals(1, countTag(NAV_SECTION_TAG_PREFIX + "Archivos recientes"))
        recent(file.absolutePath).assertIsSelected()
        recent(second.absolutePath).assertHasClickAction()

        reveal(NAV_SCREEN_TAG_PREFIX + "RITUAL")
        rule.onNodeWithTag(NAV_SCREEN_TAG_PREFIX + "RITUAL").performClick()
        rule.waitForIdle()
        assertEquals("the ritual row is inert", Screen.Home, viewModel.screen.value)
        assertArrayEquals("nothing was written", bytes, file.readBytes())
    }

    @Test
    fun anUnavailableRecentInAReadOnlyPanelIsDimmedWithQuitarAndNoMessage() {
        val bytes = ("# 2026\n\n" + dayHeading(d1) + "\n- [ ] caf").toByteArray(Charsets.UTF_8) +
            byteArrayOf(0xE9.toByte(), '\n'.code.toByte())
        launch(bytes = bytes, withSecondFile = true)
        val path = second.absolutePath
        assertTrue(second.delete())
        runBlocking { repository.refresh() }
        reveal(NAV_RECENT_TAG_PREFIX + path)
        waitFor { countTag(NAV_REMOVE_TAG_PREFIX + path) > 0 }

        recent(path).assertHasNoClickAction()
        rule.onNodeWithContentDescription("Quitar $path").assertHasClickAction()
        assertEquals("no message text", 0, count("No se encontró"))
        assertEquals("no 'Elegir otro'", 0, count("Elegir otro"))
    }

    // ---- 234 dp, the inner screen in portrait (Q8, ADR-202) ---------------------------------------------------------

    @Test
    @Config(qualifiers = INNER_PORTRAIT)
    fun inPortraitThePanelIsAboutTwoHundredAndThirtyFourDpWide() {
        launch()

        assertEquals(704f / 3f, dp(bounds(NAV_PANE_TAG).width), 1f)
    }

    /**
     * The text layout input of the text node [node]: its line limit and overflow are the wrapping policy of the row. Robolectric
     * measures glyphs about one pixel wide, so a test cannot see a line break happen at 234 dp; it asserts that the text is
     * allowed to wrap (or, for a path, to shorten in the middle) and where it sits. The real wrap is checked on the device.
     */
    private fun layoutInputOf(node: androidx.compose.ui.semantics.SemanticsNode): androidx.compose.ui.text.TextLayoutInput {
        val results = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        node.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        return results.first().layoutInput
    }

    @Test
    @Config(qualifiers = INNER_PORTRAIT)
    fun atTwoHundredAndThirtyFourDpTheRitualRowMayWrapAndKeepsItsMarkAtTheEnd() {
        launch(ritualDone = true)

        val row = bounds(NAV_SCREEN_TAG_PREFIX + "RITUAL")
        val markNode = rule.onNodeWithText("✓ hecho hoy", useUnmergedTree = true).fetchSemanticsNode()
        val nameNode = rule.onNodeWithText("Ritual de migración", useUnmergedTree = true).fetchSemanticsNode()
        val mark = markNode.boundsInRoot
        val name = nameNode.boundsInRoot
        assertTrue("the ritual row is taller than 48 dp", dp(row.height) > 48f)
        assertTrue("the mark is inside the row, at its end", mark.right <= row.right && mark.left > row.center.x)
        assertTrue("the name is not under the mark", name.right <= mark.left + 1f)
        for (node in listOf(nameNode, markNode)) {
            val input = layoutInputOf(node)
            assertEquals("the text may take as many lines as it needs", Int.MAX_VALUE, input.maxLines)
            assertTrue("the text wraps instead of being cut", input.softWrap && input.overflow != androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
    }

    @Test
    @Config(qualifiers = INNER_PORTRAIT)
    fun aRecentRowWithALongFileNameIsOneLineWithAMiddleEllipsisAnd48DpTall() {
        val longName = "n".repeat(117) + ".md"
        assertEquals(120, longName.length)
        launch(withSecondFile = true, secondName = longName)
        reveal(NAV_RECENT_TAG_PREFIX + second.absolutePath)

        val rowTag = NAV_RECENT_TAG_PREFIX + second.absolutePath
        val row = bounds(rowTag)
        val textNode = rule.onNode(hasAnyAncestor(hasTestTag(rowTag)) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
            .fetchSemanticsNode()
        val input = layoutInputOf(textNode)
        assertEquals("the row is 48 dp tall", 48f, dp(row.height), 1f)
        assertEquals("the label is the file name", longName, labelOf(second.absolutePath))
        assertEquals("the name is on one line", 1, input.maxLines)
        assertEquals("and shortens in the middle", androidx.compose.ui.text.style.TextOverflow.MiddleEllipsis, input.overflow)
        assertTrue("the name stays inside the pane", textNode.boundsInRoot.right <= bounds(NAV_PANE_TAG).right)
    }

    @Test
    @Config(qualifiers = INNER_PORTRAIT)
    fun aFortyCharacterTagChipIsNeverWiderThanThePane() {
        val tag = "ABCDEFGHIJKLMNOPQRSTUVWXYZABCDEFGHIJKLMN"
        assertEquals(40, tag.length)
        launch(listOf("# 2026", "", dayHeading(d1), "- [ ] \$$tag: texto"))
        waitFor { countTag(NAV_TAG_TAG_PREFIX + tag) > 0 }

        val nav = bounds(NAV_PANE_TAG)
        val box = bounds(NAV_TAG_TAG_PREFIX + tag)
        assertTrue("the chip is inside the pane", box.left >= nav.left && box.right <= nav.right)
        assertTrue("the chip is not wider than the pane", box.width <= nav.width)
        val sidebar = bounds(NAV_SIDEBAR_TAG)
        assertTrue("the chip is inside the floating sidebar", box.left >= sidebar.left && box.right <= sidebar.right)
    }

    // ---- Fechas as one month calendar (C-01, ADR-208) ---------------------------------------------------------------

    private val november = LocalDate.of(2026, 11, 28)
    private val future = LocalDate.of(2026, 12, 4)

    /** Entries on a November day, on the 1st, the 2nd (today) and the future 4th of December; the 3rd has none. */
    private val calendarJournal = listOf(
        "# 2026", "",
        dayHeading(november), "- [ ] de noviembre", "",
        dayHeading(d1), "- [ ] a", "",
        dayHeading(today), "- [ ] hoy", "",
        dayHeading(future), "- [ ] futura",
    )

    private fun month(year: Int, month: Int) = NAV_MONTH_TAG_PREFIX + java.time.YearMonth.of(year, month)

    /** Scrolls the panel to the calendar, whose header carries the month tag. */
    private fun revealCalendar(year: Int = 2026, month: Int = 12) {
        reveal(month(year, month))
        // Brings the calendar up to the middle of the list.
        navList().performTouchInput { swipeUp(startY = height * 0.8f, endY = height * 0.3f) }
        rule.waitForIdle()
    }

    @Test
    fun fechasIsAMonthCalendarWithAGlowingCellOnlyOnTheDaysWithEntries() {
        launch(calendarJournal)
        revealCalendar()

        rule.onNodeWithTag(month(2026, 12)).assertTextEquals("Diciembre 2026")
        for (day in listOf(d1, today, future)) {
            rule.onNodeWithTag(NAV_DAY_TAG_PREFIX + day).assertHasClickAction().assertContentDescriptionEquals(viewModel.dateLabel(day))
        }
        assertEquals("the days of December with entries are the only tagged cells", 3, rule.onAllNodes(hasTestTagPrefix(NAV_DAY_TAG_PREFIX)).fetchSemanticsNodes().size)
        rule.onNodeWithText("3").assertHasNoClickAction()
        for (weekday in listOf("Lun", "Mar", "Mie", "Jue", "Vie", "Sab", "Dom")) assertEquals(weekday, 1, count(weekday))
    }

    @Test
    fun theArrowsMoveBetweenMonthsWithEntriesAndAreDimmedAndInertAtTheEnds() {
        launch(calendarJournal)
        revealCalendar()
        rule.onNodeWithContentDescription("Mes siguiente").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Mes anterior").assertIsEnabled()

        rule.onNodeWithContentDescription("Mes anterior").performClick()

        waitFor { countTag(month(2026, 11)) > 0 }
        rule.onNodeWithTag(month(2026, 11)).assertTextEquals("Noviembre 2026")
        rule.onNodeWithTag(NAV_DAY_TAG_PREFIX + november).assertHasClickAction()
        assertEquals("December is gone from the grid", 0, countTag(NAV_DAY_TAG_PREFIX + d1))
        rule.onNodeWithContentDescription("Mes anterior").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Mes siguiente").assertIsEnabled()
        rule.onNodeWithContentDescription("Mes anterior").performClick()
        rule.waitForIdle()
        assertEquals("a dimmed arrow does nothing", 1, countTag(month(2026, 11)))
    }

    @Test
    fun theArrowsSkipTheMonthsWithoutEntries() {
        launch(
            listOf(
                "# 2026", "",
                dayHeading(LocalDate.of(2026, 10, 9)), "- [ ] octubre", "",
                dayHeading(d1), "- [ ] diciembre",
            ),
        )
        revealCalendar()

        rule.onNodeWithContentDescription("Mes anterior").performClick()

        waitFor { countTag(month(2026, 10)) > 0 }
        assertEquals("November has no entries and is skipped", 0, countTag(month(2026, 11)))
        rule.onNodeWithTag(month(2026, 10)).assertTextEquals("Octubre 2026")
        rule.onNodeWithContentDescription("Mes siguiente").performClick()
        waitFor { countTag(month(2026, 12)) > 0 }
    }

    /** The panel composed on its own, with [shown] on screen and the calendar index of [groups]. */
    private fun composeCalendarPane(shown: Screen, groups: List<MonthGroup>, activePath: String? = "/a.md") {
        rule.setContent {
            DotmarkTheme {
                NavPane(
                    shown = shown,
                    ritualDoneToday = false,
                    ritualEnabled = true,
                    tags = emptyList(),
                    selectedTags = emptySet(),
                    tagColor = { Color.Gray },
                    days = groups,
                    dateLabel = { it.toString() },
                    onScreen = {},
                    onRitual = {},
                    onTag = {},
                    onDay = {},
                    recents = listOf(RecentFile("/a.md", available = true)),
                    activePath = activePath,
                    onRecent = {},
                    onRemoveRecent = {},
                    today = LocalDate.of(2026, 12, 15),
                )
            }
        }
        waitFor { countTag(NAV_SECTION_TAG_PREFIX + "Fechas") > 0 }
    }

    @Test
    fun theCalendarOpensOnTheMonthOfTheDayShownAndOnTheNewestMonthWhenNoDayIsShown() {
        val groups = listOf(
            MonthGroup(java.time.YearMonth.of(2027, 1), listOf(LocalDate.of(2027, 1, 1))),
            MonthGroup(java.time.YearMonth.of(2026, 11), listOf(november)),
        )
        composeCalendarPane(Screen.Day(november), groups)

        rule.onNodeWithTag(NAV_DAY_TAG_PREFIX + november).assertIsSelected()
    }

    @Test
    fun afterAFileSwitchTheCalendarOpensOnTheNewestMonthOfTheNewFileEvenWhenItsIndexArrivesLater() {
        // Review WR-01: the active path of the recents changes one dispatch before the index of the new file arrives (the
        // index is computed off the main thread). The calendar must open by the rule on the new file's index, not on the old
        // file's index it still had when the path changed. The old file's newest month is November; the new file has
        // November and December, so the rule gives December (ADR-208, R4).
        val oldFile = listOf(MonthGroup(java.time.YearMonth.of(2026, 11), listOf(november)))
        val newFile = listOf(
            MonthGroup(java.time.YearMonth.of(2026, 12), listOf(d1)),
            MonthGroup(java.time.YearMonth.of(2026, 11), listOf(november)),
        )
        // (the index, the file that index belongs to, the active path of the recents)
        var state by mutableStateOf(Triple(oldFile, "/a.md", "/a.md"))
        rule.setContent {
            DotmarkTheme {
                NavPane(
                    shown = Screen.Home,
                    ritualDoneToday = false,
                    ritualEnabled = true,
                    tags = emptyList(),
                    selectedTags = emptySet(),
                    tagColor = { Color.Gray },
                    days = state.first,
                    dateLabel = { it.toString() },
                    onScreen = {},
                    onRitual = {},
                    onTag = {},
                    onDay = {},
                    recents = listOf(RecentFile("/a.md", available = true), RecentFile("/b.md", available = true)),
                    activePath = state.third,
                    onRecent = {},
                    onRemoveRecent = {},
                    today = LocalDate.of(2026, 12, 15),
                    datesPath = state.second,
                )
            }
        }
        waitFor { countTag(month(2026, 11)) > 0 }

        // The switch: the recents follow the new path at once, the index is still the old file's.
        rule.runOnUiThread { state = Triple(oldFile, "/a.md", "/b.md") }
        rule.waitForIdle()
        // The index of the new file arrives.
        rule.runOnUiThread { state = Triple(newFile, "/b.md", "/b.md") }

        waitFor { countTag(month(2026, 12)) > 0 }
        assertEquals("November is not kept from the old file", 0, countTag(month(2026, 11)))
    }

    @Test
    fun withNoDayShownTheCalendarOpensOnTheNewestMonthEvenWhenItIsInTheFuture() {
        val groups = listOf(
            MonthGroup(java.time.YearMonth.of(2027, 1), listOf(LocalDate.of(2027, 1, 1))),
            MonthGroup(java.time.YearMonth.of(2026, 11), listOf(november)),
        )
        composeCalendarPane(Screen.Home, groups)

        rule.onNodeWithTag(month(2027, 1)).assertTextEquals("Enero 2027")
        rule.onNodeWithTag(NAV_DAY_TAG_PREFIX + LocalDate.of(2027, 1, 1)).assertHasClickAction()
    }

    @Test
    fun theShownDayHasTheSelectionAndOtherHighlightedDaysDoNot() {
        launch(calendarJournal)
        rule.runOnUiThread { viewModel.navigate(Screen.Day(d1)) }
        waitFor { viewModel.screen.value == Screen.Day(d1) }
        revealCalendar()

        rule.onNodeWithTag(NAV_DAY_TAG_PREFIX + d1).assertIsSelected()
        rule.onNodeWithTag(NAV_DAY_TAG_PREFIX + today).assertIsNotSelected()
    }

    @Test
    @Config(qualifiers = INNER_PORTRAIT)
    fun inPortraitTheSevenColumnsFitThePaneAndTheArrowsAre48Dp() {
        // 6 December 2026 is a Sunday: its cell is the last column.
        launch(listOf("# 2026", "", dayHeading(d1), "- [ ] a", "", dayHeading(LocalDate.of(2026, 12, 6)), "- [ ] domingo"))
        revealCalendar()

        val nav = bounds(NAV_PANE_TAG)
        for (weekday in listOf("Lun", "Mar", "Mie", "Jue", "Vie", "Sab", "Dom")) {
            val label = rule.onNodeWithText(weekday).fetchSemanticsNode().boundsInRoot
            assertTrue("$weekday is inside the pane", label.left >= nav.left && label.right <= nav.right)
        }
        val sunday = bounds(NAV_DAY_TAG_PREFIX + LocalDate.of(2026, 12, 6))
        val tuesday = bounds(NAV_DAY_TAG_PREFIX + d1)
        assertTrue("the last column is inside the pane", sunday.right <= nav.right && tuesday.left >= nav.left)
        assertEquals("the cells are square (ADR-208, Q5)", sunday.width, sunday.height, 1f)
        // The floating sidebar is 8 dp inside the pane on each side, and its list pads 8 dp on each side: about 29 dp (UI-SPEC).
        assertEquals("a cell is a seventh of the sidebar less its padding", (dp(nav.width) - 16f - 16f) / 7f, dp(sunday.width), 1f)
        val sidebar = bounds(NAV_SIDEBAR_TAG)
        assertTrue("the last column is inside the sidebar", sunday.right <= sidebar.right && tuesday.left >= sidebar.left)
        rule.onNodeWithContentDescription("Mes anterior").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        rule.onNodeWithContentDescription("Mes siguiente").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun anOpenSheetMakesTheCalendarDaysInertAndTappingOneDoesNothing() {
        launch(calendarJournal)
        revealCalendar()
        val day = placeOf(NAV_DAY_TAG_PREFIX + d1)
        rule.onNodeWithContentDescription("Agregar").performClick()
        waitFor { countTag(COMPOSER_TEXT_TAG) > 0 }
        val before = file.readBytes()

        assertHidden(NAV_DAY_TAG_PREFIX + d1)
        tapAt(day)
        rule.waitForIdle()

        assertEquals("a calendar tap under a sheet changes nothing", Screen.Home, viewModel.screen.value)
        assertArrayEquals(before, file.readBytes())
    }

    // ---- The pill on the Pantallas rows (spec 17 §3.1, §3.3, §3.5; R-2, P-6, P-14, P-16; NAV-13, NAV-04, NAV-10) ------

    /** The six "Pantallas" rows in their order (spec 17 §3.3): the five lists and the ritual. */
    private val pantallasRows = listOf("PENDIENTES", "TERMINADAS", "MIGRADAS", "CANCELADAS", "NOTAS", "RITUAL")

    private fun pantallasRow(name: String) = rule.onNodeWithTag(NAV_SCREEN_TAG_PREFIX + name)

    /** The semantics of the one item that holds the six rows and draws the pill. */
    private fun pantallasItem() = rule.onNodeWithTag(NAV_SCREEN_ROWS_TAG).fetchSemanticsNode().config

    /**
     * The slot the pill is on, as the rows item reports it (the target, not the animated value); null with no section, which
     * the tests pair with [reportedPillVisible] false, so a missing report never passes for "no pill".
     */
    private fun reportedPillSlot(): Int? = pantallasItem().getOrNull(PillSlot)

    private fun reportedPillVisible(): Boolean? = pantallasItem().getOrNull(PillVisible)

    private fun assertOnlySelected(selected: String?) {
        for (name in pantallasRows) {
            if (name == selected) pantallasRow(name).assertIsSelected() else pantallasRow(name).assertIsNotSelected()
        }
    }

    private fun show(screen: Screen) {
        rule.runOnUiThread { viewModel.navigate(screen) }
        waitFor { viewModel.screen.value == screen }
    }

    @Test
    fun thePillIsOnTheShownSectionsRowAndFollowsANavigation() {
        launch()

        assertEquals(0, reportedPillSlot())
        assertEquals(true, reportedPillVisible())
        assertOnlySelected("PENDIENTES")

        show(Screen.Entries(ListScreen.CANCELADAS))

        assertEquals(3, reportedPillSlot())
        assertEquals(true, reportedPillVisible())
        assertOnlySelected("CANCELADAS")
    }

    @Test
    fun noPantallasRowHasTheAccentMarkerWhileTheActiveRecentFileKeepsIt() {
        launch(withSecondFile = true)
        val pantallasMarkers = rule.onAllNodes(
            hasTestTag(SELECTION_MARKER_TAG) and hasAnyAncestor(hasTestTagPrefix(NAV_SCREEN_TAG_PREFIX)),
            useUnmergedTree = true,
        ).fetchSemanticsNodes().size
        assertEquals("the pill replaces the marker on the Pantallas rows (spec 17 §3.1)", 0, pantallasMarkers)

        reveal(NAV_RECENT_TAG_PREFIX + file.absolutePath)
        val recentMarkers = rule.onAllNodes(
            hasTestTag(SELECTION_MARKER_TAG) and hasAnyAncestor(hasTestTag(NAV_RECENT_TAG_PREFIX + file.absolutePath)),
            useUnmergedTree = true,
        ).fetchSemanticsNodes().size
        assertEquals("the active recent file keeps its marker (ADR-203)", 1, recentMarkers)
        val otherMarkers = rule.onAllNodes(
            hasTestTag(SELECTION_MARKER_TAG) and hasAnyAncestor(hasTestTag(NAV_RECENT_TAG_PREFIX + second.absolutePath)),
            useUnmergedTree = true,
        ).fetchSemanticsNodes().size
        assertEquals("only the selected marker is tagged", 0, otherMarkers)
    }

    @Test
    fun withADayOrTheSettingsThereIsNoPillAndNoSelectedRowAndTheRitualRowCarriesIt() {
        launch()

        show(Screen.Day(d1))
        assertEquals(null, reportedPillSlot())
        assertEquals(false, reportedPillVisible())
        assertOnlySelected(null)

        show(Screen.Settings)
        assertEquals(null, reportedPillSlot())
        assertEquals(false, reportedPillVisible())
        assertOnlySelected(null)

        pantallasRow("RITUAL").performClick()
        waitFor { viewModel.screen.value == Screen.Ritual }
        assertEquals(5, reportedPillSlot())
        assertEquals(true, reportedPillVisible())
        assertOnlySelected("RITUAL")
    }

    @Test
    @Config(qualifiers = INNER_PORTRAIT)
    fun thePantallasRowsKeepTheirOrderWrapAreAtLeast48DpAndTheirTextStartsTwelveDpIn() {
        launch(ritualDone = true)

        val tops = pantallasRows.map { top(NAV_SCREEN_TAG_PREFIX + it) }
        assertEquals("Pendientes, Terminadas, Migradas, Canceladas, Notas, Ritual", tops.sorted(), tops)
        for (name in pantallasRows) pantallasRow(name).assertHeightIsAtLeast(48.dp)

        val row = bounds(NAV_SCREEN_TAG_PREFIX + "RITUAL")
        val nameNode = rule.onNodeWithText("Ritual de migración", useUnmergedTree = true).fetchSemanticsNode()
        val markNode = rule.onNodeWithText("✓ hecho hoy", useUnmergedTree = true).fetchSemanticsNode()
        for (node in listOf(nameNode, markNode)) {
            val input = layoutInputOf(node)
            assertEquals("the text is never cut", Int.MAX_VALUE, input.maxLines)
            assertTrue("the text wraps", input.softWrap && input.overflow != androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
        assertTrue("both texts are inside the row", nameNode.boundsInRoot.left >= row.left && markNode.boundsInRoot.right <= row.right)
        // No marker slot any more: the text starts space.md inside the row (UI-SPEC "Pantallas rows and the pill").
        val pendientes = bounds(NAV_SCREEN_TAG_PREFIX + "PENDIENTES")
        val pendientesText = rule.onNode(
            hasText("Pendientes") and hasAnyAncestor(hasTestTag(NAV_SCREEN_TAG_PREFIX + "PENDIENTES")),
            useUnmergedTree = true,
        ).fetchSemanticsNode().boundsInRoot
        assertEquals(12f, dp(pendientesText.left - pendientes.left), 1f)
    }

    @Test
    fun aTapOnAPantallasRowNavigatesAndWritesNothing() {
        launch()
        val before = file.readBytes()

        pantallasRow("TERMINADAS").performClick()
        waitFor { viewModel.screen.value == Screen.Entries(ListScreen.TERMINADAS) }
        pantallasRow("NOTAS").performClick()
        waitFor { viewModel.screen.value == Screen.Entries(ListScreen.NOTAS) }

        assertEquals(4, reportedPillSlot())
        assertOnlySelected("NOTAS")
        assertArrayEquals("navigation never writes (T-05.1-01)", before, file.readBytes())
    }
}
