package dev.tonatiuham.dotmark.ui.morph

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.ui.glass.GlassBackend
import dev.tonatiuham.dotmark.ui.glass.GlassLevel
import dev.tonatiuham.dotmark.ui.glass.GlassParams
import dev.tonatiuham.dotmark.ui.glass.GlassSource
import dev.tonatiuham.dotmark.ui.layout.CONTENT_PANE_TAG
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_CONFIRM_TAG
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_TEXT_TAG
import dev.tonatiuham.dotmark.ui.sheets.SHEET_SCRIM_TAG
import kotlin.math.abs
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

private const val PANEL = "Panel de prueba"
private const val OTHER = "Otro panel"
private const val COMPOSER = "Agregar tarea"
private const val PLUS = "Agregar"
private const val SOURCE_TAG = "interruptSource"
private const val OTHER_SOURCE_TAG = "interruptOtherSource"
private const val CLOSE_TAG = "interruptClose"
private const val WRITE_TAG = "interruptWrite"

/**
 * A flight that is turned round (spec 18 §3.5, MORPH-22): with no jump, from where it is, by the scrim, the origin or a
 * control that closes; and a surface that closes, which writes nothing and lets no tap through (MORPH-27).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class MorphInterruptTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    // ---- A panel of the test's own ----

    private var open by mutableStateOf(false)
    private var otherOpen by mutableStateOf(false)
    private var tall by mutableStateOf(false)
    private var behind = 0
    private var writes = 0
    private var reopened = 0

    /** Where the origin is. Read before any flight: in one its own node moves with the surface. */
    private lateinit var source: Rect

    /**
     * A 56 dp source at the bottom end and the panel it opens, with a control that closes it and one that writes, over
     * something that takes taps. With [morphs] false the panel has no source, so it only fades.
     */
    @Composable
    private fun Pair(morphs: Boolean) {
        MorphHost {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().clickable { behind++ })
                if (morphs) Box(Modifier.align(Alignment.BottomEnd).morphSource(MorphKey.Plus).testTag(SOURCE_TAG).size(56.dp))
                Box(Modifier.align(Alignment.TopStart).morphSource(MorphKey.Filter).testTag(OTHER_SOURCE_TAG).size(48.dp))
                MorphSurface(
                    MorphKey.Plus,
                    open,
                    MorphKind.Panel,
                    PANEL,
                    onDismiss = { open = false },
                    onReopen = {
                        reopened++
                        open = true
                    },
                ) {
                    Box(Modifier.morphClose().testTag(CLOSE_TAG).size(100.dp, 48.dp).clickable { open = false })
                    Box(Modifier.testTag(WRITE_TAG).size(200.dp, 60.dp).clickable { writes++ })
                    Box(Modifier.fillMaxWidth().height(if (tall) 160.dp else 100.dp))
                }
                MorphSurface(MorphKey.Filter, otherOpen, MorphKind.Panel, OTHER, onDismiss = { otherOpen = false }) {
                    Box(Modifier.fillMaxWidth().height(80.dp))
                }
            }
        }
    }

    private fun show(morphs: Boolean = true) {
        rule.setContent { Pair(morphs) }
        rule.waitForIdle()
        if (morphs) source = bounds(SOURCE_TAG)
    }

    private fun bounds(tag: String): Rect = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun set(change: () -> Unit) = rule.runOnUiThread(change)

    /** One frame of the paused clock. The wait sends it the changes of state before and composes what the frame brings. */
    private fun oneFrame() {
        rule.waitForIdle()
        rule.mainClock.advanceTimeByFrame()
        rule.waitForIdle()
    }

    private fun openAtRest(): Rect {
        set { open = true }
        rule.waitForIdle()
        return checkNotNull(rule.surfaceBounds(PANEL))
    }

    private fun down(at: Offset) {
        rule.onRoot().performTouchInput { down(at) }
    }

    private fun up() {
        rule.onRoot().performTouchInput { up() }
    }

    private fun tap(at: Offset) {
        down(at)
        up()
    }

    /** Closes the open panel with the clock paused, until it is [part] of the way to its source. */
    private fun closeUntil(part: Float) {
        val rest = checkNotNull(rule.surfaceBounds(PANEL))
        rule.mainClock.autoAdvance = false
        set { open = false }
        repeat(60) {
            rule.mainClock.advanceTimeByFrame()
            val now = rule.surfaceBounds(PANEL) ?: error("the panel has closed")
            if ((rest.width - now.width) / (rest.width - source.width) >= part) return
        }
        error("the panel does not close")
    }

    private fun settle() {
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
    }

    /** The most an edge of the surface moves from [a] to [b]. */
    private fun step(a: Rect, b: Rect): Float =
        maxOf(maxOf(abs(a.left - b.left), abs(a.top - b.top)), maxOf(abs(a.right - b.right), abs(a.bottom - b.bottom)))

    private fun largestStep(flight: List<Rect>): Float = flight.zipWithNext(::step).max()

    private fun assertNoJump(what: String, flight: List<Rect>, largest: Float) {
        flight.zipWithNext().forEachIndexed { i, (a, b) ->
            assertTrue("$what jumps ${step(a, b)} from $a to $b in frame $i; the largest step is $largest", step(a, b) <= largest + 1f)
        }
    }

    @Test
    fun aSurfaceThatGrewClosesFromItsCurrentBounds() {
        show()
        val rest = openAtRest()
        set { tall = true }
        rule.waitForIdle()
        val grown = checkNotNull(rule.surfaceBounds(PANEL))
        assertEquals("it grew 60 dp", rest.height + with(rule.density) { 60.dp.toPx() }, grown.height, 1f)

        val closing = rule.eachFrame(change = { set { open = false } }) { rule.surfaceBounds(PANEL) }.filterNotNull()

        assertBounds("the close starts on the grown panel", grown, closing.first())
        assertBounds("and ends on the source", source, closing.last())
    }

    @Test
    fun aSurfaceThatGrewFadesFromItsCurrentBounds() {
        show(morphs = false)
        val rest = openAtRest()
        set { tall = true }
        rule.waitForIdle()
        val grown = checkNotNull(rule.surfaceBounds(PANEL))
        assertTrue("it grew", grown.height > rest.height + 1f)

        val closing = rule.eachFrame(change = { set { open = false } }) { rule.surfaceBounds(PANEL) }.filterNotNull()

        assertBounds("the close starts on the grown panel", grown, closing.first())
    }

    /** Taps mid-close at what [at] gives and expects the panel open again, with nothing written nor reached behind. */
    private fun assertTheTapReopens(part: Float = 0.5f, at: () -> Offset) {
        show()
        val rest = openAtRest()
        closeUntil(part)

        tap(at())
        settle()

        assertEquals("it asked to open again once", 1, reopened)
        assertBounds("it is open again", rest, checkNotNull(rule.surfaceBounds(PANEL)))
        assertEquals("nothing behind was reached", 0, behind)
        assertEquals("nothing was written", 0, writes)
        rule.onNodeWithTag(WRITE_TAG).performClick()
        assertEquals("and it takes taps again", 1, writes)
    }

    @Test
    fun aTapOnTheScrimReopensASurfaceThatCloses() = assertTheTapReopens { Offset(50f, 50f) }

    @Test
    fun aTapOnTheOriginReopensASurfaceThatCloses() = assertTheTapReopens { source.center }

    @Test
    fun aTapOnAControlThatClosesReopensASurfaceThatCloses() = assertTheTapReopens(part = 0.2f) {
        val control = bounds(CLOSE_TAG).intersect(checkNotNull(rule.surfaceBounds(PANEL)))
        assertFalse("the control is in sight", control.isEmpty)
        assertFalse("and it is not the origin: $control", control.overlaps(source))
        control.center
    }

    @Test
    fun whatWritesInASurfaceThatClosesIsInert() {
        show()
        openAtRest()
        rule.mainClock.autoAdvance = false
        set { open = false }
        repeat(2) { oneFrame() }
        val control = bounds(WRITE_TAG)
        assertTrue("the control is in sight", checkNotNull(rule.surfaceBounds(PANEL)).contains(control.center))

        tap(control.center)
        settle()

        assertEquals("nothing was written", 0, writes)
        assertEquals("it did not open again", 0, reopened)
        assertNull("it closed", rule.surfaceBounds(PANEL))
        assertEquals("nothing behind was reached", 0, behind)
    }

    /** A press that began while the surface was open ends on one that closes: it writes nothing either. */
    @Test
    fun aPressThatEndsOnASurfaceThatClosesIsInert() {
        show()
        openAtRest()
        val control = bounds(WRITE_TAG)
        rule.mainClock.autoAdvance = false
        down(control.center)
        set { open = false }
        repeat(2) { oneFrame() }

        up()
        settle()

        assertEquals("nothing was written", 0, writes)
    }

    @Test
    fun aTapOnTheOriginWhileItsSurfaceOpensClosesIt() {
        show()
        // In the origin, clear of the control that closes, which is over most of it at first.
        val spot = Offset(source.right - 10f, source.bottom - 16f)
        rule.mainClock.autoAdvance = false
        set { open = true }
        repeat(8) { oneFrame() }
        assertTrue("it covers its origin", checkNotNull(rule.surfaceBounds(PANEL)).contains(spot))

        tap(spot)
        settle()

        assertFalse("it was closed", open)
        assertNull("it is gone", rule.surfaceBounds(PANEL))
        openAtRest()
        tap(spot)
        rule.waitForIdle()
        assertTrue("at rest the place of the origin is the surface's own", open)
    }

    @Test
    fun oneClosesWhileAnotherOpensEachWithItsOwnOrigin() {
        show()
        val other = bounds(OTHER_SOURCE_TAG)
        openAtRest()
        val whole = rule.eachFrame(change = { set { open = false } }) { rule.surfaceBounds(PANEL) }.filterNotNull()
        openAtRest()
        closeUntil(0.3f)
        val from = checkNotNull(rule.surfaceBounds(PANEL))

        val flight = rule.eachFrame(change = { set { otherOpen = true } }) { rule.surfaceBounds(PANEL) to rule.surfaceBounds(OTHER) }

        val closing = flight.mapNotNull { it.first }
        val opening = flight.mapNotNull { it.second }
        assertTrue("they fly at once", flight.count { it.first != null && it.second != null } > 5)
        assertBounds("the second one opens from its own origin", other, opening.first())
        assertBounds("the first one ends on its own", source, closing.last())
        assertNoJump("the first one", listOf(from) + closing, largestStep(whole))
        assertNull("the first one is gone", rule.surfaceBounds(PANEL))
        assertNotNull("the second one is open", rule.surfaceBounds(OTHER))
    }

    // ---- The composer, in the app ----

    /** A flat glass that keeps the shape of the last sheet drawn with it: its outline is what the radius is read from. */
    private class ShapeGlass : GlassBackend {
        var sheet: Shape? = null

        @Composable
        override fun rememberSource(): GlassSource = remember { GlassSource() }

        override fun Modifier.glassSource(source: GlassSource): Modifier = this

        override fun Modifier.glassSurface(source: GlassSource, params: GlassParams): Modifier {
            if (params.blur == GlassLevel.SHEET.blur) sheet = params.shape
            return clip(params.shape).background(Color.Green)
        }
    }

    /** One frame of the composer: where it is, its top radius and how dark the scrim is. */
    private class Frame(val surface: Rect, val radius: Float, val dark: Float)

    private lateinit var app: LaunchedApp
    private val glass = ShapeGlass()
    private lateinit var plus: Rect
    private var corner = Offset.Zero
    private var clear = 0f

    private fun launch() {
        app = rule.launchApp(folder, glass = glass)
        plus = rule.onNodeWithContentDescription(PLUS).fetchSemanticsNode().boundsInRoot
        corner = bounds(CONTENT_PANE_TAG).let { Offset(it.left + 2f, it.top + 2f) }
        clear = blueAt(corner)
    }

    private fun blueAt(at: Offset): Float = Color(windowPixels(rule.activity).getPixel(at.x.toInt(), at.y.toInt())).blue

    private fun frame(): Frame? = rule.surfaceBounds(COMPOSER)?.let { surface ->
        val shape = checkNotNull(glass.sheet)
        val outline = shape.createOutline(Size(surface.width, surface.height), LayoutDirection.Ltr, rule.density) as Outline.Rounded
        Frame(surface, outline.roundRect.topLeftCornerRadius.x, 1f - blueAt(corner) / clear)
    }

    private fun tapPlus() {
        rule.onNodeWithContentDescription(PLUS).performClick()
    }

    private fun tapScrim() {
        rule.onNodeWithTag(SHEET_SCRIM_TAG).performTouchInput {
            down(topCenter)
            up()
        }
    }

    /** How far the composer is: 0 on the "+" and 1 at its own width. */
    private fun progress(frame: Frame): Float = (frame.surface.width - plus.width) / (bounds(CONTENT_PANE_TAG).width - plus.width)

    /** The frames of a flight that [change] starts and a tap on the scrim turns round once [turn] accepts its progress. */
    private fun turned(change: () -> Unit, turn: (Float) -> Boolean): List<Frame> {
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        change()
        val seen = mutableListOf<Frame>()
        while (seen.isEmpty() || !turn(progress(seen.last()))) {
            check(seen.size < 60) { "the flight never gets there" }
            rule.mainClock.advanceTimeByFrame()
            frame()?.let { seen += it }
        }
        tapScrim()
        repeat(70) {
            rule.mainClock.advanceTimeByFrame()
            frame()?.let { seen += it }
        }
        settle()
        return seen
    }

    private fun assertTurnsWithNoJump(what: String, flight: List<Frame>, whole: List<Frame>) {
        assertNoJump(what, flight.map { it.surface }, largestStep(whole.map { it.surface }))
        fun largest(of: List<Frame>, value: (Frame) -> Float) = of.zipWithNext { a, b -> abs(value(a) - value(b)) }.max()
        val radius = largest(flight) { it.radius }
        assertTrue("$what: the radius jumps $radius", radius <= largest(whole) { it.radius } + 0.5f)
        val dark = largest(flight) { it.dark }
        assertTrue("$what: the scrim jumps $dark", dark <= largest(whole) { it.dark } + 0.02f)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun aFlightTurnedRoundHalfWayHasNoJump() {
        launch()
        val opening = rule.eachFrame(change = ::tapPlus) { frame() }.filterNotNull()
        val rest = checkNotNull(rule.surfaceBounds(COMPOSER))
        val closing = rule.eachFrame(change = ::tapScrim) { frame() }.filterNotNull()

        val back = turned(::tapPlus) { it >= 0.5f }
        assertTurnsWithNoJump("the opening turned round", back, opening)
        assertNull("it ends closed", rule.surfaceBounds(COMPOSER))
        assertBounds("on the +", plus, back.last().surface, tolerance = 2f)

        tapPlus()
        rule.waitForIdle()
        val again = turned(::tapScrim) { it <= 0.5f }
        assertTurnsWithNoJump("the close turned round", again, closing)
        assertBounds("it ends open", rest, checkNotNull(rule.surfaceBounds(COMPOSER)))
        assertBounds("at its place", rest, again.last().surface)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun aComposerReopenedMidCloseKeepsWhatWasTyped() {
        launch()
        tapPlus()
        rule.waitForIdle()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar al banco")
        val id = checkNotNull(app.viewModel.composer.value).id

        turned(::tapScrim) { it <= 0.5f }

        assertEquals("the same composer", id, app.viewModel.composer.value?.id)
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).assertTextContains("llamar al banco")
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun noTapReachesARowUntilTheSurfaceHasClosed() {
        launch()
        val row = rule.onNodeWithText("tarea 2").fetchSemanticsNode().boundsInRoot.center
        tapPlus()
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        tapScrim()
        repeat(4) { oneFrame() }

        tap(row)
        settle()
        assertNull("the row did not open", app.viewModel.editTarget.value)
        assertNotNull("the composer opened again", app.viewModel.composer.value)

        tapScrim()
        rule.waitForIdle()
        tap(row)
        rule.waitForIdle()
        assertEquals("the row opens now", "tarea 2", app.viewModel.editTarget.value?.row?.text)
    }

    private fun written(): Int = app.file.readLines().count { it == "- [ ] llamar" }

    /** Polls in real time, with no frame of the clock: the write runs on another thread. */
    private fun waitFor(condition: () -> Boolean) {
        val end = System.currentTimeMillis() + 10_000
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "timed out" }
            Thread.sleep(5)
            rule.waitForIdle()
        }
    }

    private fun type() {
        tapPlus()
        rule.waitForIdle()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar")
        rule.waitForIdle()
    }

    private fun waitForTheWrite() = waitFor { written() > 0 && app.viewModel.composer.value == null && !app.viewModel.busy.value }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun aComposerReopenedAfterItsWriteIsANewOne() {
        launch()
        tapPlus()
        rule.waitForIdle()
        val rest = checkNotNull(rule.surfaceBounds(COMPOSER))
        val closing = rule.eachFrame(change = ::tapScrim) { frame() }.filterNotNull()
        type()
        val id = checkNotNull(app.viewModel.composer.value).id
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).performClick()
        waitForTheWrite()

        val flight = turned({}) { it <= 0.5f }

        val state = checkNotNull(app.viewModel.composer.value) { "it did not open again" }
        assertNotEquals("a new composer", id, state.id)
        assertTurnsWithNoJump("the composer", flight, closing)
        assertBounds("it is open", rest, checkNotNull(rule.surfaceBounds(COMPOSER)))
        val text = rule.onNodeWithTag(COMPOSER_TEXT_TAG).fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        assertEquals("with no text", "", text)
        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).assertIsNotEnabled()
        assertEquals("one entry", 1, written())
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun twoQuickTapsOnTheConfirmButtonWriteOneEntry() {
        launch()
        type()
        val confirm = bounds(COMPOSER_CONFIRM_TAG).center
        rule.mainClock.autoAdvance = false

        tap(confirm)
        tap(confirm)
        waitForTheWrite()
        oneFrame()
        tap(confirm)
        settle()
        waitFor { !app.viewModel.busy.value }

        assertEquals("one entry", 1, written())
        assertNull("the composer is closed", app.viewModel.composer.value)
    }
}
