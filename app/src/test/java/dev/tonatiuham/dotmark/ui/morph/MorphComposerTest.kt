package dev.tonatiuham.dotmark.ui.morph

import android.graphics.Bitmap
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.domain.settings.Accent
import dev.tonatiuham.dotmark.ui.glass.GlassBackend
import dev.tonatiuham.dotmark.ui.glass.GlassLevel
import dev.tonatiuham.dotmark.ui.glass.GlassParams
import dev.tonatiuham.dotmark.ui.glass.GlassSource
import dev.tonatiuham.dotmark.ui.layout.CONTENT_PANE_TAG
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.layout.SHELL_LIST_TAG
import dev.tonatiuham.dotmark.ui.nav.SECTION_CAPSULE_TAG
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_TEXT_TAG
import dev.tonatiuham.dotmark.ui.sheets.ComposerMode
import dev.tonatiuham.dotmark.ui.sheets.EntryComposer
import dev.tonatiuham.dotmark.ui.sheets.SHEET_SCRIM_TAG
import dev.tonatiuham.dotmark.ui.theme.dotmarkColors
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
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
private const val COMPOSER = "Agregar tarea"
private const val PLUS = "Agregar"
private val SHEET_GLASS = Color.Green

/**
 * The "+" becomes the composer and goes back to being the "+" in the real app (spec 18 §3.4 row 1, MORPH-02, 03, 06, 07, 19
 * and 20), on one and on two panes and with both hands, read frame by frame with the clock paused.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MorphComposerTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private fun launch(layout: PaneLayout = PaneLayout.ONE, leftHanded: Boolean = false) = rule.launchApp(folder, layout, leftHanded)

    private fun count(tag: String): Int = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    private fun tagged(tag: String): Rect = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun described(description: String): Rect = rule.onNodeWithContentDescription(description).fetchSemanticsNode().boundsInRoot

    private fun tapPlus() {
        rule.onNodeWithContentDescription(PLUS).performClick()
    }

    /** A tap on the scrim, clear of the composer at the bottom. */
    private fun tapScrim() {
        rule.onNodeWithTag(SHEET_SCRIM_TAG).performTouchInput {
            down(topCenter)
            up()
        }
    }

    /** What is around the "+": the list, and on one pane the capsule and the two circles. */
    private fun surroundings(): Map<String, Rect> = buildMap {
        put("the list", tagged(SHELL_LIST_TAG))
        if (count(SECTION_CAPSULE_TAG) == 0) return@buildMap
        put("the capsule", tagged(SECTION_CAPSULE_TAG))
        for (circle in listOf("Configuración", "Filtros")) put(circle, described(circle))
    }

    private class Frame(val surface: Rect?, val surroundings: Map<String, Rect>)

    private fun flight(change: () -> Unit): List<Frame> =
        rule.eachFrame(change = change) { Frame(rule.surfaceBounds(COMPOSER), surroundings()) }

    private fun assertTheComposerIsThePlus() {
        val plus = described(PLUS)
        val around = surroundings()
        val pane = tagged(CONTENT_PANE_TAG)

        val opening = flight { tapPlus() }

        val rest = checkNotNull(rule.surfaceBounds(COMPOSER))
        val opened = opening.mapNotNull { it.surface }
        assertBounds("the first frame of the opening is the +", plus, opened.first())
        assertBounds("the last frame of the opening is the composer", rest, opened.last())
        assertEquals("the composer has the width of the pane", pane.width, rest.width, 1f)
        assertEquals("the composer is docked at the bottom", pane.bottom, rest.bottom, 1f)
        assertEquals("there is one surface", 1, rule.onAllNodes(hasPaneTitle(COMPOSER)).fetchSemanticsNodes().size)

        val closing = flight { tapScrim() }

        val closed = closing.mapNotNull { it.surface }
        assertBounds("the close starts on the composer", rest, closed.first())
        assertBounds("the last frame of the close is the +", plus, closed.last())
        assertNull("the composer is gone", rule.surfaceBounds(COMPOSER))
        assertBounds("the + is back in its place", plus, described(PLUS))
        assertEquals("there is one +", 1, rule.onAllNodesWithContentDescription(PLUS).fetchSemanticsNodes().size)
        assertTrue("something is around the +", around.isNotEmpty())
        (opening + closing).forEachIndexed { i, frame ->
            around.forEach { (name, bounds) -> assertBounds("$name in frame $i", bounds, frame.surroundings.getValue(name)) }
        }
    }

    @Test
    @Config(qualifiers = OUTER_SCREEN)
    fun thePlusBecomesTheComposerAndComesBackOnOnePane() {
        launch()
        assertTheComposerIsThePlus()
    }

    @Test
    @Config(qualifiers = OUTER_SCREEN)
    fun thePlusBecomesTheComposerAndComesBackOnOnePaneLeftHanded() {
        launch(leftHanded = true)
        assertTheComposerIsThePlus()
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun thePlusBecomesTheComposerAndComesBackOnTwoPanes() {
        launch(PaneLayout.TWO)
        assertTheComposerIsThePlus()
    }

    @Test
    @Config(qualifiers = INNER_SCREEN)
    fun thePlusBecomesTheComposerAndComesBackOnTwoPanesLeftHanded() {
        launch(PaneLayout.TWO, leftHanded = true)
        assertTheComposerIsThePlus()
    }

    /** Glass that can be told in a picture: a flat colour for each level, in the surface's own outline. */
    private object FlatGlass : GlassBackend {
        @Composable
        override fun rememberSource(): GlassSource = remember { GlassSource() }

        override fun Modifier.glassSource(source: GlassSource): Modifier = this

        override fun Modifier.glassSurface(source: GlassSource, params: GlassParams): Modifier =
            clip(params.shape).background(if (params.blur == GlassLevel.SHEET.blur) SHEET_GLASS else Color.Blue)
    }

    /** One frame: where the composer is, how far it has got ([progress] 0 on the "+", 1 at its own size) and its picture. */
    private class Shot(val surface: Rect, val progress: Float, val pixels: Bitmap) {
        fun at(x: Float, y: Float): Color = Color(pixels.getPixel(x.toInt(), y.toInt()))
    }

    /** Runs [change] and reads every frame that shows the composer with [read]. [plus] is where the "+" is. */
    private fun <T> shots(plus: Rect, change: () -> Unit, read: (Shot) -> T): List<T> {
        val width = tagged(CONTENT_PANE_TAG).width
        return rule.eachFrame(frames = 40, change = change) {
            rule.surfaceBounds(COMPOSER)?.let { surface ->
                read(Shot(surface, (surface.width - plus.width) / (width - plus.width), windowPixels(rule.activity)))
            }
        }.filterNotNull()
    }

    /** How far [a] is from [b], as the channel that changes most. */
    private fun contrast(a: Color, b: Color): Float =
        maxOf(abs(a.red - b.red), abs(a.green - b.green), abs(a.blue - b.blue))

    /** [part] of [b] over [a], as the canvas blends them. */
    private fun mix(a: Color, b: Color, part: Float): Color = b.copy(alpha = part.coerceIn(0f, 1f)).compositeOver(a)

    /** Whether something is drawn inside the surface of [shot], away from its corners and from the icon on [plus]. */
    private fun hasContent(shot: Shot, plus: Rect): Boolean {
        val icon = Rect(plus.center, 20f)
        val corners = 30
        val seen = HashSet<Color>()
        for (x in (shot.surface.left.toInt() + corners)..(shot.surface.right.toInt() - corners) step 3) {
            for (y in (shot.surface.top.toInt() + 2)..(shot.surface.bottom.toInt() - 2) step 3) {
                if (!icon.contains(Offset(x.toFloat(), y.toFloat()))) seen += shot.at(x.toFloat(), y.toFloat())
            }
        }
        return seen.size > 1
    }

    /** How much the "+" of the icon stands out at [degrees] of the right arm, 5 dp from the centre of [plus]. */
    private fun arm(shot: Shot, plus: Rect, degrees: Int): Float {
        val radius = with(rule.density) { 5.dp.toPx() }
        val angle = Math.toRadians(degrees.toDouble())
        val beside = shot.at(plus.center.x, plus.center.y - with(rule.density) { 17.dp.toPx() })
        val arm = shot.at(plus.center.x + radius * cos(angle).toFloat(), plus.center.y + radius * sin(angle).toFloat())
        return contrast(arm, beside)
    }

    @Test
    fun theContentAppearsFromHalfTheExpansion() {
        assertEquals(0f, MorphTokens.contentAlpha(0f), 0f)
        assertEquals(0f, MorphTokens.contentAlpha(0.5f), 0f)
        assertEquals(0.5f, MorphTokens.contentAlpha(0.75f), 0.001f)
        assertEquals(1f, MorphTokens.contentAlpha(1f), 0f)
        assertEquals("the bounce", 1f, MorphTokens.contentAlpha(1.02f), 0f)
        assertEquals("before the first layout", 0f, MorphTokens.contentAlpha(-0.2f), 0f)
    }

    /** At rest the surface draws nothing of the "+": it has gone by the time the content starts to appear. */
    @Test
    fun theFaceOfTheOriginIsGoneByHalfTheExpansion() {
        assertEquals(1f, MorphTokens.faceAlpha(0f), 0f)
        assertEquals(0.5f, MorphTokens.faceAlpha(0.25f), 0.001f)
        listOf(0.5f, 0.75f, 1f, 1.02f).forEach { assertEquals("at $it", 0f, MorphTokens.faceAlpha(it), 0f) }
    }

    @Test
    @Config(qualifiers = OUTER_SCREEN)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theComposersContentIsNotDrawnUnderHalfWay() {
        rule.launchApp(folder, glass = FlatGlass)
        val plus = described(PLUS)

        val opening = shots(plus, ::tapPlus) { it.progress to hasContent(it, plus) }
        val closing = shots(plus, ::tapScrim) { it.progress to hasContent(it, plus) }

        assertTrue("there are frames on both sides", opening.any { it.first in 0.2f..0.5f } && closing.any { it.first in 0.2f..0.5f })
        (opening + closing).filter { it.first < 0.5f }.forEach { (progress, drawn) -> assertFalse("content at $progress", drawn) }
        assertTrue("the content is drawn at rest", opening.last().second)
        assertTrue("the content is drawn when the close starts", closing.first().second)
    }

    @Test
    @Config(qualifiers = "$OUTER_SCREEN-xhdpi")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theIconTurnsAndFadesInsideTheSurfaceAndTheButtonIsBackAfter() {
        rule.launchApp(folder, glass = FlatGlass)
        val plus = described(PLUS)
        class Icon(val progress: Float, val degrees: Int, val strength: Float)
        fun icon(shot: Shot): Icon {
            // The four arms are 90 degrees apart and some degrees wide: the middle of the only one in this quarter.
            val strengths = (-30..59).associateWith { arm(shot, plus, it) }
            val strength = strengths.values.max()
            return Icon(shot.progress, strengths.filterValues { it >= strength * 0.8f }.keys.average().toInt(), strength)
        }

        val opening = shots(plus, ::tapPlus, ::icon).filter { it.progress < 0.5f }

        assertTrue("it starts straight: ${opening.first().degrees}", opening.first().degrees in -5..5)
        assertTrue("it starts whole: ${opening.first().strength}", opening.first().strength > 0.3f)
        opening.forEach { assertTrue("${it.degrees} degrees at ${it.progress}", it.degrees in -6..51) }
        assertTrue("it turns", opening.last { it.strength > 0.1f }.degrees >= 15)
        opening.zipWithNext { a, b -> assertTrue("it fades", b.strength <= a.strength + 0.03f) }
        assertTrue("it has faded by the half", opening.last().strength < opening.first().strength / 2)

        rule.eachFrame(change = ::tapScrim) { }
        assertBounds("the + is the button again", plus, described(PLUS))
        tapPlus()
        rule.waitForIdle()
        assertNotNull("and it takes a tap", rule.surfaceBounds(COMPOSER))
    }

    @Test
    @Config(qualifiers = OUTER_SCREEN)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theScrimDarkensWithTheOpeningAndClearsWithTheClose() {
        rule.launchApp(folder, glass = FlatGlass)
        val plus = described(PLUS)
        val corner = tagged(CONTENT_PANE_TAG).let { Offset(it.left + 2f, it.top + 2f) }
        val clear = Color(windowPixels(rule.activity).getPixel(corner.x.toInt(), corner.y.toInt()))
        fun dark(shot: Shot): Float = 1f - shot.at(corner.x, corner.y).blue / clear.blue

        val opening = shots(plus, ::tapPlus, ::dark)
        opening.zipWithNext { a, b -> assertTrue("it only darkens: $opening", b >= a - 0.02f) }
        assertEquals("the darkness at rest", 0.32f, opening.last(), 0.02f)
        assertTrue("it darkens with the flight: $opening", opening.distinct().count { it in 0.04f..0.28f } >= 3)

        rule.onNodeWithTag(SHEET_SCRIM_TAG)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(SemanticsMatcher("says Cerrar") { it.config.getOrNull(SemanticsActions.OnClick)?.label == "Cerrar" })

        val closing = shots(plus, ::tapScrim, ::dark)
        closing.zipWithNext { a, b -> assertTrue("it only clears: $closing", b <= a + 0.02f) }
        assertTrue("it clears with the flight: $closing", closing.distinct().count { it in 0.04f..0.28f } >= 3)
        assertEquals("there is no scrim after", 0, count(SHEET_SCRIM_TAG))
        val after = Color(windowPixels(rule.activity).getPixel(corner.x.toInt(), corner.y.toInt()))
        assertEquals("nor any darkness", clear, after)
    }

    /** The surface keeps its glass in flight (MORPH-20): the backend draws it at the sheet level, only tinted as the "+" was. */
    @Test
    @Config(qualifiers = OUTER_SCREEN)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theSurfaceIsSheetGlassInEveryFrame() {
        rule.launchApp(folder, glass = FlatGlass)
        val plus = described(PLUS)
        val accent = dotmarkColors(dark = true, accent = Accent.MAUVE).accent
        fun glass(shot: Shot): Float {
            val color = shot.at(shot.surface.left + 6f, shot.surface.center.y)
            val tint = color.red / accent.red
            assertTrue("$color at ${shot.progress} is not sheet glass", contrast(color, mix(SHEET_GLASS, accent, tint)) < 0.03f)
            return tint
        }

        val opening = shots(plus, ::tapPlus, ::glass)
        val closing = shots(plus, ::tapScrim, ::glass)

        assertEquals("no accent at rest", 0f, opening.last(), 0.01f)
        assertTrue("the accent of the + at its size: ${opening.first()} and ${closing.last()}", minOf(opening.first(), closing.last()) > 0.5f)
    }

    private fun isFocused(): Boolean =
        rule.onAllNodesWithTag(COMPOSER_TEXT_TAG).fetchSemanticsNodes().singleOrNull()
            ?.config?.getOrNull(SemanticsProperties.Focused) == true

    @Test
    @Config(qualifiers = OUTER_SCREEN)
    fun theTextFieldTakesTheFocusAfterMostOfTheFlight() {
        launch()
        val plus = described(PLUS)
        val width = tagged(CONTENT_PANE_TAG).width

        val opening = rule.eachFrame(change = ::tapPlus) {
            rule.surfaceBounds(COMPOSER)?.let { (it.width - plus.width) / (width - plus.width) to isFocused() }
        }.filterNotNull()

        assertTrue("there are frames before", opening.any { it.first in 0.1f..0.6f })
        opening.filter { it.first < 0.6f }.forEach { (progress, focused) -> assertFalse("focused at $progress", focused) }
        assertTrue("the composer ends focused", isFocused())
    }

    @Test
    @Config(qualifiers = OUTER_SCREEN)
    fun withNoMorphTheTextFieldTakesTheFocusAtOnce() {
        Settings.Global.putFloat(rule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        launch()

        val opening = rule.eachFrame(change = ::tapPlus) { if (rule.surfaceBounds(COMPOSER) == null) null else isFocused() }.filterNotNull()

        assertTrue("focused at ${opening.indexOf(true)}", opening.indexOf(true) in 0..2)
    }

    @Test
    fun withNoHostTheTextFieldTakesTheFocusAtOnce() {
        rule.mainClock.autoAdvance = false
        rule.setContent { EntryComposer(ComposerMode.NEW, emptyList(), busy = false, onConfirm = { _, _, _ -> }, onDismiss = {}) }
        repeat(3) { rule.mainClock.advanceTimeByFrame() }
        assertTrue("focused", isFocused())
    }
}
