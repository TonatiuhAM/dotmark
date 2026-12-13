package dev.tonatiuham.dotmark.ui.glass

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.shadow.ShadowContext
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.collection.MutableScatterMap
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.ui.morph.windowPixels
import dev.tonatiuham.dotmark.ui.theme.GlassTokens
import dev.tonatiuham.dotmark.ui.theme.Radii
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** `glass.shadow` drawn by [glassShadow] (ADR-257 (h), review CR-01): what `dropShadow` draws, keeping one size only. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GlassShadowTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    /** Sizes a surface goes through in a flight: from a 52 dp circle to a popover, and odd fractions of a pixel. */
    private val sizes = listOf(
        DpSize(52.dp, 52.dp), DpSize(61.3.dp, 70.7.dp), DpSize(120.5.dp, 96.25.dp), DpSize(203.dp, 180.6.dp),
        DpSize(280.dp, 312.dp), DpSize(300.4.dp, 420.1.dp),
    )

    /** The window at each of [sizes], with the shadow of `dropShadow` and then with that of [glassShadow]. */
    private fun pixels(shape: Shape, shadow: Shadow): Pair<List<IntArray>, List<IntArray>> {
        var size by mutableStateOf(sizes.first())
        var ours by mutableStateOf(false)
        rule.setContent {
            Box(Modifier.fillMaxSize()) {
                val drawn = if (ours) Modifier.glassShadow(shape, shadow) else Modifier.dropShadow(shape, shadow)
                Box(Modifier.padding(40.dp).size(size).then(drawn))
            }
        }
        fun all() = sizes.map {
            size = it
            rule.waitForIdle()
            val bitmap: Bitmap = windowPixels(rule.activity)
            IntArray(bitmap.width * bitmap.height).also { all -> bitmap.getPixels(all, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height) }
        }
        val theirs = all()
        ours = true
        return theirs to all()
    }

    private fun assertSameAsDropShadow(shape: Shape, alpha: Float) {
        val shadow = Shadow(radius = GlassTokens.shadowElevation, color = Color.Black, alpha = alpha)
        val (theirs, ours) = pixels(shape, shadow)
        theirs.zip(ours).forEachIndexed { i, (expected, actual) ->
            assertTrue("something is drawn at ${sizes[i]}", expected.any { it != expected.first() })
            assertEquals("the pixels that differ at ${sizes[i]}", 0, expected.indices.count { expected[it] != actual[it] })
        }
    }

    @Test
    fun itDrawsWhatDropShadowDrawsInTheDarkTheme() = assertSameAsDropShadow(RoundedCornerShape(Radii.surface), GlassTokens.shadowAlphaDark)

    @Test
    fun itDrawsWhatDropShadowDrawsInTheLightTheme() = assertSameAsDropShadow(RoundedCornerShape(Radii.surface), GlassTokens.shadowAlphaLight)

    @Test
    fun itDrawsWhatDropShadowDrawsInACircle() = assertSameAsDropShadow(CircleShape, GlassTokens.shadowAlphaDark)

    /** The shadows in the cache of [context]: those `ShadowContext` keeps, a bitmap each. */
    private fun cached(context: ShadowContext): Int {
        val cache = context.javaClass.getDeclaredField("dropShadowCache").apply { isAccessible = true }.get(context)
        return (cache as MutableScatterMap<*, *>?)?.size ?: 0
    }

    @Test
    fun itKeepsTheShadowOfOneSizeOnly() {
        val shadows = OneShadow()
        val shadow = Shadow(radius = GlassTokens.shadowElevation, color = Color.Black, alpha = GlassTokens.shadowAlphaDark)
        val shape = RoundedCornerShape(Radii.surface)
        val density = Density(2.625f)
        val before = OneShadow.keptShadows
        val painter = shadows.context.createDropShadowPainter(shape, shadow)
        val canvas = Canvas(ImageBitmap(800, 800))
        fun drawAt(size: Size) {
            shadows.keepOnly(shape, size, LayoutDirection.Ltr, density.density, shadow)
            CanvasDrawScope().draw(density, LayoutDirection.Ltr, canvas, size) { with(painter) { draw(size) } }
        }
        drawAt(Size(100f, 100f))
        drawAt(Size(100f, 100f))
        assertEquals("one shadow for one size", 1, cached(shadows.context))
        for (i in 1..200) drawAt(Size(100f + i, 100f + i / 2f))
        assertEquals("one shadow after 200 sizes", 1, cached(shadows.context))
        assertEquals("and it counts one", before + 1, OneShadow.keptShadows)
        shadows.release()
        assertEquals("none once released", 0, cached(shadows.context))
        assertEquals("and it counts none", before, OneShadow.keptShadows)
    }
}
