package dev.tonatiuham.dotmark.ui.morph

import android.graphics.Bitmap
import android.graphics.HardwareRenderer
import android.graphics.PixelFormat
import android.graphics.RenderNode
import android.hardware.HardwareBuffer
import android.media.ImageReader
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.core.action.ActionKind
import dev.tonatiuham.dotmark.core.action.AttemptedAction
import dev.tonatiuham.dotmark.core.action.DiscardInfo
import dev.tonatiuham.dotmark.core.action.DiscardReason
import dev.tonatiuham.dotmark.domain.UseCaseResult
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.ui.components.ACTION_WHAT_HAPPENED
import dev.tonatiuham.dotmark.ui.components.DISCARD_BANNER_TEXT
import dev.tonatiuham.dotmark.ui.glass.NoBlurGlassBackend
import dev.tonatiuham.dotmark.ui.layout.CONTENT_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.DESCRIPTION_FILTER
import dev.tonatiuham.dotmark.ui.layout.DESCRIPTION_SETTINGS
import dev.tonatiuham.dotmark.ui.layout.NAV_SIDEBAR_TAG
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.ritual.RITUAL_CARD_TAG
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_NOTIFICATION_TIME_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_SCREEN_TAG
import java.time.LocalDate
import kotlin.math.abs
import org.junit.Assert.assertEquals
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
private const val PLUS = "Agregar"
private const val COVERED_TAG = "scrimCovered"
private const val IN_PANEL_TAG = "scrimInPanel"

/** How light what one scrim covers is (ADR-167). */
private const val LIGHT = 0.68f

