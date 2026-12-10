package dev.tonatiuham.dotmark.ui.morph

import android.graphics.Bitmap
import android.graphics.HardwareRenderer
import android.graphics.PixelFormat
import android.graphics.RenderNode
import android.hardware.HardwareBuffer
import android.media.ImageReader
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedDispatcher
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.ui.components.ACTION_UNDO
import dev.tonatiuham.dotmark.ui.components.SwipeAction
import dev.tonatiuham.dotmark.ui.glass.GlassBackend
import dev.tonatiuham.dotmark.ui.glass.GlassSource
import dev.tonatiuham.dotmark.ui.glass.NoBlurGlassBackend
import dev.tonatiuham.dotmark.ui.layout.DESCRIPTION_FILTER
import dev.tonatiuham.dotmark.ui.layout.DESCRIPTION_SETTINGS
import dev.tonatiuham.dotmark.ui.layout.NAV_SIDEBAR_TAG
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.sheets.SHEET_SCRIM_TAG
import kotlin.math.abs
import org.junit.Assert.assertEquals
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
private const val EDIT = "Guardar cambios"
private const val PLUS = "Agregar"
private const val COVERED_TAG = "scrimCovered"
private const val FREE_TAG = "scrimFree"

/** The whole of the blur, and none of it, in dp. */
private val FULL = MorphTokens.SCRIM_BLUR.value
private const val NONE = 0f

