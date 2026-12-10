package dev.tonatiuham.dotmark.ui.morph

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.sheets.SHEET_SCRIM_TAG
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val PANEL = "Panel de prueba"
private const val COMPOSER = "Agregar tarea"

/** The device with its animations off, which is what turns reduce motion on: Compose runs every animation at scale 0. */
private object NoAnimations : MotionDurationScale {
    override val scaleFactor: Float get() = 0f
}

/**
 * Reduce motion (spec 18 §4.3, MORPH-23): every opening and closing is the 150 ms fade, with no change of position, size or
 * radius and no shared bounds. It runs as on the phone, with the animations of the system off.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class MorphReduceMotionTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>(effectContext = NoAnimations)
    @get:Rule val folder = TemporaryFolder()

    /** The frames of the 150 ms fade, with a few more for it to be asked for and to start. */
    private fun assertTakesTheFade(frames: Int) {
        val fade = MotionTokens.FADE_REDUCED_MS / FRAME_MS
        assertTrue("$frames frames", frames in fade..fade + 4)
    }

    private fun assertStill(flight: List<Rect>, rest: Rect) {
        assertTrue("there is a flight", flight.isNotEmpty())
        flight.forEachIndexed { i, bounds -> assertBounds("frame $i", rest, bounds, tolerance = 0.5f) }
    }

    @Test
    fun aSurfaceOnlyFadesAndNothingMoves() {
        var open by mutableStateOf(false)
        lateinit var host: MorphHostState
        rule.setContent {
            CompositionLocalProvider(LocalReduceMotion provides true) {
                MorphHost {
                    host = checkNotNull(LocalMorphHost.current)
                    Box(Modifier.fillMaxSize()) {
                        Box(Modifier.align(Alignment.BottomEnd).morphSource(MorphKey.Plus).size(56.dp))
                        MorphSurface(MorphKey.Plus, open, MorphKind.Panel, PANEL, onDismiss = {}) {
                            Box(Modifier.fillMaxWidth().height(200.dp))
                        }
                    }
                }
            }
        }
        class Frame(val surface: Rect?, val sharing: Boolean, val running: Boolean)
        fun flight(change: () -> Unit) = rule.eachFrame(change = { rule.runOnUiThread(change) }) {
            val running = host.transition.currentState != host.transition.targetState
            Frame(rule.surfaceBounds(PANEL), host.sharedScope.isTransitionActive, running)
        }

        val opening = flight { open = true }
        val rest = checkNotNull(rule.surfaceBounds(PANEL))
        val closing = flight { open = false }

        assertStill(opening.mapNotNull { it.surface }, rest)
        assertStill(closing.mapNotNull { it.surface }, rest)
        assertFalse("shared bounds with reduce motion", (opening + closing).any { it.sharing })
        assertTakesTheFade(opening.count { it.running })
        assertTakesTheFade(closing.count { it.running })
    }

    @Test
    fun theComposerOnlyFadesInTheApp() {
        Settings.Global.putFloat(rule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        rule.launchApp(folder)

        val opening = rule.eachFrame(change = { rule.onNodeWithContentDescription("Agregar").performClick() }) {
            rule.surfaceBounds(COMPOSER)
        }
        val rest = checkNotNull(rule.surfaceBounds(COMPOSER))
        val closing = rule.eachFrame(
            change = {
                rule.onNodeWithTag(SHEET_SCRIM_TAG).performTouchInput {
                    down(topCenter)
                    up()
                }
            },
        ) { rule.surfaceBounds(COMPOSER) }

        assertStill(opening.filterNotNull(), rest)
        assertStill(closing.filterNotNull(), rest)
        assertNull("the composer ends closed", closing.last())
        assertTakesTheFade(closing.filterNotNull().size)
    }
}
