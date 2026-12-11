package dev.tonatiuham.dotmark.ui.morph

import android.provider.Settings
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedDispatcher
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.data.hasStarted
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.ui.AppRoot
import dev.tonatiuham.dotmark.ui.AppViewModel
import dev.tonatiuham.dotmark.ui.assertNotReachedByTalkBack
import dev.tonatiuham.dotmark.ui.reachedByTalkBack
import dev.tonatiuham.dotmark.ui.components.TAG_PILL_TAG
import dev.tonatiuham.dotmark.ui.glass.GlassBackend
import dev.tonatiuham.dotmark.ui.glass.GlassParams
import dev.tonatiuham.dotmark.ui.glass.GlassSource
import dev.tonatiuham.dotmark.ui.glass.LocalGlassBackend
import dev.tonatiuham.dotmark.ui.layout.CONTENT_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.sheets.DELETE_CONFIRM_TAG
import dev.tonatiuham.dotmark.ui.sheets.EDIT_SAVE_TAG
import dev.tonatiuham.dotmark.ui.sheets.EDIT_TEXT_TAG
import dev.tonatiuham.dotmark.ui.sheets.FIX_ALL_CONFIRM_TAG
import dev.tonatiuham.dotmark.ui.sheets.FIX_HOIST
import dev.tonatiuham.dotmark.ui.sheets.FORMAT_FIX_ALL_TAG
import dev.tonatiuham.dotmark.ui.sheets.FORMAT_LIST_TAG
import dev.tonatiuham.dotmark.ui.sheets.SHEET_SCRIM_TAG
import java.io.File
import java.time.LocalDate
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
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
import org.robolectric.annotation.GraphicsMode

private const val OUTER_SCREEN = "w411dp-h891dp"
private const val INNER_SCREEN = "w933dp-h704dp"

/** The spoken titles of the edit panel and of the confirmation of a delete, and the button that opens the second. */
private const val EDIT = "Guardar cambios"
private const val DELETE = "Borrar"
private const val LEAVE = "Dejar como está"

/** The spoken title of the list of problems, the button of its banner and the one of each problem. */
private const val PROBLEMS = "Problemas de formato"
private const val REVIEW = "Revisar"
private const val FIX = "Corregir"

/** The spoken titles, and the buttons, of the two confirmations of a correction. */
private const val FIX_HEADING = "Corregir encabezado"
private const val FIX_ALL = "Corregir todo"

