package dev.tonatiuham.dotmark.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.hypot

/** ADR-266: the icon of the app, a notebook with a list, drawn whole under any mask and also in one colour. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AppIconTest {
    private val size = 432
    private val icon: AdaptiveIconDrawable by lazy {
        val app = RuntimeEnvironment.getApplication()
        app.getDrawable(app.applicationInfo.icon) as AdaptiveIconDrawable
    }

    private fun draw(layer: Drawable): Bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also {
        layer.setBounds(0, 0, size, size)
        layer.draw(Canvas(it))
    }

    /** The farthest drawn pixel from the centre, in dp of the 108 dp layer. */
    private fun reach(bitmap: Bitmap): Double {
        var farthest = 0.0
        for (y in 0 until size) for (x in 0 until size) {
            if (Color.alpha(bitmap.getPixel(x, y)) > 25) farthest = maxOf(farthest, hypot(x + 0.5 - size / 2, y + 0.5 - size / 2))
        }
        return farthest * 108 / size
    }

    @Test
    fun theDrawingFitsInTheCircleThatNoMaskCuts() {
        for (layer in listOf(icon.foreground, checkNotNull(icon.monochrome))) {
            val reach = reach(draw(layer))
            assertTrue("something is drawn and it ends at $reach dp", reach in 25.0..33.0)
        }
    }

    @Test
    fun theBackgroundIsOneOpaqueColour() {
        assertEquals(Color.parseColor("#313244"), (icon.background as ColorDrawable).color)
    }

    @Test
    fun theIconOfOneColourHasTheBandAndTheListAsHoles() {
        val drawn = draw(checkNotNull(icon.monochrome))
        fun alpha(x: Int, y: Int): Int { // in the coordinates of the drawing, 1932 wide and scaled 0.84 from its centre
            fun at(v: Int) = ((966 + (v - 966) * 0.84f) * size / 1932).toInt()
            return Color.alpha(drawn.getPixel(at(x), at(y)))
        }
        assertEquals("the cover", 255, alpha(960, 500))
        for ((name, x, y) in listOf(Triple("the band", 1236, 966), Triple("the dot", 693, 966), Triple("the line", 980, 966))) {
            assertEquals(name, 0, alpha(x, y))
        }
        assertEquals("the middle of the ring", 255, alpha(693, 1186))
    }
}
