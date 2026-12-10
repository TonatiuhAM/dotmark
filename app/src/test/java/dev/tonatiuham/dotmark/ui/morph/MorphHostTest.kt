package dev.tonatiuham.dotmark.ui.morph

import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.ui.AppRoot
import dev.tonatiuham.dotmark.ui.AppViewModel
import dev.tonatiuham.dotmark.ui.layout.NAV_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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

private const val SOURCE_TAG = "morphTestSource"
private const val TARGET_TAG = "morphTestTarget"
private const val PAIR_KEY = "pair"
private const val SLOT_TAG = "morphTestSlot"
private const val CONTENT_TAG = "morphTestContent"
private const val PANEL = "Panel de prueba"
private const val UPPER = "Panel de encima"

/**
 * The morph host at the root of the app (spec 18 section 4.1): it is there once on one and on two panes with the list inside
 * it, its content reads the shared scope, and a shared pair inside it flies from its source to its destination.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MorphHostTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 2)

    private fun count(tag: String) = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    private fun assertTheListIsInsideOneHost(panes: String) {
        assertEquals("one morph host on $panes", 1, count(MORPH_HOST_TAG))
        rule.onAllNodes(hasTestTag(SHELL_LIST_TAG) and hasAnyAncestor(hasTestTag(MORPH_HOST_TAG))).assertCountEquals(1)
    }

    @Test
    @Config(qualifiers = "w933dp-h704dp")
    fun theAppIsInsideTheHostOnOneAndOnTwoPanes() {
        val lines = listOf("# 2026", "", dayHeading(today.minusDays(1)), "- [ ] tarea 1", "- [ ] tarea 2")
        val file = folder.newFile("bujo.md").also { it.writeText(lines.joinToString("\n", postfix = "\n")) }
        val preferences = InMemoryPreferencesStore()
        val repository = testRepository(prefs = preferences, watcher = FakeFileWatcher())
        runBlocking { repository.setActiveFile(file.absolutePath) }
        val viewModel = AppViewModel(AppContainer(repository, preferences, PermissionChecker { true }, Clock { today }))
        var layout by mutableStateOf(PaneLayout.ONE)
        rule.setContent { AppRoot(viewModel, paneLayout = layout) }
        rule.waitUntil(5_000) { count(SHELL_LIST_TAG) == 1 }

        assertEquals("one pane has no navigation pane", 0, count(NAV_PANE_TAG))
        assertTheListIsInsideOneHost("one pane")

        layout = PaneLayout.TWO
        rule.waitForIdle()

        assertEquals("two panes have the navigation pane", 1, count(NAV_PANE_TAG))
        assertTheListIsInsideOneHost("two panes")
        rule.onAllNodes(hasTestTag(NAV_PANE_TAG) and hasAnyAncestor(hasTestTag(MORPH_HOST_TAG))).assertCountEquals(1)
    }

    @Test
    fun theHostGivesItsContentTheSharedScope() {
        var inside: MorphHostState? = null
        var outside: MorphHostState? = null
        rule.setContent {
            outside = LocalMorphHost.current
            MorphHost { inside = LocalMorphHost.current }
        }
        rule.waitForIdle()

        assertNotNull("the content of the host reads it", inside)
        assertNull("there is no host outside it", outside)
    }

    /** A 56 dp source at the bottom end and a 320 x 200 dp destination at the top start, sharing bounds by the host's scope. */
    @Composable
    private fun SharedPair(open: Boolean) {
        val host = LocalMorphHost.current ?: return
        Box(Modifier.fillMaxSize()) {
            AnimatedVisibility(!open, Modifier.align(Alignment.BottomEnd), EnterTransition.None, ExitTransition.None) {
                Box(Modifier.pairBounds(host.sharedScope, this).testTag(SOURCE_TAG).size(56.dp))
            }
            AnimatedVisibility(open, Modifier.align(Alignment.TopStart), EnterTransition.None, ExitTransition.None) {
                Box(Modifier.pairBounds(host.sharedScope, this).testTag(TARGET_TAG).size(320.dp, 200.dp))
            }
        }
    }

    /** Remeasured to the animated bounds: scaled to them, the node's own bounds would keep the destination's proportions. */
    @Composable
    private fun Modifier.pairBounds(scope: SharedTransitionScope, visibility: AnimatedVisibilityScope): Modifier = with(scope) {
        sharedBounds(rememberSharedContentState(PAIR_KEY), visibility, resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds)
    }

    private fun bounds(tag: String): Rect = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    @Test
    fun aSharedPairInsideTheHostStartsOnItsSource() {
        var open by mutableStateOf(false)
        rule.setContent { MorphHost { SharedPair(open) } }
        rule.waitForIdle()
        assertEquals("the source is inside the host", 1, count(SOURCE_TAG))
        val source = bounds(SOURCE_TAG)

        rule.mainClock.autoAdvance = false
        rule.runOnUiThread { open = true }
        val flight = mutableListOf<Rect>()
        repeat(120) {
            rule.mainClock.advanceTimeByFrame()
            rule.onAllNodesWithTag(TARGET_TAG).fetchSemanticsNodes().firstOrNull()?.let { flight += it.boundsInRoot }
        }
        rule.mainClock.autoAdvance = true

        assertTrue("the destination is drawn while it flies", flight.size > 1)
        assertBounds("the first frame of the flight is the source", source, flight.first())
        val target = with(rule.density) { Rect(0f, 0f, 320.dp.toPx(), 200.dp.toPx()) }
        assertBounds("the last frame of the flight is the destination", target, flight.last())
        val between = flight.count { it.width > source.width + 1f && it.width < target.width - 1f }
        assertTrue("it grows from one to the other ($between frames in between)", between > 3)
    }

    /** The bounds the source's slot takes in its parent: what is around it would move with this, not with the source. */
    private fun slot(): Rect = bounds(SLOT_TAG)

    private fun window(): Rect = rule.onRoot().fetchSemanticsNode().boundsInRoot

    /** A 56 dp source at [at] and the panel it opens, 200 dp of content at the bottom, over a white screen. */
    private fun showPair(at: Alignment = Alignment.BottomEnd, open: () -> Boolean) {
        rule.setContent {
            MorphHost {
                Box(Modifier.fillMaxSize().background(Color.White)) {
                    Box(Modifier.align(at).testTag(SLOT_TAG)) {
                        Box(Modifier.morphSource(MorphKey.Plus).testTag(SOURCE_TAG).size(56.dp).background(Color.Red))
                    }
                    MorphSurface(MorphKey.Plus, open(), MorphKind.Panel, PANEL, onDismiss = {}) {
                        Box(Modifier.fillMaxWidth().height(200.dp).testTag(CONTENT_TAG))
                    }
                }
            }
        }
        rule.waitForIdle()
    }

    private fun flight(change: () -> Unit): List<Rect> =
        rule.eachFrame(change = { rule.runOnUiThread(change) }) { rule.surfaceBounds(PANEL) }.filterNotNull()

    @Test
    fun theSurfaceOpensFromItsSourceAndClosesOnIt() {
        var open by mutableStateOf(false)
        showPair { open }
        val source = bounds(SOURCE_TAG)

        val opening = flight { open = true }

        val rest = checkNotNull(rule.surfaceBounds(PANEL))
        assertBounds("the first frame of the opening is the source", source, opening.first())
        assertBounds("the opening settles on its own", rest, opening.last())
        assertEquals("the panel is docked at the bottom", window().bottom, rest.bottom, 1f)
        assertEquals("the panel has the width of the window", window().width, rest.width, 1f)
        assertTrue("the content is inside the panel", rest.contains(bounds(CONTENT_TAG).center))

        val closing = flight { open = false }

        assertBounds("the close starts on the panel", rest, closing.first())
        assertBounds("the close ends on the source", source, closing.last())
        assertNull("nothing is left after the close", rule.surfaceBounds(PANEL))
        assertBounds("the source is back in its place", source, bounds(SOURCE_TAG))
    }

    @Test
    fun theSlotOfTheSourceKeepsItsBoundsInEveryFrame() {
        var open by mutableStateOf(false)
        showPair { open }
        val slot = slot()

        val opening = rule.eachFrame(change = { rule.runOnUiThread { open = true } }) { slot() }
        assertNotNull("the panel is open", rule.surfaceBounds(PANEL))
        val frames = opening + slot() + rule.eachFrame(change = { rule.runOnUiThread { open = false } }) { slot() }

        frames.forEachIndexed { i, bounds -> assertBounds("the slot in frame $i", slot, bounds) }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theSourceIsNotDrawnWhileItsSurfaceIsOpen() {
        var open by mutableStateOf(false)
        showPair(Alignment.TopEnd) { open }
        val spot = slot().center
        val beside = Offset(spot.x - slot().width, spot.y)
        fun pixel(at: Offset): Int = windowPixels(rule.activity).getPixel(at.x.toInt(), at.y.toInt())
        assertNotEquals("the source is drawn while nothing is open", pixel(beside), pixel(spot))

        open = true
        rule.waitForIdle()
        assertEquals("the background shows where the source was", pixel(beside), pixel(spot))

        open = false
        rule.waitForIdle()
        assertNotEquals("the source is drawn again", pixel(beside), pixel(spot))
    }

    /**
     * MORPH-18 by its definition: the time from the first frame in which the surface leaves its source until the first frame
     * after which every frame is within 1 % of the travel ([settleMillis]). Neither the first crossing of the target (about
     * 265 ms) nor full rest (about 480 ms) is what is measured.
     */
    @Test
    fun theOpeningSettlesInItsRange() {
        var open by mutableStateOf(false)
        showPair { open }
        val source = bounds(SOURCE_TAG)

        val opening = flight { open = true }

        val settle = settleMillis(opening, source, checkNotNull(rule.surfaceBounds(PANEL)))
        assertTrue("the opening settles in $settle ms, not in 350 to 450", settle in 350..450)
    }

    /**
     * MORPH-18 by the same definition ([settleMillis]), neither the first crossing nor full rest: 250 to 300 ms, plus one
     * 16 ms frame, rounded up to 320.
     */
    @Test
    fun theClosingSettlesInItsRange() {
        var open by mutableStateOf(false)
        showPair { open }
        val source = bounds(SOURCE_TAG)
        open = true
        rule.waitForIdle()
        val rest = checkNotNull(rule.surfaceBounds(PANEL))

        val closing = flight { open = false }

        val settle = settleMillis(closing, rest, source)
        assertTrue("the close settles in $settle ms, not in 250 to 320", settle in 250..320)
    }

    /** What a fade is: at its final place in every frame, only scaled evenly, never smaller than the short scale. */
    private fun assertFades(flight: List<Rect>, rest: Rect) {
        flight.forEachIndexed { i, it ->
            assertEquals("the centre in frame $i: x", rest.center.x, it.center.x, 1.5f)
            assertEquals("the centre in frame $i: y", rest.center.y, it.center.y, 1.5f)
            val scale = it.width / rest.width
            assertTrue("the scale in frame $i is $scale", scale in (MorphTokens.FADE_SCALE - 0.01f)..1.01f)
            assertEquals("the scale in frame $i is even", scale, it.height / rest.height, 0.01f)
        }
    }

    private fun assertOpensAndClosesFading(show: (Boolean) -> Unit) {
        val opening = flight { show(true) }
        val rest = checkNotNull(rule.surfaceBounds(PANEL))
        assertFades(opening, rest)
        assertEquals("it opens from the short scale", MorphTokens.FADE_SCALE, opening.first().width / rest.width, 0.02f)
        assertBounds("it settles on its own", rest, opening.last())

        assertClosesFading(rest) { show(false) }
    }

    private fun assertClosesFading(rest: Rect, close: () -> Unit) {
        val closing = flight(close)
        assertFades(closing, rest)
        assertEquals("it closes to the short scale", MorphTokens.FADE_SCALE, closing.last().width / rest.width, 0.01f)
        assertNull("nothing is left after the close", rule.surfaceBounds(PANEL))
    }

    @Test
    fun withItsSourceNotComposedTheSurfaceFadesAtItsPlace() {
        var open by mutableStateOf(false)
        rule.setContent {
            MorphHost {
                MorphSurface(MorphKey.Plus, open, MorphKind.Panel, PANEL, onDismiss = {}) {
                    Box(Modifier.fillMaxWidth().height(200.dp))
                }
            }
        }
        assertOpensAndClosesFading { open = it }
    }

    @Test
    fun withItsSourceOutsideTheWindowTheSurfaceFadesAtItsPlace() {
        var open by mutableStateOf(false)
        rule.setContent {
            MorphHost {
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.offset(y = 2_000.dp).morphSource(MorphKey.Plus).size(56.dp))
                    MorphSurface(MorphKey.Plus, open, MorphKind.Panel, PANEL, onDismiss = {}) {
                        Box(Modifier.fillMaxWidth().height(200.dp))
                    }
                }
            }
        }
        assertOpensAndClosesFading { open = it }
    }

    @Test
    fun aSourceThatGoesAwayWhileOpenGivesTheFadeOnClosing() {
        var open by mutableStateOf(false)
        var present by mutableStateOf(true)
        rule.setContent {
            MorphHost {
                Box(Modifier.fillMaxSize()) {
                    if (present) Box(Modifier.align(Alignment.BottomEnd).morphSource(MorphKey.Plus).testTag(SOURCE_TAG).size(56.dp))
                    MorphSurface(MorphKey.Plus, open, MorphKind.Panel, PANEL, onDismiss = {}) {
                        Box(Modifier.fillMaxWidth().height(200.dp))
                    }
                }
            }
        }
        val source = bounds(SOURCE_TAG)
        assertBounds("it opens from its source", source, flight { open = true }.first())
        val rest = checkNotNull(rule.surfaceBounds(PANEL))

        present = false
        rule.waitForIdle()
        assertBounds("it stays where it was", rest, checkNotNull(rule.surfaceBounds(PANEL)))

        assertClosesFading(rest) { open = false }
    }

    /** Two scales at once would be seen as a jump: a flight is the shared bounds or the fade, never both. */
    @Test
    fun aFlightIsTheSharedBoundsOrTheFadeNeverBoth() {
        var open by mutableStateOf(false)
        var away by mutableStateOf(true)
        lateinit var host: MorphHostState
        rule.setContent {
            MorphHost {
                host = checkNotNull(LocalMorphHost.current)
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.align(Alignment.BottomEnd).offset(y = if (away) 2_000.dp else 0.dp)) {
                        Box(Modifier.morphSource(MorphKey.Plus).testTag(SOURCE_TAG).size(56.dp))
                    }
                    MorphSurface(MorphKey.Plus, open, MorphKind.Panel, PANEL, onDismiss = {}) {
                        Box(Modifier.fillMaxWidth().height(200.dp))
                    }
                }
            }
        }
        fun sharing(change: () -> Unit) =
            rule.eachFrame(change = { rule.runOnUiThread(change) }) {
                // Reading the surface lays the frame out, and only a laid out one shares its bounds.
                rule.surfaceBounds(PANEL)
                host.sharedScope.isTransitionActive
            }

        val fadeIn = sharing { open = true }
        val fadeOut = sharing { open = false }
        assertFalse("shared bounds in a fade", (fadeIn + fadeOut).any { it })

        away = false
        rule.waitForIdle()
        val source = bounds(SOURCE_TAG)
        assertBounds("the morph starts on the source itself, with no scale of its own", source, flight { open = true }.first())
        assertTrue("shared bounds in a morph", sharing { open = false }.any { it })
    }

    @Test
    fun ofTwoSurfacesThatCloseAtOnceOnlyTheLowestMorphs() {
        var open by mutableStateOf(false)
        var both by mutableStateOf(false)
        rule.setContent {
            MorphHost {
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.align(Alignment.TopEnd).morphSource(MorphKey.FormatList).testTag(SOURCE_TAG).size(56.dp))
                    MorphSurface(MorphKey.FormatList, open, MorphKind.Panel, PANEL, onDismiss = {}) {
                        Box(Modifier.morphSource(MorphKey.FixAll).testTag(CONTENT_TAG).size(48.dp))
                        Box(Modifier.fillMaxWidth().height(200.dp))
                    }
                    MorphSurface(MorphKey.FixAll, both, MorphKind.Panel, UPPER, onDismiss = {}) {
                        Box(Modifier.fillMaxWidth().height(120.dp))
                    }
                }
            }
        }
        val source = bounds(SOURCE_TAG)
        open = true
        rule.waitForIdle()
        val lower = checkNotNull(rule.surfaceBounds(PANEL))
        val inner = bounds(CONTENT_TAG)
        val rising = rule.eachFrame(change = { rule.runOnUiThread { both = true } }) { rule.surfaceBounds(UPPER) }.filterNotNull()
        assertBounds("the upper one is born of its source in the lower one", inner, rising.first())
        assertBounds("the lower one does not move", lower, checkNotNull(rule.surfaceBounds(PANEL)))
        val upper = checkNotNull(rule.surfaceBounds(UPPER))

        val closing = rule.eachFrame(
            change = {
                rule.runOnUiThread {
                    open = false
                    both = false
                }
            },
        ) { rule.surfaceBounds(PANEL) to rule.surfaceBounds(UPPER) }

        assertBounds("the lower one goes back to its source", source, closing.mapNotNull { it.first }.last(), tolerance = 2f)
        assertFades(closing.mapNotNull { it.second }, upper)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun withNoSourceTheSurfaceFadesIn() {
        var open by mutableStateOf(false)
        rule.setContent {
            MorphHost {
                Box(Modifier.fillMaxSize().background(Color.White)) {
                    MorphSurface(MorphKey.Plus, open, MorphKind.Panel, PANEL, onDismiss = {}) {
                        Box(Modifier.fillMaxWidth().height(200.dp).testTag(CONTENT_TAG).background(Color.Red))
                    }
                }
            }
        }
        rule.waitForIdle()
        fun green(): Int {
            val pixels = windowPixels(rule.activity)
            return android.graphics.Color.green(pixels.getPixel(pixels.width / 2, pixels.height - 60))
        }

        val opening = rule.eachFrame(change = { rule.runOnUiThread { open = true } }) { green() }

        assertEquals("the content is there at the end", 0, opening.last())
        assertTrue("it fades in, it does not appear: $opening", opening.distinct().count { it in 10..200 } >= 4)
    }

    @Test
    fun anOriginIsInSightOnlyInsideTheWindowAndAboveTheKeyboard() {
        val window = IntSize(400, 800)
        val plus = Rect(300f, 700f, 356f, 756f)
        assertTrue("inside", isInSight(plus, window, keyboard = 0))
        assertFalse("under the keyboard", isInSight(plus, window, keyboard = 300))
        assertFalse("below the window", isInSight(plus.translate(0f, 200f), window, keyboard = 0))
        assertFalse("clipped to nothing", isInSight(Rect.Zero, window, keyboard = 0))
    }
}
