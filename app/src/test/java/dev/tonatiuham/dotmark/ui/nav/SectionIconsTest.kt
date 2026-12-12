package dev.tonatiuham.dotmark.ui.nav

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.domain.settings.ThemeMode
import dev.tonatiuham.dotmark.ui.components.drawNoteIcon
import dev.tonatiuham.dotmark.ui.layout.IconSize
import dev.tonatiuham.dotmark.ui.layout.IconStroke
import dev.tonatiuham.dotmark.ui.layout.NavIconColors
import dev.tonatiuham.dotmark.ui.layout.drawNotasIcon
import dev.tonatiuham.dotmark.ui.layout.drawPendientesIcon
import dev.tonatiuham.dotmark.ui.layout.drawTerminadasIcon
import dev.tonatiuham.dotmark.ui.morph.windowPixels
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.math.hypot

/**
 * The section icons of the capsule (spec 17 §4.4, ADR-247): Pendientes is an empty circle, like a task's, also when
 * active; Notas is the note sheet with its corner folded that the edit panel already draws, never three lines, and filled
 * in accent when active; Terminadas is a circle with a check. They are drawn in the project (D13), so they are checked on
 * the pixels they draw.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SectionIconsTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val background = Color(0xFF000000)
    private val colors = NavIconColors(inactive = Color(0xFF00FF00), active = Color(0xFFFF0000), onActive = Color(0xFF0000FF))

    private fun draw(vararg icons: Pair<String, DrawScope.() -> Unit>) {
        rule.setContent {
            DotmarkTheme(themeMode = ThemeMode.DARK) {
                Box(Modifier.fillMaxSize().background(background)) {
                    Row(Modifier.padding(8.dp)) {
                        icons.forEach { (tag, icon) ->
                            Canvas(Modifier.padding(8.dp).size(IconSize).testTag(tag)) { icon() }
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
    }

    private fun place(tag: String): Rect = rule.onNode(hasTestTag(tag)).fetchSemanticsNode().boundsInRoot

    private fun near(a: Int, b: Color): Boolean {
        val c = Color(a)
        return abs(c.red - b.red) + abs(c.green - b.green) + abs(c.blue - b.blue) < 0.25f
    }

    /** The pixels of [tag]'s canvas, as (x, y) from its top left, that are painted in [ink]. */
    private fun inked(pixels: Bitmap, tag: String, ink: Color): Set<Pair<Int, Int>> {
        val r = place(tag)
        return (r.left.toInt() until r.right.toInt()).flatMap { x ->
            (r.top.toInt() until r.bottom.toInt()).filter { y -> near(pixels.getPixel(x, y), ink) }.map { y -> (x - r.left.toInt()) to (y - r.top.toInt()) }
        }.toSet()
    }

    private fun anyInk(pixels: Bitmap, tag: String): Set<Pair<Int, Int>> {
        val r = place(tag)
        return (r.left.toInt() until r.right.toInt()).flatMap { x ->
            (r.top.toInt() until r.bottom.toInt()).filter { y -> !near(pixels.getPixel(x, y), background) }.map { y -> (x - r.left.toInt()) to (y - r.top.toInt()) }
        }.toSet()
    }

    @Test
    fun pendientesIsAnEmptyCircleAlsoWhenActive() {
        draw(
            "off" to { drawPendientesIcon(colors, active = false) },
            "on" to { drawPendientesIcon(colors, active = true) },
        )
        val pixels = windowPixels(rule.activity)
        for (tag in listOf("off", "on")) {
            val side = place(tag).width
            val ink = anyInk(pixels, tag)
            val inside = ink.filter { (x, y) -> hypot(x - side / 2f, y - side / 2f) < side * 0.25f }
            assertTrue("$tag: nothing is drawn inside the circle: ${inside.size} pixels", inside.isEmpty())
            val ring = ink.filter { (x, y) -> abs(hypot(x - side / 2f, y - side / 2f) - side * 0.375f) < side * 0.08f }
            assertTrue("$tag: the ring is drawn: ${ring.size} pixels", ring.size > 40)
        }
        assertTrue("active, the ring is in accent", inked(pixels, "on", colors.active).size > 40)
    }

    @Test
    fun notasIsTheNoteSheetOfTheEditPanelNotThreeLines() {
        draw(
            "notas" to { drawNotasIcon(colors, active = false) },
            "note" to { drawNoteIcon(colors.inactive, IconStroke.toPx()) },
        )
        val pixels = windowPixels(rule.activity)
        val notas = inked(pixels, "notas", colors.inactive)
        val note = inked(pixels, "note", colors.inactive)
        assertTrue("the note sheet is drawn: ${note.size}", note.size > 60)
        val same = notas.intersect(note).size.toFloat() / note.union(notas).size
        assertTrue("Notas is drawn as the note sheet (overlap $same)", same > 0.9f)
        // A sheet has sides: its left edge is inked along most of its height, which three lines are not.
        val side = place("notas").height.toInt()
        val leftColumn = notas.filter { (x, _) -> x in (side * 0.12f).toInt()..(side * 0.2f).toInt() }.map { it.second }.toSet()
        assertTrue("the sheet's left side runs most of the height: ${leftColumn.size} of $side", leftColumn.size > side / 2)
    }

    @Test
    fun notasActiveIsTheSheetFilledInAccent() {
        draw("on" to { drawNotasIcon(colors, active = true) })
        val pixels = windowPixels(rule.activity)
        val side = place("on").width
        val accent = inked(pixels, "on", colors.active)
        assertTrue("most of the sheet is accent: ${accent.size} of ${side * side}", accent.size > side * side * 0.4f)
        assertTrue("its lines are in onAccent", inked(pixels, "on", colors.onActive).size > 10)
    }

    @Test
    fun terminadasIsACircleWithACheck() {
        draw(
            "off" to { drawTerminadasIcon(colors, active = false) },
            "on" to { drawTerminadasIcon(colors, active = true) },
        )
        val pixels = windowPixels(rule.activity)
        val side = place("off").width
        val off = inked(pixels, "off", colors.inactive)
        val ring = off.filter { (x, y) -> abs(hypot(x - side / 2f, y - side / 2f) - side * 0.4167f) < side * 0.08f }
        assertTrue("inactive, a ring: ${ring.size}", ring.size > 40)
        val check = off.filter { (x, y) -> abs(x - side * 0.45f) < side * 0.06f && abs(y - side * 0.64f) < side * 0.06f }
        assertTrue("inactive, with the check inside: ${check.size}", check.isNotEmpty())
        assertTrue("active, a disc in accent", inked(pixels, "on", colors.active).size > side * side * 0.4f)
        assertTrue("active, the check in onAccent", inked(pixels, "on", colors.onActive).isNotEmpty())
        assertEquals("the same size as the others", place("off").width, place("on").width, 0f)
    }
}