/**
 * The blur of what the scrim of an open surface covers (spec 18 §4.2, MORPH-19): it comes and goes with the flight, only on
 * what is covered and only while something is open. How much it should be is for the user on the Fold (plan 05.1-21).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class MorphScrimTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private lateinit var host: MorphHostState
    private lateinit var app: LaunchedApp

    /** Glass that does not blur, which is composed inside the host and so knows which it is. */
    private inner class Glass : GlassBackend by NoBlurGlassBackend {
        @Composable
        override fun rememberSource(): GlassSource {
            host = checkNotNull(LocalMorphHost.current)
            return NoBlurGlassBackend.rememberSource()
        }
    }

    private fun launch(layout: PaneLayout = PaneLayout.ONE) {
        app = rule.launchApp(folder, layout, glass = Glass())
    }

    // ---- A container and two surfaces of the test's own ----

    private var open by mutableStateOf(false)
    private var otherOpen by mutableStateOf(false)
    private var compositions = 0

    /** A red block with something blue 12 dp to the right of it, as the shadow of a control is outside the control. */
    private fun Modifier.redWithABlueMark() = size(120.dp, 60.dp).background(Color.Red).drawBehind {
        drawRect(Color.Blue, topLeft = Offset(size.width, 0f), size = Size(12.dp.toPx(), size.height))
    }

    /** What has the one line. */
    @Composable
    private fun Covered() {
        Box(Modifier.offset(40.dp, 30.dp).underScrim().testTag(COVERED_TAG).redWithABlueMark())
        SideEffect { compositions++ }
    }

    /** A container with the one line, another without it, and a surface over them that can have [OTHER] over it. */
    @Composable
    private fun Own() {
        MorphHost {
            host = checkNotNull(LocalMorphHost.current)
            Box(Modifier.fillMaxSize().background(Color.White)) {
                Covered()
                Box(Modifier.offset(40.dp, 130.dp).testTag(FREE_TAG).redWithABlueMark())
                Box(Modifier.align(Alignment.BottomEnd).morphSource(MorphKey.Plus).size(56.dp))
                MorphSurface(MorphKey.Plus, open, MorphKind.Panel, PANEL, onDismiss = { open = false }) {
                    Box(Modifier.fillMaxWidth().height(300.dp)) {
                        Box(Modifier.morphSource(MorphKey.FixAll).size(80.dp, 48.dp))
                    }
                }
                MorphSurface(MorphKey.FixAll, otherOpen, MorphKind.Panel, OTHER, onDismiss = { otherOpen = false }) {
                    Box(Modifier.fillMaxWidth().height(100.dp))
                }
            }
        }
    }

    private fun show(reduceMotion: Boolean = false) {
        rule.setContent { CompositionLocalProvider(LocalReduceMotion provides reduceMotion) { Own() } }
        rule.waitForIdle()
    }

    private fun set(change: () -> Unit) {
        rule.runOnUiThread(change)
        rule.waitForIdle()
    }

    // ---- What is blurred, and how much ----

    /** The blurs on [node]: one for each layer that one line has put on it or on anything it is in. */
    private fun blursOf(node: SemanticsNodeInteraction): List<Float> = buildList {
        var at: LayoutInfo? = node.fetchSemanticsNode().layoutInfo
        while (at != null) {
            val modifiers = at.getModifierInfo()
            modifiers.forEachIndexed { i, info ->
                val line = info.modifier as? UnderScrimElement
                // The layer of a modifier is the one of what comes after it.
                if (line != null && modifiers.getOrNull(i + 1)?.extra != null) add(host.scrimBlur(line.surface).value)
            }
            at = at.parentInfo
        }
    }

    private fun assertBlur(what: String, expected: Float, node: SemanticsNodeInteraction) =
        assertEquals(what, listOf(expected), blursOf(node))

    private fun assertSharp(what: String, node: SemanticsNodeInteraction) =
        assertEquals(what, emptyList<Float>(), blursOf(node))

    private fun blur(): Float = host.scrimBlur().value

    private fun covered() = rule.onNodeWithTag(COVERED_TAG)

    private fun surface(title: String) = rule.onNode(hasPaneTitle(title))

    private fun frames(change: () -> Unit): List<Float> = rule.eachFrame(change = change) {
        rule.waitForIdle()
        blur()
    }

    private fun assertGrows(what: String, flight: List<Float>) {
        flight.zipWithNext().forEach { (a, b) -> assertTrue("$what: $flight", b >= a - 0.1f) }
        assertTrue("$what, little by little: $flight", flight.count { it > 0.1f && it < FULL - 0.1f } >= 5)
        assertEquals("$what, to the whole of it: $flight", FULL, flight.last(), 0f)
    }

    private fun assertShrinks(what: String, flight: List<Float>) {
        flight.zipWithNext().forEach { (a, b) -> assertTrue("$what: $flight", b <= a + 0.1f) }
        assertTrue("$what, little by little: $flight", flight.count { it > 0.1f && it < FULL - 0.1f } >= 5)
        assertEquals("$what, to nothing: $flight", NONE, flight.last(), 0f)
    }

    // ---- The blur follows the flight ----

    @Test
    fun theBlurComesAndGoesWithTheFlight() {
        show()
        assertEquals("at rest", NONE, blur(), 0f)

        assertGrows("the opening", frames { rule.runOnUiThread { open = true } })
        assertBlur("open", FULL, covered())

        assertShrinks("the close", frames { rule.runOnUiThread { open = false } })
        assertSharp("closed", covered())
    }

    @Test
    fun withReduceMotionItTakesTheFade() {
        show(reduceMotion = true)
        val fade = MotionTokens.FADE_REDUCED_MS / FRAME_MS
        fun assertTakesTheFade(flight: List<Float>) =
            assertTrue("$flight", flight.count { it > NONE && it < FULL } in fade - 2..fade + 2)

        val opening = frames { rule.runOnUiThread { open = true } }
        assertGrows("the opening", opening)
        assertTakesTheFade(opening)

        val closing = frames { rule.runOnUiThread { open = false } }
        assertShrinks("the close", closing)
        assertTakesTheFade(closing)
    }

    @Test
    fun aFlightThatIsTurnedRoundTakesTheBlurWithIt() {
        show()
        rule.mainClock.autoAdvance = false
        fun oneFrame(): Float {
            rule.waitForIdle()
            rule.mainClock.advanceTimeByFrame()
            rule.waitForIdle()
            return blur()
        }
        rule.runOnUiThread { open = true }
        val opening = List(12) { oneFrame() }
        assertTrue("half way: $opening", opening.last() > 1f && opening.last() < FULL)
        rule.runOnUiThread { open = false }
        val closing = List(60) { oneFrame() }
        (opening + closing).zipWithNext().forEach { (a, b) -> assertTrue("it jumps: $opening $closing", abs(b - a) < FULL / 4) }
        assertEquals("it ends sharp: $closing", NONE, closing.last(), 0f)
        rule.mainClock.autoAdvance = true
    }

    private fun back(event: OnBackPressedDispatcher.() -> Unit) =
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.event() }

    private fun at(progress: Float) = BackEventCompat(0f, 400f, progress, BackEventCompat.EDGE_LEFT)

    private fun openComposer() {
        rule.onNodeWithContentDescription(PLUS).performClick()
        rule.waitForIdle()
    }

    private fun closeWithBack() {
        back { onBackPressed() }
        rule.waitForIdle()
    }

    private fun startBack() {
        back { dispatchOnBackStarted(at(0f)) }
        rule.waitForIdle()
    }

    /** The finger goes to [progress] of the back gesture and stays there. */
    private fun drag(progress: Float): Float {
        back { dispatchOnBackProgressed(at(progress)) }
        rule.waitForIdle()
        return blur()
    }

    @Test
    fun theBlurFollowsTheBackGesture() {
        launch()
        openComposer()
        assertEquals("open", FULL, blur(), 0f)

        startBack()
        val some = drag(0.3f)
        val half = drag(0.5f)
        assertTrue("it goes with the finger: $some, $half", half < some && some < FULL && half > NONE)
        assertBlur("the list half way", half, rule.onNodeWithTag(SHELL_LIST_TAG))

        val cancelled = frames { back { dispatchOnBackCancelled() } }
        cancelled.zipWithNext().forEach { (a, b) -> assertTrue("taken back: $cancelled", b >= a - 0.1f) }
        assertEquals("taken back", FULL, cancelled.last(), 0f)

        startBack()
        val left = drag(0.8f)
        val completed = frames { back { onBackPressed() } }
        assertTrue("it goes on from $left: $completed", completed.first() <= left + 0.1f)
        completed.zipWithNext().forEach { (a, b) -> assertTrue("completed: $completed", b <= a + 0.1f) }
        assertEquals("completed", NONE, completed.last(), 0f)
        assertSharp("the list", rule.onNodeWithTag(SHELL_LIST_TAG))
    }

    // ---- What is blurred in the app ----

    /** What floats over the list on one pane. */
    private val floating = listOf(DESCRIPTION_SETTINGS, DESCRIPTION_FILTER, PLUS)

    private fun floating(description: String) = rule.onNodeWithContentDescription(description)

    private fun places(): List<Rect> =
        (floating.map { floating(it) } + rule.onNodeWithTag(SHELL_TITLE_TAG)).map { it.fetchSemanticsNode().boundsInRoot }

    private fun assertNothingIsBlurred(whenIsIt: String) {
        floating.forEach { assertSharp("$it $whenIsIt", floating(it)) }
        assertSharp("the list $whenIsIt", rule.onNodeWithTag(SHELL_LIST_TAG))
        assertSharp("the title $whenIsIt", rule.onNodeWithTag(SHELL_TITLE_TAG))
        assertEquals("the blur $whenIsIt", NONE, blur(), 0f)
    }

    @Test
    fun allThatTheScrimCoversIsBlurredAndNothingElse() {
        launch()
        val before = places()
        assertNothingIsBlurred("with nothing open")

        openComposer()
        floating.forEach { assertBlur(it, FULL, floating(it)) }
        assertBlur("the list", FULL, rule.onNodeWithTag(SHELL_LIST_TAG))
        assertBlur("the title", FULL, rule.onNodeWithTag(SHELL_TITLE_TAG))
        assertSharp("the composer", surface(COMPOSER))
        assertSharp("its scrim", rule.onNodeWithTag(SHEET_SCRIM_TAG))
        assertEquals("the blur moves nothing", before, places())

        closeWithBack()
        assertNothingIsBlurred("once it has closed")
        assertEquals("nor does its end", before, places())
    }

    @Test
    fun theUndoNoticeUnderTheScrimIsBlurredToo() {
        launch()
        rule.runOnUiThread {
            val list = checkNotNull(app.viewModel.content.value).list
            app.viewModel.onSwipe(list, list.rows.first(), SwipeAction.CANCEL)
        }
        rule.waitUntil(5_000) {
            rule.waitForIdle()
            rule.onAllNodes(hasText(ACTION_UNDO)).fetchSemanticsNodes().isNotEmpty()
        }
        assertSharp("with nothing open", rule.onNodeWithText(ACTION_UNDO))
        rule.runOnUiThread { app.viewModel.openComposer() }
        rule.waitForIdle()
        assertBlur("under the scrim", FULL, rule.onNodeWithText(ACTION_UNDO))
    }

    @Test
    @Config(qualifiers = "w933dp-h704dp")
    fun onTwoPanesTheSidebarStaysSharp() {
        launch(PaneLayout.TWO)
        fun assertOnlyTheContentIsBlurred(title: String) {
            assertBlur("the list under $title", FULL, rule.onNodeWithTag(SHELL_LIST_TAG))
            assertBlur("the + under $title", FULL, floating(PLUS))
            assertSharp("the sidebar beside $title", rule.onNodeWithTag(NAV_SIDEBAR_TAG))
            assertSharp("its rows beside $title", rule.onAllNodes(hasAnyAncestor(hasTestTag(NAV_SIDEBAR_TAG)) and hasText("Terminadas")).onFirst())
            assertSharp(title, surface(title))
        }

        openComposer()
        assertOnlyTheContentIsBlurred(COMPOSER)
        closeWithBack()

        rule.onAllNodes(hasAnyAncestor(hasTestTag(SHELL_LIST_TAG)) and hasClickAction() and hasText("tarea 2")).onFirst().performClick()
        rule.waitForIdle()
        assertOnlyTheContentIsBlurred(EDIT)
        closeWithBack()
        assertSharp("the list", rule.onNodeWithTag(SHELL_LIST_TAG))
    }

    // ---- What is blurred anywhere else ----

    @Test
    fun anyContainerTakesItWithOneLine() {
        show()
        val place = covered().fetchSemanticsNode().boundsInRoot
        assertSharp("with nothing open", covered())

        set { open = true }
        assertBlur("what has the line", FULL, covered())
        assertSharp("what has not", rule.onNodeWithTag(FREE_TAG))
        assertSharp("the surface", surface(PANEL))
        assertEquals("the line moves nothing", place, covered().fetchSemanticsNode().boundsInRoot)

        set { open = false }
        assertSharp("once it has closed", covered())
        assertEquals("what is blurred is composed once", 1, compositions)
    }

    /**
     * What the window shows, drawn as on the phone: the software canvas of [windowPixels] leaves out every effect of a layer.
     */
    private fun pixelsWithEffects(): Bitmap {
        val view = rule.activity.window.decorView
        val usage = HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE or HardwareBuffer.USAGE_GPU_COLOR_OUTPUT
        val reader = ImageReader.newInstance(view.width, view.height, PixelFormat.RGBA_8888, 1, usage)
        val content = RenderNode("window").apply { setPosition(0, 0, view.width, view.height) }
        view.draw(content.beginRecording())
        content.endRecording()
        val renderer = HardwareRenderer().apply {
            setContentRoot(content)
            setSurface(reader.surface)
            createRenderRequest().setWaitForPresent(true).syncAndDraw()
        }
        val plane = reader.acquireNextImage().planes[0]
        return Bitmap.createBitmap(plane.rowStride / plane.pixelStride, view.height, Bitmap.Config.ARGB_8888).also {
            it.copyPixelsFromBuffer(plane.buffer)
            renderer.destroy()
            reader.close()
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun itLooksBlurredAndKeepsWhatIsDrawnOutsideTheElement() {
        show()
        val block = covered().fetchSemanticsNode().boundsInRoot
        val free = rule.onNodeWithTag(FREE_TAG).fetchSemanticsNode().boundsInRoot
        fun Bitmap.at(x: Float, y: Float) = Color(getPixel(x.toInt(), y.toInt()))
        /** How much of the white behind shows through the red 1 px inside its left edge. */
        fun Bitmap.edge(of: Rect) = at(of.left + 1f, of.center.y).let { it.green / it.red }
        /** Whether the mark outside its right edge is there. */
        fun Bitmap.hasMark(of: Rect) = at(of.right + 6f, of.center.y).let { it.blue > 2 * it.red }

        val before = pixelsWithEffects()
        assertEquals("sharp at rest", 0f, before.edge(block), 0f)
        assertTrue("the mark at rest", before.hasMark(block))

        set { open = true }
        val after = pixelsWithEffects()
        assertTrue("blurred: ${after.edge(block)}", after.edge(block) > 0.2f)
        assertTrue("the mark is still there", after.hasMark(block))
        assertEquals("what has not the line", 0f, after.edge(free), 0f)
        assertTrue("dimmed", after.at(free.center.x, free.center.y).red < before.at(free.center.x, free.center.y).red)
    }

    @Test
    fun aSurfaceIsBlurredByTheOneOverIt() {
        show()
        set { open = true }
        assertSharp("alone", surface(PANEL))

        set { otherOpen = true }
        assertBlur("under the other", FULL, surface(PANEL))
        assertSharp("the one on top", surface(OTHER))
        assertBlur("what both cover", FULL, covered())

        set { otherOpen = false }
        assertNull(rule.surfaceBounds(OTHER))
        assertSharp("alone again", surface(PANEL))
        assertBlur("still covered", FULL, covered())

        set { otherOpen = true }
        val both = frames {
            rule.runOnUiThread {
                open = false
                otherOpen = false
            }
        }
        assertShrinks("both at once", both)
        assertSharp("covered by none", covered())
    }
}