/**
 * The scrim of an open surface (spec 18 §4.2, MORPH-19): it dims what it covers, blurs nothing (ADR-238, chosen by the user
 * on the Fold), and leaves together with the close. That it goes with the flight, with the back gesture and with a reversal
 * is in MorphComposerTest, MorphBackTest and MorphInterruptTest.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MorphScrimTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    /**
     * What the window shows, drawn as on the phone: the software canvas of [windowPixels] leaves out every effect of a layer.
     */
    private fun pixels(): Bitmap {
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

    private fun bounds(node: SemanticsNodeInteraction): Rect = node.fetchSemanticsNode().boundsInRoot

    private fun Bitmap.inside(place: Rect): List<Color> = buildList {
        for (y in place.top.toInt() until place.bottom.toInt()) {
            for (x in place.left.toInt() until place.right.toInt()) add(Color(getPixel(x, y)))
        }
    }

    /** Every pixel of [place] is the one it was, [light] as light: the same picture, so nothing in it is blurred. */
    private fun assertOnlyDimmed(what: String, place: Rect, before: Bitmap, after: Bitmap, light: Float) {
        val was = before.inside(place)
        assertTrue("there is something to see in $what", was.maxOf { it.green } - was.minOf { it.green } > 0.2f)
        assertDimmed(what, place, before, after, light)
    }

    private fun assertDimmed(what: String, place: Rect, before: Bitmap, after: Bitmap, light: Float) {
        val (was, now) = before.inside(place) to after.inside(place)
        val farthest = was.zip(now).maxOf { (a, b) ->
            maxOf(abs(a.red * light - b.red), abs(a.green * light - b.green), abs(a.blue * light - b.blue))
        }
        assertTrue("$what is only dimmed, to $light: a pixel is $farthest away", farthest < 0.02f)
    }

    private fun described(description: String) = rule.onNodeWithContentDescription(description)

    private fun row(text: String) =
        rule.onAllNodes(hasAnyAncestor(hasTestTag(SHELL_LIST_TAG)) and hasClickAction() and hasText(text)).onFirst()

    private fun openComposer() {
        described(PLUS).performClick()
        rule.waitForIdle()
    }

    private fun close() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    @Test
    fun theScrimDimsTheAppAndBlursNothing() {
        rule.launchApp(folder, glass = NoBlurGlassBackend)
        val places = mapOf(
            "the title" to bounds(rule.onNodeWithTag(SHELL_TITLE_TAG)),
            "a row" to bounds(row("tarea 1")),
            "Configuración" to bounds(described(DESCRIPTION_SETTINGS)),
            "Filtros" to bounds(described(DESCRIPTION_FILTER)),
        )
        val before = pixels()

        openComposer()
        val open = pixels()
        places.forEach { (what, place) -> assertOnlyDimmed(what, place, before, open, LIGHT) }

        close()
        val closed = pixels()
        places.forEach { (what, place) -> assertOnlyDimmed("$what, closed,", place, before, closed, 1f) }
    }

    @Test
    @Config(qualifiers = "w933dp-h704dp")
    fun onTwoPanesItDimsTheContentAndNotTheSidebar() {
        rule.launchApp(folder, PaneLayout.TWO, glass = NoBlurGlassBackend)
        val title = bounds(rule.onNodeWithTag(SHELL_TITLE_TAG))
        val sidebar = bounds(rule.onAllNodes(hasAnyAncestor(hasTestTag(NAV_SIDEBAR_TAG)) and hasText("Terminadas")).onFirst())
        val before = pixels()

        openComposer()
        val composer = pixels()
        assertOnlyDimmed("the title under the composer", title, before, composer, LIGHT)
        assertOnlyDimmed("the sidebar beside it", sidebar, before, composer, 1f)
        close()

        row("tarea 2").performClick()
        rule.waitForIdle()
        val edit = pixels()
        assertOnlyDimmed("the title under the edit panel", title, before, edit, LIGHT)
        assertOnlyDimmed("the sidebar beside it", sidebar, before, edit, 1f)
    }

    /** Something in [place] is as light as the text is, so no scrim is over it. */
    private fun assertNotDimmed(what: String, place: Rect, shown: Bitmap) {
        val lightest = shown.inside(place).maxOf { it.green }
        assertTrue("$what is not dimmed: $lightest", lightest > 0.75f)
    }

    private fun sidebar(): Rect = bounds(rule.onAllNodes(hasAnyAncestor(hasTestTag(NAV_SIDEBAR_TAG)) and hasText("Terminadas")).onFirst())

    @Test
    @Config(qualifiers = "w933dp-h1000dp")
    fun theTimePickerDimsTheSettingsAndNotTheSidebar() {
        val viewModel = rule.launchApp(folder, PaneLayout.TWO, glass = NoBlurGlassBackend).viewModel
        rule.runOnUiThread { viewModel.openSettings() }
        rule.waitUntil(5_000) { rule.onAllNodesWithTag(SETTINGS_SCREEN_TAG).fetchSemanticsNodes().isNotEmpty() }
        val button = rule.onNodeWithTag(SETTINGS_NOTIFICATION_TIME_TAG_PREFIX + "NIGHT")
        button.performScrollTo()
        rule.waitForIdle()
        // The title of the settings stays above the docked picker; the cards of glass (spec 15 section 4.1) put the accents under it.
        val title = bounds(rule.onNodeWithText("Configuración"))
        val sidebar = sidebar()
        val before = pixels()

        button.performClick()
        rule.waitForIdle()
        val open = pixels()
        assertOnlyDimmed("the title of the settings", title, before, open, LIGHT)
        assertOnlyDimmed("the sidebar", sidebar, before, open, 1f)
        assertNotDimmed("the picker", checkNotNull(rule.surfaceBounds("Guardar hora")), open)

        close()
        val closed = pixels()
        assertOnlyDimmed("the title, closed,", title, before, closed, 1f)
    }

    @Test
    @Config(qualifiers = "w933dp-h704dp")
    fun inTheRitualVerQuePasoDimsEverythingButTheSidebar() {
        val old = listOf("", dayHeading(LocalDate.of(2026, 12, 1)), "- [ ] vieja")
        val viewModel = rule.launchApp(folder, PaneLayout.TWO, glass = NoBlurGlassBackend, tasks = listOf("hoy"), after = old).viewModel
        rule.runOnUiThread { viewModel.openRitual() }
        rule.waitUntil(5_000) { rule.onAllNodesWithTag(RITUAL_CARD_TAG).fetchSemanticsNodes().isNotEmpty() }
        rule.runOnUiThread {
            val discarded = DiscardInfo(AttemptedAction(ActionKind.CANCEL, "- [ ] vieja"), listOf("- [ ] vieja"), null, DiscardReason.TARGET_CHANGED)
            viewModel.handle(UseCaseResult.Warn(discarded))
            viewModel.showMessage("Un aviso")
        }
        rule.waitForIdle()
        val pane = bounds(rule.onNodeWithTag(CONTENT_PANE_TAG))
        val places = mapOf(
            "the banner" to bounds(rule.onNodeWithText(DISCARD_BANNER_TEXT)),
            "Salir" to bounds(rule.onNodeWithText("Salir")),
            "the card" to bounds(rule.onNodeWithTag(RITUAL_CARD_TAG)),
            "a button" to bounds(rule.onNodeWithText("Migrar")),
            "the notice" to bounds(rule.onNodeWithText("Un aviso")),
        )
        val sidebar = sidebar()
        val before = pixels()

        rule.onNodeWithText(ACTION_WHAT_HAPPENED).performClick()
        rule.waitForIdle()
        val panel = checkNotNull(rule.surfaceBounds(ACTION_WHAT_HAPPENED))
        val open = pixels()
        val (under, over) = places.entries.partition { it.value.overlaps(panel) }
        over.forEach { (what, place) -> assertOnlyDimmed(what, place, before, open, LIGHT) }
        assertEquals("what the panel covers a part of", setOf("a button", "the notice"), under.map { it.key }.toSet())
        assertDimmed("beside the panel", Rect(pane.left, panel.top, panel.left - 1f, pane.bottom), before, open, LIGHT)
        assertDimmed("on its other side", Rect(panel.right + 1f, panel.top, pane.right, pane.bottom), before, open, LIGHT)
        assertOnlyDimmed("the sidebar", sidebar, before, open, 1f)
        assertNotDimmed("the panel", panel, open)

        close()
        val closed = pixels()
        places.forEach { (what, place) -> assertOnlyDimmed("$what, closed,", place, before, closed, 1f) }
    }

    // ---- Surfaces of the test's own ----

    private var open by mutableStateOf(false)
    private var otherOpen by mutableStateOf(false)

    /** Something with sharp edges. */
    @Composable
    private fun Mark(modifier: Modifier) {
        Box(modifier.size(120.dp, 60.dp).background(Color.White)) {
            Box(Modifier.align(Alignment.Center).size(20.dp).background(Color.Black))
        }
    }

    /** A mark, and a surface over it that has another mark and can have [OTHER] over it. */
    @Composable
    private fun Own() {
        MorphHost {
            Box(Modifier.fillMaxSize().background(Color.White)) {
                Mark(Modifier.offset(40.dp, 30.dp).testTag(COVERED_TAG))
                Box(Modifier.align(Alignment.BottomEnd).morphSource(MorphKey.Plus).size(56.dp))
                MorphSurface(MorphKey.Plus, open, MorphKind.Panel, PANEL, onDismiss = { open = false }) {
                    Box(Modifier.fillMaxWidth().height(300.dp)) {
                        Mark(Modifier.offset(150.dp, 40.dp).testTag(IN_PANEL_TAG))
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

    @Test
    fun aSurfaceIsDimmedByTheOneOverItAndNotBlurred() {
        show()
        val covered = bounds(rule.onNodeWithTag(COVERED_TAG))
        val nothing = pixels()
        set { open = true }
        val inPanel = bounds(rule.onNodeWithTag(IN_PANEL_TAG))
        val one = pixels()
        assertOnlyDimmed("what is under the panel", covered, nothing, one, LIGHT)

        set { otherOpen = true }
        val two = pixels()
        assertOnlyDimmed("the panel under the other", inPanel, one, two, LIGHT)
        assertOnlyDimmed("what both cover", covered, nothing, two, LIGHT * LIGHT)

        set { otherOpen = false }
        val again = pixels()
        assertOnlyDimmed("the panel, alone again,", inPanel, one, again, 1f)
        assertOnlyDimmed("what it still covers", covered, nothing, again, LIGHT)
    }

    @Test
    fun withReduceMotionItTakesTheFade() {
        show(reduceMotion = true)
        val at = Offset(20f, 20f)
        fun light(): Float = Color(windowPixels(rule.activity).getPixel(at.x.toInt(), at.y.toInt())).green
        fun assertTakesTheFade(what: String, flight: List<Float>, to: Float) {
            val frames = flight.count { it > LIGHT + 0.01f && it < 0.99f }
            val fade = MotionTokens.FADE_REDUCED_MS / FRAME_MS
            assertTrue("$what takes 150 ms: $flight", frames in fade - 3..fade + 2)
            assertEquals("$what: $flight", to, flight.last(), 0.01f)
        }

        assertTakesTheFade("the opening", rule.eachFrame(change = { rule.runOnUiThread { open = true } }) { light() }, LIGHT)
        assertTakesTheFade("the close", rule.eachFrame(change = { rule.runOnUiThread { open = false } }) { light() }, 1f)
    }

    @Test
    fun theValuesTheUserChoseOnTheFold() {
        assertEquals("the short scale (ADR-238)", 0.92f, MorphTokens.FADE_SCALE, 0f)
    }
}
