package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.window.layout.WindowMetricsCalculator
import dev.tonatiuham.dotmark.core.dates.SpanishDates
import dev.tonatiuham.dotmark.data.AndroidPermissionChecker
import dev.tonatiuham.dotmark.data.InstrumentedFiles
import dev.tonatiuham.dotmark.data.NioFileOps
import dev.tonatiuham.dotmark.data.PreferencesStore
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.ui.layout.CONTENT_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_DAY_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.NAV_SCREEN_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.NAV_TAG_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.layout.rememberPaneLayout
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDate

/**
 * The inner screen end to end on the unfolded Z Fold (plan 05-09): the real window classified by Jetpack WindowManager
 * (assumptions A1 and A2 on hardware), the left panel and the content pane over the real repository on shared storage.
 * It covers the pane decision, a panel tap on a screen, the day view with its circle, a tag chip filter and the mirrored
 * layout of "Modo zurdo".
 *
 * Every test works inside its own `dotmark-instrumented-<UUID>` directory and deletes it afterwards (T-03-26, T-05-21); it
 * never touches the user's journal. Failures print counts and line numbers only, never journal text (T-05-22).
 */
@RunWith(AndroidJUnit4::class)
class InnerScreenInstrumentedTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var dir: Path
    private lateinit var file: Path
    private lateinit var preferences: PreferencesStore
    private lateinit var viewModel: AppViewModel

    /** The pane layout [rememberPaneLayout] returned inside the composition of [launch]. */
    private var seenLayout by mutableStateOf<PaneLayout?>(null)

    private val day1 = LocalDate.of(2026, 12, 1)
    private val day2 = LocalDate.of(2026, 12, 2)
    private val today = day2.plusDays(1)

    private val journal = listOf(
        "# 2026",
        "",
        SpanishDates.formatDayHeading(day1),
        "- [ ] \$TRABAJO: informe",
        "- nota del dia",
        "",
        SpanishDates.formatDayHeading(day2),
        "- [ ] \$CASA: limpiar",
    )

    @Before
    fun setUp() {
        dir = InstrumentedFiles.newDir()
        file = dir.resolve("bujo.md")
        Files.write(file, bytesOf(journal))
    }

    @After
    fun tearDown() {
        scope.cancel()
        InstrumentedFiles.deleteDir(dir)
    }

    private fun bytesOf(lines: List<String>): ByteArray = lines.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)

    /** Opens the app on the file of [setUp], with a clock that says the day after the file's last heading. */
    private fun launch(leftHanded: Boolean = false) {
        preferences = InstrumentedFiles.preferences(scope)
        runBlocking { preferences.setLeftHanded(leftHanded) }
        val repository = InstrumentedFiles.repository(scope, prefs = preferences)
        runBlocking { repository.setActiveFile(file.toString()) }
        val container = AppContainer(repository, preferences, AndroidPermissionChecker(), Clock { today })
        viewModel = AppViewModel(container)
        rule.setContent {
            DotmarkTheme {
                seenLayout = rememberPaneLayout()
                AppRoot(viewModel)
            }
        }
        waitFor { countTag(SHELL_TITLE_TAG) > 0 && viewModel.settings.value.leftHanded == leftHanded }
    }

    private fun count(text: String): Int = rule.onAllNodesWithText(text).fetchSemanticsNodes().size

    private fun countTag(tag: String): Int = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    private fun described(description: String): Int =
        rule.onAllNodesWithContentDescription(description).fetchSemanticsNodes().size

    /**
     * Polls [condition] in real time, letting the UI settle between polls. File writes run on another thread, so a poll
     * loop that counts the test clock could give up before the write finishes.
     */
    private fun waitFor(timeoutMillis: Long = 10_000, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMillis
        rule.waitForIdle()
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "condition not met after $timeoutMillis ms" }
            Thread.sleep(25)
            rule.waitForIdle()
        }
    }

    private fun currentBytes(): ByteArray = Files.readAllBytes(file)

    private fun linesOf(bytes: ByteArray): List<String> = String(bytes, Charsets.UTF_8).removeSuffix("\n").split("\n")

    /** The panel is a lazy column: scrolls to the row with [tag] before a test reads or taps it. */
    private fun reveal(tag: String) {
        rule.onNode(hasScrollAction() and hasAnyAncestor(hasTestTag(NAV_PANE_TAG))).performScrollToNode(hasTestTag(tag))
        waitFor { countTag(tag) > 0 }
    }

    @Test
    fun theUnfoldedWindowIsClassifiedAsTwoPanesAndShowsTheLeftPanel() {
        launch()

        val metrics = WindowMetricsCalculator.getOrCreate().computeCurrentWindowMetrics(rule.activity)
        assertTrue("window width is at least 600 dp: ${metrics.widthDp}", metrics.widthDp >= 600f)
        assertTrue("window height is at least 600 dp: ${metrics.heightDp}", metrics.heightDp >= 600f)
        assertEquals("the unfolded window is two panes", PaneLayout.TWO, seenLayout)
        assertEquals("the left panel is on screen", 1, countTag(NAV_PANE_TAG))
        rule.onNodeWithTag(NAV_PANE_TAG).assertExists()
    }

    @Test
    fun aPanelTapShowsTerminadasAndWritesNothing() {
        launch()
        val original = currentBytes()

        reveal(NAV_SCREEN_TAG_PREFIX + ListScreen.TERMINADAS.name)
        rule.onNodeWithTag(NAV_SCREEN_TAG_PREFIX + ListScreen.TERMINADAS.name).performClick()

        waitFor { viewModel.screen.value == Screen.Entries(ListScreen.TERMINADAS) }
        rule.onNodeWithTag(SHELL_TITLE_TAG).assertTextEquals("Terminadas")
        assertArrayEquals("a panel tap never writes", original, currentBytes())
    }

    @Test
    fun aDayFromFechasAndTheCircleOfItsFirstTaskCompleteOnlyThatLine() {
        launch()
        val original = currentBytes()

        reveal(NAV_DAY_TAG_PREFIX + day1)
        rule.onNodeWithTag(NAV_DAY_TAG_PREFIX + day1).performClick()
        waitFor { viewModel.screen.value == Screen.Day(day1) && viewModel.content.value != null }
        waitFor { described("Marcar como hecha") > 0 }
        assertEquals("only the pending task of the day has a circle", 1, described("Marcar como hecha"))
        assertArrayEquals("opening the day never writes", original, currentBytes())

        rule.onAllNodesWithContentDescription("Marcar como hecha")[0].performClick()
        waitFor { !currentBytes().contentEquals(original) }

        val before = linesOf(original)
        val after = linesOf(currentBytes())
        assertEquals("the line count does not change", before.size, after.size)
        val changed = before.indices.filter { before[it] != after[it] }
        assertEquals("exactly one line changed", 1, changed.size)
        assertEquals("the changed line is the first task of the day", 3, changed.single())
        assertTrue("the changed line is now [x]", after[changed.single()].startsWith("- [x] "))
        assertEquals("no temp file is left next to the file", listOf("bujo.md"), NioFileOps().list(dir))
    }

    @Test
    fun aTagChipFiltersPendientesToThatTagAndWritesNothing() {
        launch()
        waitFor { count("informe") > 0 && count("limpiar") > 0 }
        val original = currentBytes()

        reveal(NAV_TAG_TAG_PREFIX + "TRABAJO")
        rule.onNodeWithTag(NAV_TAG_TAG_PREFIX + "TRABAJO").performClick()

        waitFor { count("limpiar") == 0 }
        assertEquals("the TRABAJO entry stays", 1, count("informe"))
        assertEquals("the CASA entry is hidden", 0, count("limpiar"))
        assertArrayEquals("a tag tap never writes", original, currentBytes())
    }

    @Test
    fun modoZurdoPutsTheContentPaneAtTheLeftEdgeAndThePanelAtTheEnd() {
        launch(leftHanded = true)

        val root = rule.onRoot().fetchSemanticsNode().boundsInRoot
        val content = rule.onNodeWithTag(CONTENT_PANE_TAG).fetchSemanticsNode().boundsInRoot
        val nav = rule.onNodeWithTag(NAV_PANE_TAG).fetchSemanticsNode().boundsInRoot
        assertEquals("the content pane starts at x 0", 0f, content.left, 1f)
        assertTrue("the panel is at the end of the window", nav.left >= content.right - 1f)
        assertEquals("the panel reaches the right edge", root.right, nav.right, 1f)
    }
}
