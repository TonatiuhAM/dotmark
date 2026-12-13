package dev.tonatiuham.dotmark.ui.morph

import android.graphics.Bitmap
import android.graphics.HardwareRenderer
import android.graphics.PixelFormat
import android.graphics.RenderNode
import android.hardware.HardwareBuffer
import android.media.ImageReader
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import dev.tonatiuham.dotmark.ui.glass.GlassBackend
import dev.tonatiuham.dotmark.ui.glass.GlassParams
import dev.tonatiuham.dotmark.ui.glass.GlassSource
import dev.tonatiuham.dotmark.ui.glass.NativeGlassBackend
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.nio.ByteBuffer

/**
 * The list behind the glass is in its own layer (ADR-257 (d), spec 18 §4.5): a frame of a flight redraws what flies and the
 * scrim over the list, and does not record the list again. Each frame is drawn as on the phone, through one hardware
 * renderer, which reuses what did not change; the native backend is wrapped so it counts each time the list is recorded.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ListLayerTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule val folder = TemporaryFolder()

    /** The native backend, counting each recording of the list: the count sits inside what the source records. */
    private class CountingGlass : GlassBackend {
        var recordings = 0

        @Composable
        override fun rememberSource(): GlassSource = NativeGlassBackend.rememberSource()

        override fun Modifier.glassSource(source: GlassSource): Modifier =
            with(NativeGlassBackend) { this@glassSource.glassSource(source) }.drawWithContent {
                recordings++
                drawContent()
            }

        override fun Modifier.glassSurface(source: GlassSource, params: GlassParams): Modifier =
            with(NativeGlassBackend) { this@glassSurface.glassSurface(source, params) }
    }

    private val glass = CountingGlass()
    private lateinit var app: LaunchedApp

    private var reader: ImageReader? = null
    private var renderer: HardwareRenderer? = null
    private val root = RenderNode("window")

    /**
     * The window drawn as on the phone, as its bytes: through one hardware renderer for the whole test, as a window has
     * one, so what did not change since the last frame is drawn as it was recorded and not recorded again.
     */
    private fun frame(): ByteArray {
        val view = rule.activity.window.decorView
        val renderer = renderer ?: run {
            val usage = HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE or HardwareBuffer.USAGE_GPU_COLOR_OUTPUT
            val images = ImageReader.newInstance(view.width, view.height, PixelFormat.RGBA_8888, 1, usage).also { reader = it }
            root.setPosition(0, 0, view.width, view.height)
            HardwareRenderer().apply {
                setContentRoot(root)
                setSurface(images.surface)
            }.also { renderer = it }
        }
        view.draw(root.beginRecording())
        root.endRecording()
        renderer.createRenderRequest().setWaitForPresent(true).syncAndDraw()
        val image = checkNotNull(reader).acquireNextImage()
        val plane = image.planes[0]
        val bitmap = Bitmap.createBitmap(plane.rowStride / plane.pixelStride, view.height, Bitmap.Config.ARGB_8888)
        bitmap.copyPixelsFromBuffer(plane.buffer)
        image.close()
        return ByteBuffer.allocate(bitmap.byteCount).also { bitmap.copyPixelsToBuffer(it) }.array()
    }

    @After
    fun release() {
        renderer?.destroy()
        reader?.close()
    }

    private fun launch() {
        app = rule.launchApp(folder, glass = glass, tasks = (1..14).map { "tarea $it" })
        rule.mainClock.autoAdvance = false
        rule.mainClock.advanceTimeBy(2_000)
        rule.waitForIdle()
    }

    private fun tap(description: String) {
        checkNotNull(rule.onNodeWithContentDescription(description).fetchSemanticsNode().config[SemanticsActions.OnClick].action)()
    }

    private fun tapCard(text: String) {
        val card = rule.onAllNodes(hasText(text) and hasClickAction()).fetchSemanticsNodes().first()
        checkNotNull(card.config[SemanticsActions.OnClick].action)()
    }

    /** Plays [change] frame by frame, drawing each frame; the list must not be recorded in any of them. */
    private fun assertTheListIsNotRecordedIn(what: String, change: () -> Unit) {
        val before = glass.recordings
        rule.runOnUiThread(change)
        val frames = (1..40).map { n ->
            rule.mainClock.advanceTimeByFrame()
            rule.waitForIdle()
            val drawn = frame()
            assertEquals("$what, frame $n: the list is not recorded again", before, glass.recordings)
            drawn.contentHashCode()
        }
        assertTrue("$what flies: ${frames.toSet().size} different frames", frames.toSet().size > 10)
        rule.mainClock.advanceTimeBy(2_000)
        rule.waitForIdle()
    }

    @Test
    fun noFrameOfAFlightRecordsTheListAgainAndAtRestTheWindowIsAsItWas() {
        launch()
        val rest = frame()
        assertTrue("the list is recorded once to be drawn", glass.recordings > 0)

        val flights = listOf<Pair<String, () -> Unit>>(
            "the composer opening" to { tap("Agregar") },
            "the composer closing" to { app.viewModel.onBack() },
            "Más opening" to { tap("Más") },
            "Más closing" to { app.viewModel.onBack() },
            "Filtros opening" to { tap("Filtros") },
            "Filtros closing" to { app.viewModel.onBack() },
            "a card opening" to { tapCard("tarea 3") },
            "a card closing" to { app.viewModel.onBack() },
        )
        for ((what, change) in flights) {
            assertTheListIsNotRecordedIn(what, change)
            if (what.endsWith("closing")) {
                assertTrue("after $what the window is as it was, byte for byte", frame().contentEquals(rest))
            }
        }
    }
}
