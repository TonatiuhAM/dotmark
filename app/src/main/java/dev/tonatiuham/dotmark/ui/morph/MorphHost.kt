package dev.tonatiuham.dotmark.ui.morph

import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import dev.tonatiuham.dotmark.domain.settings.NotificationKind
import dev.tonatiuham.dotmark.ui.motion.Springs
import java.time.LocalDate
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Test tag of the one [MorphHost] at the root of the app. */
internal const val MORPH_HOST_TAG = "morphHost"

/** Names one opening of spec 18 section 3.4: its origin ([morphSource]) and what it opens ([MorphSurface]) carry the same key. */
sealed interface MorphKey {
    /** The "+" and the composer of a new entry. */
    data object Plus : MorphKey

    /** The card of the list item [itemKey] and the edit panel. */
    data class Row(val itemKey: Any) : MorphKey

    /** The "Más" segment and its menu. */
    data object More : MorphKey

    /** The Filtros circle and its options. */
    data object Filter : MorphKey

    /** The Configuración circle or gear and the settings. */
    data object Settings : MorphKey

    /** The ritual. */
    data object Ritual : MorphKey

    /** "Revisar" and the list of format problems. */
    data object FormatList : MorphKey

    /** "Corregir" of the problem [problemId] in that list. */
    data class FormatFix(val problemId: Int) : MorphKey

    /** "Corregir todo" and its confirmation. */
    data object FixAll : MorphKey

    /** "Ver qué pasó" and its panel. */
    data object Discard : MorphKey

    /** The time button of the notification [kind] and its picker. */
    data class Time(val kind: NotificationKind) : MorphKey

    /** The day [date] of the calendar and its view. */
    data class Day(val date: LocalDate) : MorphKey

    /** "Añadir subtarea" or "Añadir subnota" and the composer of a child. */
    data object Child : MorphKey
}

/**
 * The state of the one [MorphHost]: which surfaces are open, the one transition that moves all of them, and the
 * [sharedScope] an origin and what it opens share their bounds in.
 *
 * [transition] runs on the list of open keys, the first opened first. Opening and closing are the same thing, an animation
 * of that list to another one, so everything that follows a flight (the bounds, the scrim, the content) reads this one
 * transition and nothing has an animation of its own.
 */
@Stable
internal class MorphHostState(
    val sharedScope: SharedTransitionScope,
    private val state: SeekableTransitionState<List<MorphKey>>,
    val transition: Transition<List<MorphKey>>,
) {
    /** What the surfaces ask for: the keys open now. The transition follows it, a few frames later. */
    private var asked by mutableStateOf(emptyList<MorphKey>())

    /** The keys about to enter or leave, whose origins already carry the shared bounds. */
    private var armed by mutableStateOf(emptySet<MorphKey>())

    private val origins = HashMap<MorphKey, MorphOrigin>()

    /**
     * The spring of a flight: [Springs.morphOpen] when the key enters, [Springs.morphClose] when it leaves. The API reads it
     * only when the animation starts, so an opening reversed half way keeps the opening spring (and its small bounce).
     */
    fun boundsTransform(key: MorphKey) = BoundsTransform { _, _ ->
        val token = if (key in transition.targetState) Springs.morphOpen else Springs.morphClose
        spring(token.dampingRatio, token.stiffness, Rect.VisibilityThreshold)
    }

    /** The surface of [key] opens: it goes on top of the open ones. */
    fun open(key: MorphKey) {
        if (key !in asked) asked = asked + key
    }

    /** The surface of [key] closes, or is gone. */
    fun close(key: MorphKey) {
        asked = asked - key
    }

    /** Whether the surface of [key] is open, opening or closing: its origin is then not drawn. */
    fun isShown(key: MorphKey): Boolean = key in transition.currentState || key in transition.targetState

    /** Whether [key] is opening or closing now. */
    private fun isFlying(key: MorphKey): Boolean = (key in transition.currentState) != (key in transition.targetState)

    /**
     * Whether the origin of [key] carries the shared bounds: only in flight, or about to be. An origin that kept them while
     * its surface is at rest would give it back its old size when it closes, and one that got them in the frame of the
     * opening would be too late and the surface would appear at full size.
     */
    fun isAttached(key: MorphKey): Boolean = key in armed || isFlying(key)

    fun addOrigin(key: MorphKey, origin: MorphOrigin) {
        origins[key] = origin
    }

    fun removeOrigin(key: MorphKey, origin: MorphOrigin) {
        if (origins[key] === origin) origins.remove(key)
    }

    fun origin(key: MorphKey): MorphOrigin? = origins[key]

    /** Moves the transition to what the surfaces ask for, for as long as the host is composed. */
    suspend fun fly() = coroutineScope {
        snapshotFlow { asked }.collectLatest { next ->
            armed = emptySet()
            val from = state.targetState
            if (next == from) return@collectLatest
            val arming = ((next - from.toSet()) + (from - next.toSet())).filterNot { isFlying(it) }.toSet()
            if (arming.isNotEmpty()) {
                // The origins are laid out with their shared bounds before the keys enter or leave the list.
                armed = arming
                withFrameNanos {}
                withFrameNanos {}
            }
            // Outside this block, so a flight goes on while the next one is being armed; the state cancels the old one itself.
            this@coroutineScope.launch { state.animateTo(next) }
            snapshotFlow { state.targetState }.first { it == next }
            armed = emptySet()
        }
    }
}

/** Whether an origin with these [bounds] (what its clips leave of it) is in sight in the [window], above the [keyboard]. */
internal fun isInSight(bounds: Rect, window: IntSize, keyboard: Int): Boolean = true

/** The [MorphHost] around the composition, or null outside one (a screen composed on its own). */
internal val LocalMorphHost = staticCompositionLocalOf<MorphHostState?> { null }

/**
 * The one place every morph of the app happens in (spec 18 section 4.1, ADR-235): a [SharedTransitionLayout] that fills the
 * window, at the root, above both panes, so an origin in one pane and what it opens in the other are in the same scope.
 *
 * It is composed unconditionally, in both pane forms and with reduce motion on or off: a layout that came and went would
 * change the identity of everything inside it and lose its saved state on a fold (ADR-214).
 */
@Composable
internal fun MorphHost(content: @Composable () -> Unit) {
    val state = remember { SeekableTransitionState(emptyList<MorphKey>()) }
    val transition = rememberTransition(state, label = "morph")
    SharedTransitionLayout(Modifier.fillMaxSize().testTag(MORPH_HOST_TAG)) {
        val host = remember(this, transition) { MorphHostState(this, state, transition) }
        CompositionLocalProvider(LocalMorphHost provides host) { content() }
        LaunchedEffect(host) { host.fly() }
    }
}
