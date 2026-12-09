package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.ui.layout.NAV_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_MONTH_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_RECENT_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_SECTION_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_SIDEBAR_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_SCREEN_TAG
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

/** The unfolded Fold in landscape: the navigation pane is 310.9 dp wide (ADR-195). */
private const val INNER_LANDSCAPE = "w933dp-h704dp"

/** The unfolded Fold in portrait: the navigation pane is 234.7 dp wide, the narrowest sidebar (ADR-202). */
private const val INNER_PORTRAIT = "w704dp-h933dp"

/**
 * The JVM half of gap G-05-1 (spec 17 sections 3.3 and 3.9, NAV-25): on the Fold the rail of the panel covered the "Fechas"
 * calendar, so a tap on day 1 opened the settings. The floating sidebar has nothing drawn over it, so a day cell scrolled into
 * view the way the device test reveals it (`performScrollToNode`, which leaves it at the edge of the viewport) takes the tap:
 * `performClick` injects at the node's centre through real hit testing, so a control drawn over the cell would receive it
 * instead. The pane holds exactly one scrollable (the precondition of the device test's `reveal`), no clickable node outside
 * the sidebar overlaps it, and a day tap never writes. The device run of `InnerScreenInstrumentedTest` confirms this on the Fold.
 * Real temp files; synthetic text only.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SidebarOverlapTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 8)
    private val day1 = LocalDate.of(2026, 12, 1)
    private val day4 = LocalDate.of(2026, 12, 4)
    private val day7 = LocalDate.of(2026, 12, 7)

    private lateinit var file: File
    private lateinit var viewModel: AppViewModel

    private fun bytesOf(lines: List<String>): ByteArray = lines.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)

    /** Days 1, 4 and 7 of December have entries, so their cells are highlighted and tappable; tags push Fechas down. */
    private val journal = listOf(
        "# 2026", "",
        dayHeading(day1), "- [ ] \$TRABAJO: informe", "- [ ] \$CASA: limpiar", "",
        dayHeading(day4), "- [ ] \$AMIGOS: cena", "- nota", "",
        dayHeading(day7), "- [x] \$SALUD: correr", "- [ ] suelta",
    )

    private fun launch() {
        file = folder.newFile("bujo.md")
        file.writeBytes(bytesOf(journal))
        val preferences = InMemoryPreferencesStore()
        val repository = testRepository(prefs = preferences, watcher = FakeFileWatcher(), debounceMillis = 50)
        runBlocking { repository.setActiveFile(file.absolutePath) }
        val container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { today })
        viewModel = AppViewModel(container)
        rule.setContent { AppRoot(viewModel) }
        waitFor { countTag(SHELL_TITLE_TAG) > 0 && countTag(NAV_SIDEBAR_TAG) > 0 }
    }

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

    private fun navList() = rule.onNode(hasScrollAction() and hasAnyAncestor(hasTestTag(NAV_PANE_TAG)))

    /** The panel is lazy: scrolls to the node with [tag] as the device test's `reveal` does, then waits for it. */
    private fun reveal(tag: String) {
        navList().performScrollToNode(hasTestTag(tag))
        waitFor { countTag(tag) > 0 }
    }

    private fun hasTestTagPrefix(prefix: String) =
        SemanticsMatcher("test tag starts with $prefix") { it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(prefix) == true }

    private fun sidebar(): Rect = rule.onNodeWithTag(NAV_SIDEBAR_TAG).fetchSemanticsNode().boundsInRoot

    /** No clickable node outside the sidebar's subtree has bounds over the sidebar: no rail, no "+", no menu, no bubble. */
    private fun assertNothingOverTheSidebar(where: String) {
        val sidebar = sidebar()
        val foreign = rule.onAllNodes(hasClickAction() and !hasAnyAncestor(hasTestTag(NAV_SIDEBAR_TAG)))
            .fetchSemanticsNodes()
            .filter { it.boundsInRoot.overlaps(sidebar) }
            .map { node -> "${node.config.getOrNull(SemanticsProperties.TestTag)} ${node.config.getOrNull(SemanticsProperties.ContentDescription)} ${node.boundsInRoot}" }
        assertEquals("$where: no control outside the sidebar overlaps it: $foreign", emptyList<String>(), foreign)
    }

    /** Reveals and taps days 1 and 7 of the shown month: each opens its day, never the settings, and nothing is written. */
    private fun daysOneAndSevenOpenTheirDay() {
        launch()
        val before = file.readBytes()
        for (date in listOf(day1, day7)) {
            reveal(NAV_DAY_TAG_PREFIX + date)
            assertNothingOverTheSidebar("with day ${date.dayOfMonth} revealed")
            rule.onNodeWithTag(NAV_DAY_TAG_PREFIX + date).performClick()
            waitFor { viewModel.screen.value == Screen.Day(date) }
            assertNotEquals("a day tap never opens the settings", Screen.Settings, viewModel.screen.value)
            assertEquals("the settings are not shown", 0, countTag(SETTINGS_SCREEN_TAG))
        }
        assertArrayEquals("a day tap writes nothing", before, file.readBytes())
    }

    @Test
    @Config(qualifiers = INNER_LANDSCAPE)
    fun daysOneAndSevenOfTheCalendarOpenTheirDayInLandscape() = daysOneAndSevenOpenTheirDay()

    @Test
    @Config(qualifiers = INNER_PORTRAIT)
    fun daysOneAndSevenOfTheCalendarOpenTheirDayInPortrait() = daysOneAndSevenOpenTheirDay()

    /** Exactly one node with a scroll action inside the navigation pane, at the top, at the calendar and at the end. */
    private fun theNavigationPaneHasExactlyOneScrollable() {
        launch()
        val scrollables = hasScrollAction() and hasAnyAncestor(hasTestTag(NAV_PANE_TAG))
        assertEquals("one scrollable in the pane at the top", 1, rule.onAllNodes(scrollables).fetchSemanticsNodes().size)
        reveal(NAV_DAY_TAG_PREFIX + day1)
        assertEquals("one scrollable with the calendar shown", 1, rule.onAllNodes(scrollables).fetchSemanticsNodes().size)
        reveal(NAV_SECTION_TAG_PREFIX + "Archivos recientes")
        assertEquals("one scrollable at the end", 1, rule.onAllNodes(scrollables).fetchSemanticsNodes().size)
    }

    @Test
    @Config(qualifiers = INNER_LANDSCAPE)
    fun theNavigationPaneHasExactlyOneScrollableInLandscape() = theNavigationPaneHasExactlyOneScrollable()

    @Test
    @Config(qualifiers = INNER_PORTRAIT)
    fun theNavigationPaneHasExactlyOneScrollableInPortrait() = theNavigationPaneHasExactlyOneScrollable()

    /** Nothing outside the sidebar overlaps it at the top, with the calendar revealed and at the end of the list. */
    private fun nothingOutsideTheSidebarOverlapsIt() {
        launch()
        assertNothingOverTheSidebar("at the top")
        reveal(NAV_MONTH_TAG_PREFIX + "2026-12")
        assertNothingOverTheSidebar("with the calendar's month shown")
        reveal(NAV_DAY_TAG_PREFIX + day7)
        assertNothingOverTheSidebar("with the calendar's days shown")
        reveal(NAV_RECENT_TAG_PREFIX + file.absolutePath)
        assertNothingOverTheSidebar("at the end")
    }

    @Test
    @Config(qualifiers = INNER_LANDSCAPE)
    fun nothingOutsideTheSidebarOverlapsItInLandscape() = nothingOutsideTheSidebarOverlapsIt()

    @Test
    @Config(qualifiers = INNER_PORTRAIT)
    fun nothingOutsideTheSidebarOverlapsItInPortrait() = nothingOutsideTheSidebarOverlapsIt()

    @Test
    @Config(qualifiers = INNER_PORTRAIT)
    fun tappingEveryHighlightedDayOfTheCalendarWritesNothing() {
        launch()
        val before = file.readBytes()
        reveal(NAV_DAY_TAG_PREFIX + day1)
        val days = rule.onAllNodes(hasTestTagPrefix(NAV_DAY_TAG_PREFIX)).fetchSemanticsNodes()
            .map { LocalDate.parse(it.config[SemanticsProperties.TestTag].removePrefix(NAV_DAY_TAG_PREFIX)) }
        assertEquals("the highlighted days of December", listOf(day1, day4, day7), days.sorted())
        for (date in days.sorted()) {
            reveal(NAV_DAY_TAG_PREFIX + date)
            rule.onNodeWithTag(NAV_DAY_TAG_PREFIX + date).performClick()
            waitFor { viewModel.screen.value == Screen.Day(date) }
            assertArrayEquals("tapping day ${date.dayOfMonth} writes nothing", before, file.readBytes())
        }
    }
}
