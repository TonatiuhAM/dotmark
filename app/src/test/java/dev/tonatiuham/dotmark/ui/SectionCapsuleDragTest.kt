package dev.tonatiuham.dotmark.ui

import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.data.ByteDiff
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.settings.ThemeMode
import dev.tonatiuham.dotmark.ui.layout.NAV_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.nav.ActiveIcon
import dev.tonatiuham.dotmark.ui.nav.NavForm
import dev.tonatiuham.dotmark.ui.nav.PillSlot
import dev.tonatiuham.dotmark.ui.nav.PillVisible
import dev.tonatiuham.dotmark.ui.nav.SECTION_CAPSULE_TAG
import dev.tonatiuham.dotmark.ui.nav.SectionCapsule
import dev.tonatiuham.dotmark.ui.nav.SectionIndicatorState
import dev.tonatiuham.dotmark.ui.nav.rememberSectionIndicatorState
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
import java.io.File
import java.time.LocalDate

/** The capsule's segment and slot, in dp (spec 17 §3.2, D14). */
private const val SEGMENT_DP = 52f

/**
 * The capsule drag of D1 (spec 17 §3.2 "cambiar de sección arrastrando sobre la cápsula", §4.3, §4.5, §6; UI-SPEC "The
 * capsule: tap and drag", P-12, P-13; RESEARCH Pattern 2, Pitfalls 4 and 5, assumption A1; NAV-05, NAV-06).
 *
 * Component cases compose the capsule alone with a test-held indicator whose `onSection` shows the chosen section, as the
 * app does: the pill follows a vertical drag one to one between the first and the fourth segment, the icon nearest the
 * pill is drawn active, the section changes only at release on the nearest segment, a release over "Más" calls `onMore`
 * and the pill goes back to the shown section, a release on the shown section re-settles the pill, the segment under the
 * finger loses its press scale once the drag starts, and the "gota" stretch follows the drag speed but never with reduce
 * motion.
 *
 * App cases compose AppRoot on one pane over a real file (threats T-05.1-01, T-05.1-19): a drag to Notas shows Notas after
 * release with the list slide, the list does not scroll under the drag and the file is not written; a release over "Más"
 * opens the "Más" surface and keeps the shown screen; row swipes still migrate and cancel after a capsule drag; and a fold
 * mid-drag (the window changes without recreation) cancels the drag with no section change and no write.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SectionCapsuleDragTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    // ---- Component: the capsule alone ----

    private var screen: Screen by mutableStateOf(Screen.Entries(ListScreen.PENDIENTES))
    private lateinit var indicator: SectionIndicatorState
    private val sections = mutableListOf<ListScreen>()
    private var mores = 0
    private var reduceMotion = false

    private fun launchCapsule(start: Screen = Screen.Entries(ListScreen.PENDIENTES), reduce: Boolean = false) {
        screen = start
        reduceMotion = reduce
        rule.setContent {
            CompositionLocalProvider(LocalReduceMotion provides reduce) {
                DotmarkTheme(themeMode = ThemeMode.DARK) {
                    indicator = rememberSectionIndicatorState(screen, NavForm.ONE_PANE)
                    Box(Modifier.fillMaxSize()) {
                        SectionCapsule(
                            shown = screen,
                            indicator = indicator,
                            onSection = {
                                sections += it
                                screen = Screen.Entries(it)
                            },
                            onMore = { mores++ },
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
    }

    private fun dp(value: Float): Float = with(rule.density) { value.dp.toPx() }

    private val inCapsule = hasAnyAncestor(hasTestTag(SECTION_CAPSULE_TAG))

    private val names = listOf("Pendientes", "Notas", "Terminadas", "Más")

    private fun segment(name: String): SemanticsNodeInteraction = rule.onNode(hasContentDescription(name) and inCapsule)

    private fun activeIcon(name: String): Boolean? = segment(name).fetchSemanticsNode().config.getOrNull(ActiveIcon)

    private fun position(): Float = indicator.position.value

    private fun stretch(): Float = indicator.stretch(SEGMENT_DP, reduceMotion)

    /**
     * Finger down on [from], then a move just past the touch slop so the drag starts at the pill's place; the finger stays
     * down. From here a move of one segment moves the pill by one slot.
     */
    private fun startDrag(from: String) {
        segment(from).performTouchInput {
            down(center)
            moveBy(Offset(0f, viewConfiguration.touchSlop + 1f))
        }
    }

    /** Moves the held finger by [segments] capsule segments (down is positive) in [steps] moves. */
    private fun moveHeld(segments: Float, steps: Int = 8) {
        val step = dp(SEGMENT_DP) * segments / steps
        segment("Pendientes").performTouchInput { repeat(steps) { moveBy(Offset(0f, step)) } }
    }

    private fun releaseHeld() {
        segment("Pendientes").performTouchInput { up() }
    }

    /**
     * Runs [count] frames on the paused clock: the capsule samples the drag speed once per frame, and a sampling that was
     * paused by a still finger takes a frame to resume before it samples.
     */
    private fun frames(count: Int) = repeat(count) { rule.mainClock.advanceTimeByFrame() }

    @Test
    fun theDragMovesThePillWithTheFingerLightsTheNearestIconAndChangesNothingBeforeRelease() {
        launchCapsule()
        startDrag("Pendientes")
        moveHeld(1.6f)
        rule.waitForIdle()
        assertEquals("the pill follows the finger one to one", 1.6f, position(), 0.1f)
        assertTrue("the indicator is dragging", indicator.dragging)
        assertTrue("no section change before release", sections.isEmpty())
        assertEquals("no Más before release", 0, mores)
        assertEquals(
            "the icon of the segment nearest the pill, Terminadas, is the one drawn active",
            listOf(false, false, true, false),
            names.map { activeIcon(it) },
        )
        assertTrue("TalkBack still reads Pendientes as the selected tab", segment("Pendientes").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Selected) == true)
    }

    @Test
    fun releasingNearTerminadasChangesTheSectionOnceAndThePillSettlesOnIt() {
        launchCapsule()
        startDrag("Pendientes")
        moveHeld(1.6f)
        rule.waitForIdle()
        releaseHeld()
        rule.waitForIdle()
        assertEquals("one section change, to Terminadas", listOf(ListScreen.TERMINADAS), sections)
        assertEquals("no Más", 0, mores)
        assertFalse("the drag is over", indicator.dragging)
        assertEquals("the pill settled on Terminadas", 2f, position(), 1e-3f)
        assertEquals("Terminadas is drawn active", listOf(false, false, true, false), names.map { activeIcon(it) })
    }

    @Test
    fun aDragPastTheLastSegmentClampsAndReleasingOverMasOpensItAndThePillGoesBack() {
        launchCapsule()
        startDrag("Pendientes")
        moveHeld(5f)
        rule.waitForIdle()
        assertEquals("the pill is clamped on the centre of the fourth segment", 3f, position(), 1e-3f)
        assertEquals("Más is the nearest, so its segment is lit", true, activeIcon("Más"))
        releaseHeld()
        rule.waitForIdle()
        assertEquals("releasing over Más opens it once", 1, mores)
        assertTrue("and changes no section", sections.isEmpty())
        assertEquals("the pill went back to the shown section, Pendientes", 0f, position(), 1e-3f)
        assertEquals("Pendientes is drawn active again", listOf(true, false, false, false), names.map { activeIcon(it) })
    }

    @Test
    fun aDragAboveTheFirstSegmentClampsOnItsCentre() {
        launchCapsule(start = Screen.Entries(ListScreen.TERMINADAS))
        segment("Terminadas").performTouchInput {
            down(center)
            moveBy(Offset(0f, -(viewConfiguration.touchSlop + 1f)))
        }
        moveHeld(-4f)
        rule.waitForIdle()
        assertEquals("the pill is clamped on the centre of the first segment", 0f, position(), 1e-3f)
        releaseHeld()
        rule.waitForIdle()
        assertEquals("released on Pendientes", listOf(ListScreen.PENDIENTES), sections)
        assertEquals(0f, position(), 1e-3f)
    }

    @Test
    fun releasingOnTheShownSectionCallsNothingAndThePillReSettlesOnIt() {
        launchCapsule(start = Screen.Entries(ListScreen.NOTAS))
        startDrag("Notas")
        moveHeld(0.35f)
        rule.waitForIdle()
        assertTrue("the pill left its slot", position() > 1.2f)
        releaseHeld()
        rule.waitForIdle()
        assertTrue("no section change", sections.isEmpty())
        assertEquals("no Más", 0, mores)
        assertEquals("the pill is back on Notas, not stuck between slots", 1f, position(), 1e-3f)
    }

    @Test
    fun theSegmentUnderTheFingerLosesItsPressScaleOnceTheDragStarts() {
        launchCapsule()
        segment("Notas").performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(1_000)
        rule.waitForIdle()
        assertEquals("held still, the segment is pressed to 0.92", dp(SEGMENT_DP) * 0.92f, segment("Notas").fetchSemanticsNode().boundsInRoot.width, 0.5f)
        segment("Notas").performTouchInput { moveBy(Offset(0f, viewConfiguration.touchSlop + 1f)) }
        moveHeld(0.5f)
        rule.mainClock.advanceTimeBy(1_000)
        rule.waitForIdle()
        assertTrue("the drag took over", indicator.dragging)
        assertEquals("past the touch slop the segment is back at 1.0", dp(SEGMENT_DP), segment("Notas").fetchSemanticsNode().boundsInRoot.width, 0.5f)
        releaseHeld()
        rule.waitForIdle()
    }

    @Test
    fun everySegmentStaysATappableTabSoTheDragIsNeverTheOnlyWay() {
        launchCapsule()
        val isTab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
        assertEquals("four Role.Tab segments", 4, rule.onAllNodes(isTab and inCapsule).fetchSemanticsNodes().size)
        names.forEach { name ->
            assertTrue("$name has a click action", segment(name).fetchSemanticsNode().config.contains(SemanticsActions.OnClick))
        }
    }

    @Test
    fun withoutReduceMotionAFastDragStretchesThePillAndItIsBackToShapeAfterSettling() {
        launchCapsule()
        rule.mainClock.autoAdvance = false
        startDrag("Pendientes")
        rule.waitForIdle()
        rule.mainClock.advanceTimeByFrame()
        rule.mainClock.advanceTimeByFrame()
        moveHeld(0.8f, steps = 2)
        rule.waitForIdle()
        frames(2)
        assertTrue("a fast drag has a speed: ${indicator.dragSpeedDpPerS}", indicator.dragSpeedDpPerS > 300f)
        assertTrue("a fast drag stretches the pill, at most 1.4 (P-13): ${stretch()}", stretch() > 1f && stretch() <= 1.4f + 1e-4f)
        releaseHeld()
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals("settled, the pill is back to its shape", 1f, stretch(), 1e-4f)
    }

    @Test
    fun withReduceMotionThePillNeverStretchesDuringTheDrag() {
        launchCapsule(reduce = true)
        rule.mainClock.autoAdvance = false
        startDrag("Pendientes")
        rule.waitForIdle()
        rule.mainClock.advanceTimeByFrame()
        rule.mainClock.advanceTimeByFrame()
        repeat(4) {
            moveHeld(0.4f, steps = 2)
            rule.waitForIdle()
            frames(2)
            assertTrue("the drag is fast enough to stretch without reduce motion: ${indicator.dragSpeedDpPerS}", indicator.dragSpeedDpPerS > 150f)
            assertEquals("with reduce motion the pill never stretches", 1f, stretch(), 1e-4f)
        }
        releaseHeld()
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals(1f, stretch(), 1e-4f)
    }

    // ---- App: AppRoot on one pane over a real file ----

    private lateinit var file: File
    private lateinit var container: AppContainer
    private lateinit var viewModel: AppViewModel
    private var layout by mutableStateOf(PaneLayout.ONE)

    /** The window width the composition sees; 0 keeps the test window's. Changing it is a window change without recreation. */
    private var configWidthDp by mutableIntStateOf(0)

    private fun launchApp(rows: Int = 3, startLayout: PaneLayout = PaneLayout.ONE, startWidthDp: Int = 0) {
        layout = startLayout
        configWidthDp = startWidthDp
        val lines = listOf("# 2026", "", dayHeading(LocalDate.of(2026, 12, 1))) + (1..rows).map { "- [ ] tarea $it" }
        file = folder.newFile("bujo.md")
        file.writeBytes(lines.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8))
        val preferences = InMemoryPreferencesStore()
        val repository = testRepository(prefs = preferences, watcher = FakeFileWatcher(), debounceMillis = 50)
        runBlocking { repository.setActiveFile(file.absolutePath) }
        container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { LocalDate.of(2026, 12, 2) })
        viewModel = AppViewModel(container)
        rule.setContent {
            val base = LocalConfiguration.current
            val width = configWidthDp
            val config = remember(base, width) { Configuration(base).apply { if (width > 0) screenWidthDp = width } }
            CompositionLocalProvider(LocalConfiguration provides config) { AppRoot(viewModel, paneLayout = layout) }
        }
        waitFor { rule.onAllNodesWithTag(SHELL_TITLE_TAG).fetchSemanticsNodes().isNotEmpty() }
    }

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

    private fun titles(): List<String> = rule.onAllNodesWithTag(SHELL_TITLE_TAG).fetchSemanticsNodes()
        .map { node -> node.config[SemanticsProperties.Text].joinToString("") { it.text } }

    private fun titleTop(text: String): Float =
        rule.onNode(hasTestTag(SHELL_TITLE_TAG) and hasText(text)).fetchSemanticsNode().boundsInRoot.top

    private fun rowTop(text: String): Float = rule.onNodeWithText(text).fetchSemanticsNode().boundsInRoot.top

    private fun capsuleCount(): Int = rule.onAllNodesWithTag(SECTION_CAPSULE_TAG).fetchSemanticsNodes().size

    /** Lifts the held finger wherever it is (the node it went down on may have left the composition). */
    private fun liftHeld() {
        rule.onRoot().performTouchInput { up() }
    }

    /** Swipes the row [text] by [fraction] of the list width, from a point left of the floating controls' column. */
    private fun swipeRow(text: String, fraction: Float) {
        val y = rule.onNodeWithText(text).fetchSemanticsNode().boundsInRoot.center.y
        val list = rule.onNodeWithTag(SHELL_LIST_TAG)
        val width = list.fetchSemanticsNode().size.width.toFloat()
        list.performTouchInput {
            val startX = if (fraction > 0f) width * 0.2f else width * 0.7f
            swipe(start = Offset(startX, y), end = Offset(startX + width * fraction, y), durationMillis = 300)
        }
        rule.waitForIdle()
    }

    private fun fileLines(): List<String> = file.readText().removeSuffix("\n").split("\n")

    @Test
    fun draggingFromPendientesToNotasShowsNotasAfterReleaseWithTheSlideAndNoScrollOrWrite() {
        launchApp(rows = 30)
        val before = file.readBytes()
        val rest = titleTop("Pendientes")
        val firstRow = rowTop("tarea 1")
        startDrag("Pendientes")
        moveHeld(1f)
        rule.waitForIdle()
        assertEquals("nothing changes before release", Screen.Entries(ListScreen.PENDIENTES), viewModel.screen.value)
        assertEquals("the list did not scroll under the drag", firstRow, rowTop("tarea 1"), 0.5f)
        assertEquals("the controls did not hide: the list did not scroll", 1, capsuleCount())

        rule.mainClock.autoAdvance = false
        releaseHeld()
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(100)
        assertEquals("Notas is shown after the release", Screen.Entries(ListScreen.NOTAS), viewModel.screen.value)
        assertEquals("both lists are on screen mid-slide", 2, titles().size)
        assertTrue("Notas, further down the capsule, enters from below", titleTop("Notas") > rest + 1f)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals(listOf("Notas"), titles())
        assertEquals("the pill is on Notas", 1, rule.onNodeWithTag(SECTION_CAPSULE_TAG).fetchSemanticsNode().config.getOrNull(PillSlot))
        Thread.sleep(200)
        assertArrayEquals("the drag wrote nothing", before, file.readBytes())
        assertEquals("nothing to undo", 0, container.undoStack.size)
    }

    @Test
    fun draggingToMasAndReleasingOpensTheMoreSurfaceAndKeepsTheShownScreen() {
        launchApp()
        val before = file.readBytes()
        startDrag("Pendientes")
        moveHeld(3f)
        rule.waitForIdle()
        assertFalse("the Más surface is not open before release", viewModel.menuOpen.value)
        releaseHeld()
        rule.waitForIdle()
        assertTrue("releasing over Más opens the Más surface", viewModel.menuOpen.value)
        assertEquals("the shown screen is unchanged until a row is chosen", Screen.Entries(ListScreen.PENDIENTES), viewModel.screen.value)
        assertEquals("the pill stays on Pendientes", 0, rule.onNodeWithTag(SECTION_CAPSULE_TAG).fetchSemanticsNode().config.getOrNull(PillSlot))
        Thread.sleep(200)
        assertArrayEquals("nothing was written", before, file.readBytes())
    }

    @Test
    fun afterACapsuleDragARightSwipeStillMigratesARow() {
        launchApp()
        startDrag("Pendientes")
        moveHeld(0.3f)
        releaseHeld()
        rule.waitForIdle()
        assertEquals(Screen.Entries(ListScreen.PENDIENTES), viewModel.screen.value)
        val before = file.readBytes()
        swipeRow("tarea 2", 0.6f)
        waitFor { !file.readBytes().contentEquals(before) }
        val lines = fileLines()
        assertTrue("the swiped row is migrated", "- [>] tarea 2" in lines)
        assertTrue("its copy is pending under tomorrow", dayHeading(LocalDate.of(2026, 12, 3)) in lines)
        assertTrue("its neighbours are untouched", "- [ ] tarea 1" in lines && "- [ ] tarea 3" in lines)
        assertEquals("the capsule drag did not change the section", Screen.Entries(ListScreen.PENDIENTES), viewModel.screen.value)
    }

    @Test
    fun afterACapsuleDragALeftSwipeStillCancelsARowAndChangesOnlyItsLine() {
        launchApp()
        startDrag("Pendientes")
        moveHeld(1f)
        moveHeld(-1f)
        releaseHeld()
        rule.waitForIdle()
        assertEquals(Screen.Entries(ListScreen.PENDIENTES), viewModel.screen.value)
        val before = file.readBytes()
        swipeRow("tarea 2", -0.6f)
        waitFor { !file.readBytes().contentEquals(before) }
        val diff = ByteDiff.diff(before, file.readBytes())
        assertEquals("one line removed", 1, diff.removed.size)
        assertEquals("one line added", 1, diff.added.size)
        assertEquals("- [ ] tarea 2", ByteDiff.lines(before)[diff.removed.single()].trimEnd('\n'))
        assertEquals("- [-] tarea 2", ByteDiff.lines(file.readBytes())[diff.added.single()].trimEnd('\n'))
    }

    @Test
    @Config(qualifiers = "w933dp-h704dp")
    fun aFoldMidDragCancelsTheDragWithNoSectionChangeAndNoWrite() {
        // One pane as on the folded phone; the unfold changes the layout and the configuration width without recreation.
        launchApp(startLayout = PaneLayout.ONE, startWidthDp = 411)
        val before = file.readBytes()
        startDrag("Pendientes")
        moveHeld(1.6f)
        rule.waitForIdle()
        rule.runOnUiThread {
            layout = PaneLayout.TWO
            configWidthDp = 0
        }
        rule.waitForIdle()
        assertEquals("two panes: the capsule is gone", 0, capsuleCount())
        assertEquals(1, rule.onAllNodesWithTag(NAV_PANE_TAG).fetchSemanticsNodes().size)
        liftHeld()
        rule.waitForIdle()
        assertEquals("the drag was cancelled: the section is unchanged", Screen.Entries(ListScreen.PENDIENTES), viewModel.screen.value)
        assertFalse("and no Más surface opened", viewModel.menuOpen.value)

        rule.runOnUiThread {
            layout = PaneLayout.ONE
            configWidthDp = 411
        }
        rule.waitForIdle()
        val capsule = rule.onNodeWithTag(SECTION_CAPSULE_TAG).fetchSemanticsNode().config
        assertEquals("back on one pane the pill is on Pendientes", 0, capsule.getOrNull(PillSlot))
        assertEquals(true, capsule.getOrNull(PillVisible))
        assertTrue("Pendientes is the selected tab", segment("Pendientes").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Selected) == true)
        assertEquals("Pendientes is drawn active", true, activeIcon("Pendientes"))
        Thread.sleep(200)
        assertArrayEquals("the interrupted drag wrote nothing", before, file.readBytes())
        assertEquals("nothing to undo", 0, container.undoStack.size)
    }
}
