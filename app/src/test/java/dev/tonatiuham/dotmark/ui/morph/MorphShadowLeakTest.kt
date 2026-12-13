package dev.tonatiuham.dotmark.ui.morph

import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.collection.MutableScatterMap
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import dev.tonatiuham.dotmark.ui.glass.OneShadow
import dev.tonatiuham.dotmark.ui.nav.SECTION_CAPSULE_TAG
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** How many times each anchored surface opens and closes. */
private const val FLIGHTS = 30

/** The frames of a flight that are drawn: more than any opening or closing takes. */
private const val FLIGHT_FRAMES = 40

/**
 * The shadow of an anchored surface in flight (review CR-01, ADR-257 (h)): «Más» and Filtros keep their `glass.shadow`
 * while they grow and shrink, and no shadow of a flight stays alive once it ends. On the Z Fold, ten openings of each left
 * 577 MB of native heap that nothing freed: the window's shadow cache kept a bitmap for every size a surface was drawn at.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MorphShadowLeakTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private lateinit var app: LaunchedApp

    /** Draws the window as the display would, which is when shadows are made. */
    private fun draw() {
        windowPixels(rule.activity)
    }

    /** Draws each frame of what [change] starts and returns the shadows kept in each. */
    private fun flight(change: () -> Unit): List<Int> = rule.eachFrame(frames = FLIGHT_FRAMES, change = change) {
        draw()
        keptShadows()
    }

    private fun openMore() = rule.onNode(hasContentDescription("Más") and hasAnyAncestor(hasTestTag(SECTION_CAPSULE_TAG))).performClick()

    private fun openFilter() = rule.onNodeWithContentDescription("Filtros").performClick()

    /** The shadows kept: those of the window's shadow cache, the one `Modifier.dropShadow` draws through, and the glass's. */
    private fun keptShadows(): Int = windowShadows() + OneShadow.keptShadows

    private fun windowShadows(): Int {
        val graphics = composeView(rule.activity.window.decorView)
            .let { it.javaClass.getMethod("getGraphicsContext").invoke(it) as GraphicsContext }
        val context = graphics.shadowContext
        val cache = context.javaClass.getDeclaredField("dropShadowCache").apply { isAccessible = true }.get(context)
        return (cache as MutableScatterMap<*, *>?)?.size ?: 0
    }

    private fun composeView(view: View): View {
        if (view.javaClass.name == "androidx.compose.ui.platform.AndroidComposeView") return view
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                runCatching { return composeView(view.getChildAt(i)) }
            }
        }
        error("no compose view under $view")
    }

    @Test
    fun noShadowOfAFlightStaysAlive() {
        app = rule.launchApp(folder, tasks = (1..30).map { "\$CASA: tarea $it" })
        draw()
        val atRest = keptShadows()

        val inFlight = buildList {
            repeat(FLIGHTS) {
                addAll(flight(::openMore))
                addAll(flight { rule.runOnUiThread { app.viewModel.closeMenu() } })
                addAll(flight(::openFilter))
                addAll(flight { rule.runOnUiThread { app.viewModel.closeFilter() } })
            }
        }
        draw()

        assertTrue("in flight, the surface keeps one shadow: at most ${atRest + 1}, ${inFlight.max()}", inFlight.max() <= atRest + 1)

        assertEquals("the shadows kept after $FLIGHTS flights of «Más» and Filtros", atRest, keptShadows())
    }
}