/**
 * One surface over another (spec 18 §3.6, MORPH-15): the confirmation of a delete over the edit panel, and what corrects the
 * format over the list of problems, in the real app over a real file. The one on top comes out of its origin in the one below and goes back to it; the one below does not move,
 * is dimmed and answers to nothing.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = OUTER_SCREEN)
class MorphStackTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 2)
    private val heading = listOf("# 2026", "", dayHeading(today))
    private lateinit var file: File
    private lateinit var original: String
    private lateinit var viewModel: AppViewModel
    private var layout by mutableStateOf(PaneLayout.ONE)

    /** How many times the keyboard was told to go. */
    private var hides = 0

    private val keyboard = object : SoftwareKeyboardController {
        override fun show() = Unit

        override fun hide() {
            hides++
        }
    }

    /** A panel with glass that only fills it with [fill], or that cannot be seen. */
    private class PlainGlass(private val fill: Color?) : GlassBackend {
        @Composable
        override fun rememberSource(): GlassSource = remember { GlassSource() }

        override fun Modifier.glassSource(source: GlassSource): Modifier = this

        override fun Modifier.glassSurface(source: GlassSource, params: GlassParams): Modifier =
            if (fill == null) this else clip(params.shape).background(fill)
    }

    private val journal = arrayOf("- [ ] uno", "- [ ] \$CASA: dos", "\t- [ ] hija", "- [ ] \$OFICINA: tres", "- [ ] cuatro")

    private fun launch(vararg lines: String = journal, panes: PaneLayout = PaneLayout.ONE, glass: GlassBackend? = null, restoration: StateRestorationTester? = null) {
        original = (heading + lines).joinToString("\n", postfix = "\n")
        file = folder.newFile("bujo.md").also { it.writeText(original) }
        layout = panes
        val preferences = InMemoryPreferencesStore()
        val watcher = FakeFileWatcher()
        val repository = testRepository(prefs = preferences, watcher = watcher, debounceMillis = 50)
        runBlocking { repository.setActiveFile(file.absolutePath) }
        viewModel = AppViewModel(AppContainer(repository, preferences, PermissionChecker { true }, Clock { today }))
        val app = @Composable {
            CompositionLocalProvider(
                LocalGlassBackend provides (glass ?: LocalGlassBackend.current),
                LocalSoftwareKeyboardController provides keyboard,
            ) { AppRoot(viewModel, paneLayout = layout) }
        }
        if (restoration == null) rule.setContent(app) else restoration.setContent(app)
        waitFor { rule.onAllNodesWithTag(SHELL_TITLE_TAG).fetchSemanticsNodes().size == 1 && isSettled() && viewModel.recentDone.value != null && repository.hasStarted(watcher) }
    }

    /** Polls [condition] in real time: the file and the projections are read on other threads. */
    private fun waitFor(condition: () -> Boolean) {
        val end = System.currentTimeMillis() + 10_000
        rule.waitForIdle()
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "condition not met" }
            Thread.sleep(10)
            rule.waitForIdle()
        }
    }

    /** Whether nothing is being written and what the list shows was read from the file as it is. */
    private fun isSettled(): Boolean {
        val loaded = viewModel.repositoryState.value as? RepositoryState.Loaded
        return !viewModel.busy.value && loaded != null && viewModel.current.value?.model === loaded.model
    }

    /** What is on the screen in one frame. */
    private class Frame(val panel: Rect?, val confirmation: Rect?)

    private fun frame() = Frame(rule.surfaceBounds(EDIT), rule.surfaceBounds(DELETE))

    private fun flight(change: () -> Unit): List<Frame> = rule.eachFrame(change = change, read = ::frame)

    /** One frame of the paused clock, once the other threads have nothing left to do. */
    private fun oneFrame() {
        waitFor(::isSettled)
        rule.mainClock.advanceTimeByFrame()
        rule.waitForIdle()
    }

    /** As [rule]'s `eachFrame`, for a [change] that writes the file. */
    private fun <T> writing(change: () -> Unit, read: () -> T): List<T> {
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        change()
        val seen = List(60) {
            oneFrame()
            read()
        }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        return seen
    }

    private fun tagged(tag: String): Rect = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private val inTheList = hasAnyAncestor(hasTestTag(SHELL_LIST_TAG))

    private fun row(text: String) = rule.onAllNodes(inTheList and hasClickAction() and hasText(text)).onFirst()

    private fun rows(text: String): Int = rule.onAllNodes(inTheList and hasClickAction() and hasText(text)).fetchSemanticsNodes().size

    /** "Borrar" of the edit panel. The one of the confirmation is told by its tag. */
    private val deleteButton = hasText(DELETE) and hasClickAction() and !hasTestTag(DELETE_CONFIRM_TAG)

    private fun button(): Rect = rule.onNode(deleteButton).fetchSemanticsNode().boundsInRoot

    /** Opens the edit panel of the row that says [text], and says where it is. */
    private fun openPanel(text: String = "dos"): Rect {
        row(text).performClick()
        rule.waitForIdle()
        return checkNotNull(rule.surfaceBounds(EDIT))
    }

    /** "Borrar" of the panel; says where the confirmation is. */
    private fun ask(): Rect {
        rule.onNode(deleteButton).performClick()
        rule.waitForIdle()
        return checkNotNull(rule.surfaceBounds(DELETE))
    }

    private fun tapAt(point: Offset) = rule.onRoot().performTouchInput { click(point) }

    private fun tapScrim() {
        rule.onAllNodesWithTag(SHEET_SCRIM_TAG).onLast().performTouchInput { click(topCenter) }
    }

    private fun tapConfirm() {
        rule.onNodeWithTag(DELETE_CONFIRM_TAG).performClick()
    }

    private fun back(event: OnBackPressedDispatcher.() -> Unit = { onBackPressed() }) =
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.event() }

    private fun assertNothingWritten() = assertEquals("nothing is written", original, file.readText())

    private fun assertPanelStays(panel: Rect, frames: List<Frame>) {
        frames.forEachIndexed { i, frame -> assertBounds("the panel in frame $i", panel, checkNotNull(frame.panel), tolerance = 0.5f) }
    }

    /** What fades does not go anywhere: it is at [rest] in every one of [frames], only smaller, and then is not. */
    private fun assertFades(what: String, rest: Rect, frames: List<Rect?>) {
        val seen = frames.filterNotNull()
        seen.forEachIndexed { i, it ->
            val scale = it.width / rest.width
            assertTrue("$what in frame $i is $scale as wide", scale in (MorphTokens.FADE_SCALE - 0.01f)..1.01f)
            assertEquals("$what in frame $i: x", rest.center.x, it.center.x, 1.5f)
            assertEquals("$what in frame $i: y", rest.center.y, it.center.y, 1.5f)
        }
        assertTrue("$what ends smaller", seen.last().width < rest.width - 4f)
        assertNull("$what is gone", frames.last())
    }

    // ---- Out of its button and back ----

    private fun assertTheConfirmationIsItsButton(panes: PaneLayout) {
        launch(panes = panes)
        val panel = openPanel()
        val button = button()
        val pane = tagged(CONTENT_PANE_TAG)
        val ways = listOf<Pair<String, () -> Unit>>(
            LEAVE to { rule.onNodeWithText(LEAVE).performClick() },
            "the scrim" to ::tapScrim,
            "back" to { back() },
        )
        for ((way, leave) in ways) {
            val opening = flight { rule.onNode(deleteButton).performClick() }
            val rest = checkNotNull(rule.surfaceBounds(DELETE))
            assertBounds("the first frame is the button", button, opening.firstNotNullOf { it.confirmation })
            assertBounds("the last one is at its place", rest, checkNotNull(opening.last().confirmation))
            assertEquals("docked at the bottom", pane.bottom, rest.bottom, 1f)
            assertEquals("as wide as its pane", pane.left to pane.right, rest.left to rest.right)
            assertTrue("no higher than the panel", rest.top > panel.top)

            val closing = flight(leave)
            assertBounds("$way: the last frame is the button", button, closing.mapNotNull { it.confirmation }.last(), tolerance = 2f)
            assertNull("$way: it is gone", rule.surfaceBounds(DELETE))
            assertPanelStays(panel, opening + closing)
            assertNotNull("$way: the panel is open", viewModel.editTarget.value)
        }
        assertBounds("the button is where it was", button, button())
        assertNothingWritten()
    }

    @Test
    fun theConfirmationIsTheButtonGrownAndGoesBackToIt() = assertTheConfirmationIsItsButton(PaneLayout.ONE)

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun theConfirmationIsTheButtonGrownAndGoesBackToItOnTwoPanes() = assertTheConfirmationIsItsButton(PaneLayout.TWO)

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun thePanelIsDrawnUnderItAndDimmedInEveryFrame() {
        launch(glass = PlainGlass(Color.Green))
        val panel = openPanel()
        val bare = Offset(panel.left + 4f, panel.top + 60f)
        fun light(at: Offset): Float = Color(windowPixels(rule.activity).getPixel(at.x.toInt(), at.y.toInt())).green
        assertEquals("the panel", 1f, light(bare), 0.01f)

        val darker = rule.eachFrame(frames = 40, change = { rule.onNode(deleteButton).performClick() }) { light(bare) }
        val rest = checkNotNull(rule.surfaceBounds(DELETE))
        assertEquals("the panel is dimmed", 0.68f, darker.last(), 0.02f)
        darker.zipWithNext().forEachIndexed { i, (a, b) -> assertTrue("it is never lighter (frame $i): $darker", b <= a + 0.01f) }
        assertEquals("and the confirmation is not", 1f, light(Offset(rest.left + 4f, rest.center.y)), 0.01f)

        val lighter = rule.eachFrame(frames = 40, change = { rule.onNodeWithText(LEAVE).performClick() }) { light(bare) }
        lighter.zipWithNext().forEachIndexed { i, (a, b) -> assertTrue("it is never darker (frame $i): $lighter", b >= a - 0.01f) }
        assertEquals("the panel again", 1f, lighter.last(), 0.01f)
    }

    /** Its red can be seen through glass that draws nothing, unless it is not there. */
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theButtonIsNotDrawnWhileTheConfirmationIsOpen() {
        launch(glass = PlainGlass(null))
        openPanel()
        val place = button()
        fun reds(): Int {
            val pixels = windowPixels(rule.activity)
            var found = 0
            for (y in place.top.toInt() until place.bottom.toInt()) for (x in place.left.toInt() until place.right.toInt()) {
                val color = Color(pixels.getPixel(x, y))
                if (color.red - color.green > 0.04f) found++
            }
            return found
        }
        val before = reds()
        assertTrue("the button is drawn", before > 50)

        ask()
        assertEquals("its place is empty", 0, reds())
        rule.onNodeWithText(LEAVE).performClick()
        rule.waitForIdle()
        assertEquals("it is drawn again", before, reds())
    }

    // ---- Back ----

    private fun at(progress: Float) = BackEventCompat(0f, 400f, progress, BackEventCompat.EDGE_LEFT)

    /** A gesture that gets as far as [progress]. */
    private fun drag(progress: Float): Frame {
        back { dispatchOnBackStarted(at(0f)) }
        rule.waitForIdle()
        back { dispatchOnBackProgressed(at(progress)) }
        rule.waitForIdle()
        return frame()
    }

    @Test
    fun theBackGestureMovesOnlyTheOneOnTopAndClosesItFirst() {
        launch()
        val panel = openPanel()
        val button = button()
        val rest = ask()

        val dragged = drag(0.8f)
        val held = checkNotNull(dragged.confirmation)
        assertTrue("it follows the finger: $held", held.width < rest.width - 4f)
        assertPanelStays(panel, listOf(dragged))
        val returning = flight { back { dispatchOnBackCancelled() } }
        assertBounds("let go early it stays", rest, checkNotNull(rule.surfaceBounds(DELETE)))
        assertPanelStays(panel, returning)
        assertNotNull(viewModel.deleteConfirm.value)

        drag(0.8f)
        val closing = flight { back() }
        assertBounds("let go late it closes", button, closing.mapNotNull { it.confirmation }.last(), tolerance = 2f)
        assertPanelStays(panel, closing)
        assertNull(viewModel.deleteConfirm.value)
        assertNotNull("the panel is open", viewModel.editTarget.value)

        val dragging = drag(0.8f)
        assertTrue("the next one moves the panel", checkNotNull(dragging.panel).width < panel.width - 4f)
        back()
        rule.waitForIdle()
        assertNull("and closes it", viewModel.editTarget.value)
        assertNothingWritten()
    }

    // ---- Only the one on top answers ----

    /**
     * What TalkBack reaches, read from the nodes Compose gives it: an ancestor with `hideFromAccessibility` does not hide a node
     * (review WR-01).
     */
    private val reached = rule.reachedByTalkBack()

    /** TalkBack reaches nothing that [matcher] matches, nor anything inside it. */
    private fun assertHidden(matcher: SemanticsMatcher) = rule.assertNotReachedByTalkBack(matcher or hasAnyAncestor(matcher))

    /** With the fonts of the phone: how wide the buttons are matters. */
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun onlyTheOneOnTopAnswersToTouch() {
        launch()
        val panel = openPanel()
        val title = tagged(EDIT_TEXT_TAG).center
        val pill = rule.onAllNodesWithTag(TAG_PILL_TAG, useUnmergedTree = true).onLast().fetchSemanticsNode().boundsInRoot.center
        val save = tagged(EDIT_SAVE_TAG)

        for ((what, place) in listOf("the title" to title, "a pill" to pill, "the panel itself" to Offset(panel.left + 4f, panel.top + 60f))) {
            val rest = ask()
            assertFalse("$what can be seen", rest.contains(place))
            tapAt(place)
            rule.waitForIdle()
            assertNull("a tap on $what closes the confirmation", viewModel.deleteConfirm.value)
            assertNotNull("and not the panel", viewModel.editTarget.value)
        }
        // "Guardar cambios" is under the confirmation, which keeps its taps.
        val rest = ask()
        val covered = Offset(save.left + 6f, save.center.y)
        assertTrue("it is under it", rest.contains(covered) && !tagged(DELETE_CONFIRM_TAG).contains(covered))
        tapAt(covered)
        rule.waitForIdle()
        assertNotNull("the panel is open", viewModel.editTarget.value)
        rule.runOnUiThread { viewModel.onCancelDelete() }
        rule.waitForIdle()

        rule.onNodeWithTag(EDIT_TEXT_TAG).assertTextContains("dos")
        rule.onNodeWithTag(EDIT_SAVE_TAG).performClick()
        waitFor { viewModel.editTarget.value == null && isSettled() }
        assertNothingWritten()
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun onlyTheOneOnTopIsThereForTalkBack() {
        launch()
        openPanel()
        fun assertPanelIsHidden(isHidden: Boolean) {
            if (isHidden) {
                for (tag in listOf(EDIT_TEXT_TAG, EDIT_SAVE_TAG)) assertHidden(hasTestTag(tag))
                assertHidden(deleteButton)
                rule.onAllNodesWithTag(SHEET_SCRIM_TAG).onFirst().assert(!reached)
            } else {
                for (tag in listOf(EDIT_TEXT_TAG, EDIT_SAVE_TAG)) rule.onNodeWithTag(tag).assert(reached)
                rule.onNode(deleteButton).assert(reached)
                rule.onAllNodesWithTag(SHEET_SCRIM_TAG).onFirst().assert(reached)
            }
        }
        assertPanelIsHidden(false)

        ask()
        assertPanelIsHidden(true)
        rule.onNodeWithTag(DELETE_CONFIRM_TAG).assert(reached)
        rule.onAllNodesWithTag(SHEET_SCRIM_TAG).onLast().assert(reached)

        rule.onNodeWithText(LEAVE).performClick()
        rule.waitForIdle()
        assertPanelIsHidden(false)
    }

    // ---- The two close at once ----

    @Test
    fun confirmedBothFadeAndThenTheRowLeaves() {
        launch()
        val panel = openPanel("tres")
        val rest = ask()

        class Seen(val frame: Frame, val rows: Int)
        val frames = writing(::tapConfirm) { Seen(frame(), rows("tres")) }

        assertFades("the confirmation", rest, frames.map { it.frame.confirmation })
        assertFades("the panel", panel, frames.map { it.frame.panel })
        frames.filter { it.frame.panel != null }.forEach { assertEquals("the row waits for the panel", 1, it.rows) }
        waitFor { rows("tres") == 0 }
        assertEquals("only it is gone", original.replace("- [ ] \$OFICINA: tres\n", ""), file.readText())
        assertEquals(1, rule.onAllNodesWithText("Deshacer").fetchSemanticsNodes().size)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun ofADiscardedDeleteOnlyThePanelMorphsAndTheConfirmationFadesOverIt() {
        launch(glass = PlainGlass(Color.Green))
        val panel = openPanel()
        val rest = ask()
        val outside = original.replace("\t- [ ] hija\n", "\t- [ ] hija\n\t- [ ] otra hija\n")
        file.writeText(outside)
        val edge = Offset(panel.left + 4f, rest.top - 12f)

        class Seen(val frame: Frame, val light: Float)
        val frames = writing(::tapConfirm) {
            Seen(frame(), Color(windowPixels(rule.activity).getPixel(edge.x.toInt(), edge.y.toInt())).green)
        }

        assertFades("the confirmation", rest, frames.map { it.frame.confirmation })
        val last = frames.mapNotNull { it.frame.panel }.last()
        val card = row("dos").fetchSemanticsNode().boundsInRoot
        assertTrue("the panel goes to its card: $last around $card", last.height < panel.height / 3f && last.inflate(3f).contains(card.center))
        // The panel that flies does not jump over the scrim of the confirmation, which goes little by little.
        val light = frames.filter { it.frame.panel?.contains(edge) == true }.map { it.light }
        light.zipWithNext().forEachIndexed { i, (a, b) -> assertTrue("a jump of light in frame $i: $light", b - a < 0.2f) }
        assertEquals("nothing is deleted", outside, file.readText())
        waitFor { rule.onAllNodesWithText("Ver qué pasó").fetchSemanticsNodes().isNotEmpty() }
    }

    // ---- Nothing is written twice ----

    @Test
    fun aSecondQuickTapOnBorrarDeletesNothing() {
        launch("- [ ] igual", "- [ ] igual", "- [ ] uno")
        openPanel("igual")
        val place = button().center
        for (frames in listOf(0, 1, 2, 4, 8, 16, 60)) {
            rule.mainClock.autoAdvance = false
            tapAt(place)
            repeat(frames) { oneFrame() }
            tapAt(place)
            rule.mainClock.autoAdvance = true
            waitFor(::isSettled)
            assertNothingWritten()
            assertNotNull("after $frames frames the panel is open", viewModel.editTarget.value)
            rule.runOnUiThread { viewModel.onCancelDelete() }
            rule.waitForIdle()
        }
    }

    @Test
    fun twoQuickTapsOnTheConfirmationDeleteOneEntry() {
        launch("- [ ] igual", "- [ ] igual", "- [ ] uno")
        openPanel("igual")
        ask()
        val place = tagged(DELETE_CONFIRM_TAG).center
        rule.mainClock.autoAdvance = false
        tapAt(place)
        tapAt(place)
        repeat(3) { oneFrame() }
        tapAt(place)
        rule.mainClock.autoAdvance = true
        waitFor { isSettled() && rule.surfaceBounds(EDIT) == null }

        assertEquals(original.replaceFirst("- [ ] igual\n", ""), file.readText())
        assertEquals(1, rule.onAllNodesWithText("Deshacer").fetchSemanticsNodes().size)
        assertNull("nothing opens again", viewModel.editTarget.value)
        assertNull(viewModel.deleteConfirm.value)
    }

    @Test
    fun aConfirmationThatClosesDeletesNothingAndCanBeOpenedAgain() {
        launch()
        openPanel()
        val rest = ask()
        val confirm = tagged(DELETE_CONFIRM_TAG).center
        rule.mainClock.autoAdvance = false
        tapScrim()
        repeat(6) { oneFrame() }
        assertTrue("it is closing", checkNotNull(rule.surfaceBounds(DELETE)).width < rest.width)
        val inside = checkNotNull(rule.surfaceBounds(DELETE))
        tapAt(if (inside.contains(confirm)) confirm else inside.center)
        oneFrame()
        assertNothingWritten()
        assertTrue("that tap did nothing to it", (rule.surfaceBounds(DELETE)?.width ?: 0f) <= inside.width)

        tapScrim()
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertBounds("a tap beside it opens it again", rest, checkNotNull(rule.surfaceBounds(DELETE)))
        rule.onNodeWithText("¿Borrar esta tarea?").assertExists()
        assertNothingWritten()

        tapConfirm()
        waitFor { isSettled() && rule.surfaceBounds(EDIT) == null }
        assertEquals("and it works", original.replace("- [ ] \$CASA: dos\n\t- [ ] hija\n", ""), file.readText())
    }

    // ---- The keyboard, a fold and reduce motion ----

    @Test
    fun withTheKeyboardUpItIsWholeOverItAndLeavesItThere() {
        launch()
        openPanel()
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextReplacement("dos y medio")
        val height = 300
        rule.runOnUiThread {
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, height))
                .setVisible(WindowInsetsCompat.Type.ime(), true)
                .build()
            ViewCompat.dispatchApplyWindowInsets(rule.activity.window.decorView, insets)
        }
        rule.waitForIdle()
        val panel = checkNotNull(rule.surfaceBounds(EDIT))
        val top = tagged(CONTENT_PANE_TAG).bottom - height
        assertEquals("the panel is on the keyboard", top, panel.bottom, 1f)
        hides = 0

        val opening = flight { rule.onNode(deleteButton).performClick() }
        val rest = checkNotNull(rule.surfaceBounds(DELETE))
        assertEquals("the confirmation is on the keyboard", top, rest.bottom, 1f)
        assertTrue("and whole: $rest", rest.top > 0f && rest.contains(tagged(DELETE_CONFIRM_TAG).center))
        val closing = flight { rule.onNodeWithText(LEAVE).performClick() }

        assertPanelStays(panel, opening + closing)
        assertEquals("the keyboard is the panel's, and stays with it", 0, hides)
        rule.onNodeWithTag(EDIT_TEXT_TAG).assertTextContains("dos y medio")
        tapScrim()
        rule.waitForIdle()
        assertEquals("and goes with it", 1, hides)
        assertNothingWritten()
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun aFoldWithBothOpenLeavesBothOpenAndInOrder() {
        val restoration = StateRestorationTester(rule)
        launch(restoration = restoration)
        openPanel()
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextReplacement("dos y medio")
        ask()

        layout = PaneLayout.TWO
        restoration.emulateSavedInstanceStateRestore()
        rule.waitForIdle()
        val panel = checkNotNull(rule.surfaceBounds(EDIT)) { "the panel is not open" }
        val rest = checkNotNull(rule.surfaceBounds(DELETE)) { "the confirmation is not open" }
        val pane = tagged(CONTENT_PANE_TAG)
        for (it in listOf(panel, rest)) assertEquals("at rest in its pane", listOf(pane.left, pane.right, pane.bottom), listOf(it.left, it.right, it.bottom))
        val frames = flight { }
        assertPanelStays(panel, frames)
        frames.forEach { assertBounds("it does not move", rest, checkNotNull(it.confirmation)) }

        val closing = flight { back() }
        assertBounds("the one on top goes first, to its button", button(), closing.mapNotNull { it.confirmation }.last(), tolerance = 2f)
        assertPanelStays(panel, closing)
        rule.onNodeWithTag(EDIT_TEXT_TAG).assertTextContains("dos y medio")
        back()
        rule.waitForIdle()
        assertNull(viewModel.editTarget.value)
        assertNothingWritten()
    }

    @Test
    fun withReduceMotionBothAreTheShortFade() {
        Settings.Global.putFloat(rule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        launch()
        val panel = openPanel("tres")
        val opening = flight { rule.onNode(deleteButton).performClick() }
        val rest = checkNotNull(rule.surfaceBounds(DELETE))
        val closing = flight { rule.onNodeWithText(LEAVE).performClick() }
        assertPanelStays(panel, opening + closing)
        (opening + closing).mapNotNull { it.confirmation }.forEach { assertBounds("it does not move", rest, it, tolerance = 0.5f) }
        val fade = MotionTokens.FADE_REDUCED_MS / FRAME_MS
        val frames = closing.count { it.confirmation != null }
        assertTrue("$frames frames", frames in fade..fade + 4)

        ask()
        val confirmed = writing(::tapConfirm, ::frame)
        for ((what, at, seen) in listOf(Triple("the confirmation", rest, confirmed.map { it.confirmation }), Triple("the panel", panel, confirmed.map { it.panel }))) {
            seen.filterNotNull().forEach { assertBounds("$what does not move", at, it, tolerance = 0.5f) }
            assertNull("$what is gone", seen.last())
        }
    }

    // ---- The list of problems ----

    /** Three entries and a heading with a problem. */
    private val broken = arrayOf("- [ ] uno", "  - [ ] torcida", "- [ ] dos", "  - [ ] doblada", "  - [ ] ladeada", "## 1.dic.mar", "- [ ] tres")

    private fun clickable(text: String) = rule.onNode(hasText(text) and hasClickAction())

    private fun problems(): Rect? = rule.surfaceBounds(PROBLEMS)

    /** "Revisar"; says where the list of problems is. */
    private fun openProblems(): Rect {
        waitFor { rule.onAllNodesWithText(REVIEW).fetchSemanticsNodes().isNotEmpty() }
        clickable(REVIEW).performClick()
        rule.waitForIdle()
        return checkNotNull(problems())
    }

    /** "Corregir" of the problem whose line says [line]. */
    private fun fixOf(line: String): SemanticsNodeInteraction {
        val inProblems = hasAnyAncestor(hasTestTag(FORMAT_LIST_TAG))
        val row = rule.onNode(hasText(line, substring = true) and inProblems).fetchSemanticsNode().boundsInRoot
        val buttons = rule.onAllNodes(hasText(FIX) and inProblems)
        val index = buttons.fetchSemanticsNodes().indexOfFirst { it.boundsInRoot.center.y in row.top..row.bottom }
        check(index >= 0) { "no $FIX for $line" }
        return buttons[index]
    }

    private fun withInsets(type: Int, insets: Insets) {
        rule.runOnUiThread {
            val all = WindowInsetsCompat.Builder().setInsets(type, insets).setVisible(type, true).build()
            ViewCompat.dispatchApplyWindowInsets(rule.activity.window.decorView, all)
        }
        rule.waitForIdle()
    }

    private fun assertTheListIsBornFromRevisar(panes: PaneLayout) {
        launch(*broken, panes = panes)
        val bar = 40
        withInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, bar, 0, 0))
        waitFor { rule.onAllNodesWithText(REVIEW).fetchSemanticsNodes().isNotEmpty() }
        val button = clickable(REVIEW).fetchSemanticsNode().boundsInRoot
        val pane = tagged(CONTENT_PANE_TAG)
        fun around() = listOf(
            rule.onNodeWithText("Hay 4 problemas de formato").fetchSemanticsNode().boundsInRoot,
            tagged(SHELL_LIST_TAG),
            tagged(SHELL_TITLE_TAG),
        )
        val still = around()

        class Seen(val list: Rect?, val around: List<Rect>)
        fun fly(change: () -> Unit) = rule.eachFrame(change = change) { Seen(problems(), around()) }
        val ways = listOf<Pair<String, () -> Unit>>("the scrim" to ::tapScrim, "back" to { back() })
        for ((way, leave) in ways) {
            val opening = fly { clickable(REVIEW).performClick() }
            val rest = checkNotNull(problems())
            assertBounds("the first frame is the button", button, opening.firstNotNullOf { it.list })
            assertBounds("the last one is at its place", rest, checkNotNull(opening.last().list))
            assertBounds("it fills its pane below the status bar", Rect(pane.left, pane.top + bar, pane.right, pane.bottom), rest)

            val closing = fly(leave)
            assertBounds("$way: the last frame is the button", button, closing.mapNotNull { it.list }.last(), tolerance = 2f)
            assertNull("$way: it is gone", problems())
            (opening + closing).forEachIndexed { i, seen -> assertEquals("$way: nothing around moves, frame $i", still, seen.around) }
        }
        assertNothingWritten()
    }

    @Test
    fun theListOfProblemsIsBornFromRevisar() = assertTheListIsBornFromRevisar(PaneLayout.ONE)

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun theListOfProblemsIsBornFromRevisarOnTwoPanes() = assertTheListIsBornFromRevisar(PaneLayout.TWO)

    @Test
    fun withTheLastProblemFixedTheListClosesWithTheFade() {
        launch("- [ ] uno", "  - [ ] torcida")
        val rest = openProblems()
        fixOf("torcida").performClick()
        rule.waitForIdle()
        rule.onNodeWithText(FIX_HOIST).performClick()
        waitFor { isSettled() && rule.onAllNodesWithText(REVIEW).fetchSemanticsNodes().isEmpty() }
        assertBounds("the list is still there", rest, checkNotNull(problems()))

        assertFades("the list", rest, rule.eachFrame(change = { back() }) { problems() })
        assertFalse(viewModel.formatListOpen.value)
    }

    @Test
    fun aLongListOfProblemsScrollsInside() {
        launch("- [ ] uno", *Array(60) { "  - [ ] torcida $it" })
        val rest = openProblems()

        rule.onNodeWithTag(FORMAT_LIST_TAG).performTouchInput { swipeUp() }
        rule.waitForIdle()
        val first = hasText("- [ ] torcida 0", substring = true) and hasAnyAncestor(hasTestTag(FORMAT_LIST_TAG))
        assertEquals("it scrolls", 0, rule.onAllNodes(first).fetchSemanticsNodes().size)
        rule.onNodeWithTag(FORMAT_LIST_TAG).performScrollToIndex(59)
        fixOf("torcida 59").performClick()
        rule.waitForIdle()
        assertNotNull("to the last one", rule.surfaceBounds(FIX))
        assertBounds("and the list does not move", rest, checkNotNull(problems()))
    }

    // ---- The corrections, over the list ----

    /** A correction over the list: its spoken [title], the button it comes out of, the one that writes, and what it writes. */
    private inner class Fix(val title: String, val opener: () -> SemanticsNodeInteraction, val confirm: () -> SemanticsNodeInteraction, val write: (String) -> String) {
        fun bounds(): Rect? = rule.surfaceBounds(title)

        fun button(): Rect = opener().fetchSemanticsNode().boundsInRoot

        /** Opens it; says where it is. */
        fun open(): Rect {
            opener().performClick()
            rule.waitForIdle()
            return checkNotNull(bounds()) { "$title is not open" }
        }
    }

    private fun fixes() = listOf(
        // The third of the problems: none of the buttons over it is taken for its own.
        Fix(FIX, { fixOf("ladeada") }, { clickable(FIX_HOIST) }) { it.replace("  - [ ] ladeada", "- [ ] ladeada") },
        Fix(FIX_HEADING, { fixOf("## 1.dic.mar") }, { clickable(FIX_HEADING) }) { it.replace("## 1.dic.mar", "## 01.Dic.Mar") },
        Fix(FIX_ALL, { rule.onNodeWithTag(FORMAT_FIX_ALL_TAG) }, { rule.onNodeWithTag(FIX_ALL_CONFIRM_TAG) }) {
            it.replace("  - [ ]", "\t- [ ]").replace("## 1.dic.mar", "## 01.Dic.Mar")
        },
    )

    /** What is on the screen in one frame: the list of problems and what is over it. */
    private class Over(val list: Rect?, val fix: Rect?)

    private fun Fix.frame() = Over(problems(), bounds())

    private fun Fix.flight(change: () -> Unit): List<Over> = rule.eachFrame(change = change) { frame() }

    private fun assertListStays(list: Rect, frames: List<Over>) {
        frames.forEachIndexed { i, frame -> assertBounds("the list in frame $i", list, checkNotNull(frame.list), tolerance = 0.5f) }
    }

    /** Which of the corrections are open. */
    private fun openFixes(): List<String> = listOfNotNull(
        FIX.takeIf { viewModel.fixChoice.value != null },
        FIX_HEADING.takeIf { viewModel.headingPreview.value != null },
        FIX_ALL.takeIf { viewModel.fixAllConfirm.value != null },
    )

    private fun closeFixes() {
        rule.runOnUiThread {
            viewModel.closeFixChoice()
            viewModel.onCancelHeadingFix()
            viewModel.onCancelFixAll()
        }
        rule.waitForIdle()
    }

    private fun assertTheFixesAreTheirButtons(panes: PaneLayout) {
        launch(*broken, panes = panes)
        val list = openProblems()
        val pane = tagged(CONTENT_PANE_TAG)
        for (fix in fixes()) {
            val button = fix.button()
            val ways = listOfNotNull<Pair<String, () -> Unit>>(
                (LEAVE to { rule.onNodeWithText(LEAVE).performClick(); Unit }).takeIf { fix.title != FIX },
                "the scrim" to ::tapScrim,
                "back" to { back() },
            )
            for ((way, leave) in ways) {
                val what = "${fix.title}, $way"
                val opening = fix.flight { fix.opener().performClick() }
                val rest = checkNotNull(fix.bounds()) { "$what: it is not open" }
                assertBounds("$what: the first frame is the button", button, opening.firstNotNullOf { it.fix })
                assertBounds("$what: the last one is at its place", rest, checkNotNull(opening.last().fix))
                assertEquals("$what: docked at the bottom", pane.bottom, rest.bottom, 1f)
                assertEquals("$what: as wide as its pane", pane.left to pane.right, rest.left to rest.right)
                assertTrue("$what: lower than the list", rest.top > list.top)

                val closing = fix.flight(leave)
                assertBounds("$what: the last frame is the button", button, closing.mapNotNull { it.fix }.last(), tolerance = 2f)
                assertNull("$what: it is gone", fix.bounds())
                assertListStays(list, opening + closing)
                assertTrue("$what: the list is open", viewModel.formatListOpen.value)
            }
            assertBounds("${fix.title}: the button is where it was", button, fix.button())
        }
        assertNothingWritten()
    }

    @Test
    fun aFixIsBornFromItsButtonOverTheList() = assertTheFixesAreTheirButtons(PaneLayout.ONE)

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun aFixIsBornFromItsButtonOverTheListOnTwoPanes() = assertTheFixesAreTheirButtons(PaneLayout.TWO)

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theListIsDrawnUnderTheFixAndDimmedInEveryFrame() {
        launch(*broken, glass = PlainGlass(Color.Green))
        val list = openProblems()
        val bare = Offset(list.left + 4f, list.top + 60f)
        fun light(at: Offset): Float = Color(windowPixels(rule.activity).getPixel(at.x.toInt(), at.y.toInt())).green
        assertEquals("the list", 1f, light(bare), 0.01f)
        for (fix in fixes()) {
            val darker = rule.eachFrame(frames = 40, change = { fix.opener().performClick() }) { light(bare) }
            val rest = checkNotNull(fix.bounds())
            assertEquals("${fix.title}: the list is dimmed", 0.68f, darker.last(), 0.02f)
            darker.zipWithNext().forEachIndexed { i, (a, b) -> assertTrue("${fix.title}: never lighter (frame $i): $darker", b <= a + 0.01f) }
            assertEquals("${fix.title}: and it is not", 1f, light(Offset(rest.left + 4f, rest.center.y)), 0.01f)

            val lighter = rule.eachFrame(frames = 40, change = { back() }) { light(bare) }
            lighter.zipWithNext().forEachIndexed { i, (a, b) -> assertTrue("${fix.title}: never darker (frame $i): $lighter", b >= a - 0.01f) }
            assertEquals("${fix.title}: the list again", 1f, lighter.last(), 0.01f)
        }
    }

    @Test
    fun theBackGestureMovesOnlyTheFixAndClosesItBeforeTheList() {
        launch(*broken)
        val list = openProblems()
        for (fix in fixes()) {
            val rest = fix.open()
            drag(0.8f)
            val dragged = fix.frame()
            val held = checkNotNull(dragged.fix)
            assertTrue("${fix.title} follows the finger: $held", held.width < rest.width - 4f || held.height < rest.height - 4f)
            assertListStays(list, listOf(dragged) + fix.flight { back { dispatchOnBackCancelled() } })
            assertBounds("${fix.title}: let go early it stays", rest, checkNotNull(fix.bounds()))

            drag(0.8f)
            assertListStays(list, fix.flight { back() })
            assertNull("${fix.title}: let go late it closes", fix.bounds())
            assertEquals(emptyList<String>(), openFixes())
        }
        drag(0.8f)
        assertTrue("the next one moves the list", checkNotNull(problems()).width < list.width - 4f)
        back()
        rule.waitForIdle()
        assertNull("and closes it", problems())
        assertFalse(viewModel.formatListOpen.value)
        assertNothingWritten()
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun onlyTheFixIsThereForTalkBack() {
        launch(*broken)
        openProblems()
        val fix = fixes().first()
        rule.onNodeWithTag(FORMAT_LIST_TAG).assert(reached)
        fix.open()
        assertHidden(hasTestTag(FORMAT_LIST_TAG))
        fix.confirm().assert(reached)
        back()
        rule.waitForIdle()
        rule.onNodeWithTag(FORMAT_LIST_TAG).assert(reached)
    }

    @Test
    fun aFixThatLandsFadesAndKeepsTheList() {
        launch(*broken)
        val list = openProblems()
        var expected = original
        for (fix in fixes()) {
            val rest = fix.open()
            val frames = writing({ fix.confirm().performClick() }) { fix.frame() }

            expected = fix.write(expected)
            assertEquals("${fix.title} is written", expected, file.readText())
            assertFades(fix.title, rest, frames.map { it.fix })
            assertListStays(list, frames)
            assertEquals(emptyList<String>(), openFixes())
        }
        assertTrue("the list is open", viewModel.formatListOpen.value)
        assertEquals("with no problem left", 0, rule.onAllNodesWithText(FIX).fetchSemanticsNodes().size)
    }

    /** The list is read from the file on other threads, which are kept busy here: a button that is about to go is no origin. */
    @Test
    fun aFixThatLandsFadesAlsoWhenTheListIsLateToShowIt() {
        launch(*broken)
        val list = openProblems()
        val fix = fixes().first()
        val rest = fix.open()
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(2)
        val busy = CountDownLatch(cores)
        val free = CountDownLatch(1)
        rule.mainClock.autoAdvance = false
        try {
            repeat(cores) {
                CoroutineScope(Dispatchers.Default).launch {
                    busy.countDown()
                    free.await()
                }
            }
            assertTrue(busy.await(5, TimeUnit.SECONDS))
            fix.confirm().performClick()
            waitFor { !viewModel.busy.value && viewModel.fixChoice.value == null }
            assertEquals("the list is late", 4, viewModel.formatProblems.value?.count)
            val frames = List(60) { i ->
                if (i == 5) {
                    free.countDown()
                    waitFor { viewModel.formatProblems.value?.count == 3 }
                }
                rule.mainClock.advanceTimeByFrame()
                rule.waitForIdle()
                fix.frame()
            }
            assertFades(fix.title, rest, frames.map { it.fix })
            assertListStays(list, frames)
        } finally {
            free.countDown()
            rule.mainClock.autoAdvance = true
        }
    }

    @Test
    fun ofADiscardedFixOnlyTheListMorphsAndVerQuePasoTakesATap() {
        launch(*broken)
        for (index in fixes().indices) {
            val list = openProblems()
            val fix = fixes()[index]
            val rest = fix.open()
            val outside = file.readText().replace("ladeada", "ladeada $index").replace("## 1.dic.mar", "##  1.dic.mar".takeIf { index == 1 } ?: "## 1.dic.mar")
            file.writeText(outside)
            val frames = writing({ fix.confirm().performClick() }) { fix.frame() }

            assertFades(fix.title, rest, frames.map { it.fix })
            val button = clickable(REVIEW).fetchSemanticsNode().boundsInRoot
            assertBounds("${fix.title}: the list goes to $REVIEW", button, frames.mapNotNull { it.list }.last(), tolerance = 2f)
            assertTrue("${fix.title}: from its place", frames.mapNotNull { it.list }.any { it.width in button.width + 4f..list.width - 4f })
            assertNull("${fix.title}: the list is gone", problems())
            assertFalse(viewModel.formatListOpen.value)
            assertEquals("${fix.title} writes nothing", outside, file.readText())

            clickable("Ver qué pasó").performClick()
            rule.waitForIdle()
            assertTrue("${fix.title}: the notice takes the tap", viewModel.discardOpen.value)
            rule.runOnUiThread { viewModel.dismissDiscard() }
            rule.waitForIdle()
        }
    }

    // ---- The corrections write once, and only when they are confirmed ----

    @Test
    fun twoQuickTapsOnAFixWriteOnceAndATapOnTheScrimAfterOpensNothing() {
        launch(*broken)
        openProblems()
        var expected = original
        for (fix in fixes()) {
            fix.open()
            val place = fix.confirm().fetchSemanticsNode().boundsInRoot.center
            rule.mainClock.autoAdvance = false
            tapAt(place)
            tapAt(place)
            repeat(3) { oneFrame() }
            assertNotNull("${fix.title} is closing", fix.bounds())
            tapAt(place)
            tapScrim()
            repeat(3) { oneFrame() }
            tapScrim()
            rule.mainClock.autoAdvance = true
            waitFor(::isSettled)

            expected = fix.write(expected)
            assertEquals("${fix.title} is written once", expected, file.readText())
            assertEquals("nothing opens again", emptyList<String>(), openFixes())
            assertNull(fix.bounds())
            assertNotNull("the list is open", problems())
        }
        assertEquals("nothing can be undone (ADR-138)", 0, rule.onAllNodesWithText("Deshacer").fetchSemanticsNodes().size)
    }

    /**
     * With the fonts of the phone, and from the last row in sight: what it opens ends over it. A tap a little aside falls on
     * the panel, whose buttons do nothing until they can be seen.
     */
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun aSecondQuickTapOnWhatOpensAFixWritesNothing() {
        launch("- [ ] uno", "## 1.dic.mar", "- [ ] dos", *Array(40) { "  - [ ] torcida $it" })
        openProblems()
        val last = rule.onAllNodes(hasText(FIX) and hasAnyAncestor(hasTestTag(FORMAT_LIST_TAG))).fetchSemanticsNodes()
            .map { it.boundsInRoot }.last { it.height >= 48f }
        val openers = listOf(last, fixOf("## 1.dic.mar").fetchSemanticsNode().boundsInRoot, tagged(FORMAT_FIX_ALL_TAG))
        for (opener in openers) for (frames in listOf(0, 1, 2, 3, 4, 6, 8, 10, 14)) {
            for (aside in listOf(Offset.Zero, Offset(-40f, 0f), Offset(0f, -30f), Offset(0f, 30f), Offset(-40f, -30f))) {
                if (aside != Offset.Zero && frames > 8) continue
                rule.mainClock.autoAdvance = false
                tapAt(opener.center)
                repeat(frames) { oneFrame() }
                tapAt(opener.center + aside)
                rule.mainClock.autoAdvance = true
                waitFor(::isSettled)
                assertEquals("$opener, after $frames frames, $aside aside", original, file.readText())
                closeFixes()
                assertNotNull("the list is open", problems())
            }
        }
    }

    @Test
    fun aFixThatClosesCanBeOpenedAgainAsItWas() {
        launch(*broken)
        openProblems()
        for (fix in fixes()) {
            val rest = fix.open()
            rule.mainClock.autoAdvance = false
            tapScrim()
            repeat(6) { oneFrame() }
            val closing = checkNotNull(fix.bounds())
            assertTrue("${fix.title} is closing", closing.width < rest.width || closing.height < rest.height)
            tapScrim()
            rule.mainClock.autoAdvance = true
            rule.waitForIdle()
            assertBounds("${fix.title}: a tap beside it opens it again", rest, checkNotNull(fix.bounds()))
            assertEquals(listOf(fix.title), openFixes())
            assertNothingWritten()
            closeFixes()
        }
    }

    // ---- A fold ----

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun aFoldWithAFixOpenLeavesItAndTheListOpenAndInOrder() {
        val restoration = StateRestorationTester(rule)
        launch(*broken, restoration = restoration)
        openProblems()
        for (fix in fixes()) {
            layout = PaneLayout.ONE
            restoration.emulateSavedInstanceStateRestore()
            rule.waitForIdle()
            fix.open()

            layout = PaneLayout.TWO
            restoration.emulateSavedInstanceStateRestore()
            rule.waitForIdle()
            val list = checkNotNull(problems()) { "the list is not open" }
            val rest = checkNotNull(fix.bounds()) { "${fix.title} is not open" }
            val pane = tagged(CONTENT_PANE_TAG)
            for (it in listOf(list, rest)) assertEquals("at rest in its pane", listOf(pane.left, pane.right, pane.bottom), listOf(it.left, it.right, it.bottom))
            val frames = fix.flight { }
            assertListStays(list, frames)
            frames.forEach { assertBounds("${fix.title} does not move", rest, checkNotNull(it.fix)) }

            val closing = fix.flight { back() }
            assertBounds("${fix.title} goes first, to its button", fix.button(), closing.mapNotNull { it.fix }.last(), tolerance = 2f)
            assertListStays(list, closing)
        }
        back()
        rule.waitForIdle()
        assertNull(problems())
        assertNothingWritten()
    }
}
