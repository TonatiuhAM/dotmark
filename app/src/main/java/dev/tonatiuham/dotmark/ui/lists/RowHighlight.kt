package dev.tonatiuham.dotmark.ui.lists

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import dev.tonatiuham.dotmark.ui.motion.FullSpeed
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.theme.DotmarkColors
import kotlinx.coroutines.withContext

/** Test semantics: the key of the list item whose fill flashes, on that item, while its flash runs. */
internal val HighlightedRow = SemanticsPropertyKey<String>("HighlightedRow")
internal var SemanticsPropertyReceiver.highlightedRow by HighlightedRow

/** How long the highlight stays between its two fades (UI-SPEC P-10). */
internal const val HIGHLIGHT_HOLD_MS = 600

/**
 * The highlight of a task opened from the widget (spec 01 §8 "Resaltar una tarea", spec 12 §3, D-10): the fill of one list
 * item goes from `surface` to `selection` over `surface` in `motion.fade`, stays [HIGHLIGHT_HOLD_MS] and goes back in
 * `motion.fade`; with reduce motion both fades are `motion.fade.reduced` and the hold is the same. It runs once per [start],
 * and a new [start] replaces a flash that is running: its row goes back to its own fill at once. There is no haptic
 * (spec 01 §8). Every other row's fill is [Color.Unspecified], which leaves it as it is.
 */
@Stable
internal class RowHighlight {
    /** The flash that runs or is about to, or null. */
    var flash: Flash? by mutableStateOf(null)
        private set

    /** Flashes the list item with the key [item], once. */
    fun start(item: String) {
        flash = Flash(item)
    }

    /** The fill of the list item with the key [item]: the flash on it while it runs, otherwise [Color.Unspecified]. */
    fun fillOf(item: String, colors: DotmarkColors): Color {
        val shown = flash?.takeIf { it.item == item && it.running } ?: return Color.Unspecified
        return lerp(colors.surface, colors.selection.compositeOver(colors.surface), shown.strength)
    }

    /** Forgets [done], once it has run, unless a newer flash replaced it. */
    fun finished(done: Flash) {
        if (flash === done) flash = null
    }

    /** One flash on the item [item]; its timeline is in milliseconds from its first frame. */
    @Stable
    internal class Flash(val item: String) {
        private val elapsed = Animatable(0f)
        private var started by mutableStateOf(false)
        private var fade by mutableStateOf(MotionTokens.FADE_MS)
        private val total get() = fade + HIGHLIGHT_HOLD_MS + fade

        /** From its first frame to the frame its fill is back. */
        val running: Boolean get() = started && elapsed.value < total

        /** How far the fill is from `surface` toward `selection` over it: 0 to 1, up in [fade], held, down in [fade]. */
        val strength: Float
            get() {
                val t = elapsed.value
                val value = when {
                    t < fade -> t / fade
                    t < fade + HIGHLIGHT_HOLD_MS -> 1f
                    else -> (total - t) / fade
                }
                return value.coerceIn(0f, 1f)
            }

        /**
         * The fade in, the hold and the fade out as one timeline, so the three take exactly their tokens on the frame clock.
         * With reduce motion the system's animations are off and Compose would end it at once: it runs at full speed, as
         * every `motion.fade.reduced` of the app does.
         */
        suspend fun run(reduceMotion: Boolean) {
            fade = if (reduceMotion) MotionTokens.FADE_REDUCED_MS else MotionTokens.FADE_MS
            val length = total
            withContext(FullSpeed) {
                elapsed.animateTo(length.toFloat(), tween(durationMillis = length, easing = LinearEasing)) { started = true }
            }
        }
    }
}

/** A [RowHighlight] for a list, and the effect that runs each of its flashes. */
@Composable
internal fun rememberRowHighlight(): RowHighlight {
    val highlight = remember { RowHighlight() }
    val reduceMotion = LocalReduceMotion.current
    val flash = highlight.flash
    LaunchedEffect(flash) {
        if (flash != null) {
            flash.run(reduceMotion)
            highlight.finished(flash)
        }
    }
    return highlight
}
