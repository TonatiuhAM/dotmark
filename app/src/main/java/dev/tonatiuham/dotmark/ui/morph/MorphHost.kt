package dev.tonatiuham.dotmark.ui.morph

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toSize
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.domain.projection.ProblemKind
import dev.tonatiuham.dotmark.domain.settings.NotificationKind
import dev.tonatiuham.dotmark.ui.motion.FullSpeed
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.Springs
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Test tag of the one [MorphHost] at the root of the app. */
internal const val MORPH_HOST_TAG = "morphHost"

/** Names one opening of spec 18 section 3.4: its origin ([morphSource]) and what it opens ([MorphSurface]) carry the same key. */
sealed interface MorphKey {
    /** The "+" and the composer of a new entry. */
    data object Plus : MorphKey

    /** The card of the list item [itemKey] when it was tapped ([MorphCard]) and the edit panel. */
    data class Row(val itemKey: String) : MorphKey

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

    /** "Corregir" of the problem of [kind] on the [line] of the file, in that list, and what it opens. */
    data class FormatFix(val line: Int, val kind: ProblemKind) : MorphKey

    /** "Corregir todo" and its confirmation. */
    data object FixAll : MorphKey

    /** "Ver qué pasó" and its panel. */
    data object Discard : MorphKey

    /** The time button of the notification [kind] and its picker. */
    data class Time(val kind: NotificationKind) : MorphKey

    /** The day [date] of the calendar and its view. */
    data class Day(val date: LocalDate) : MorphKey

    /** "Añadir subtarea" or "Añadir subnota", by the [kind] of the child, and its composer. */
    data class Child(val kind: NewEntryKind) : MorphKey

    /** "Borrar" of the edit panel and its confirmation. */
    data object Delete : MorphKey

    /** The card of the list item [itemKey] that was held, and its menu "Opciones" (spec 06 §3.4.4, ADR-250 (c)). */
    data class Options(val itemKey: String) : MorphKey
}

/**
 * The card the edit panel comes out of and goes back to: that of the list item whose key in the list is [item]. [key] is
 * what they fly under. The two part when a write changes the key of the item, whose card goes on being the same one. A card
 * that is [gone] is still there to be seen, for a moment, but nothing goes back to it.
 */
@Immutable
internal data class MorphCard(val key: MorphKey.Row, val item: String, val gone: Boolean = false)

/** How one surface opens or closes. */
internal enum class MorphFlight {
    /** Out of its origin or back into it: the shared bounds, and nothing else. */
    Morph,

    /** At its final place: a fade with a short scale, or only the fade with reduce motion (spec 18 sections 3.5 and 4.3). */
    Fade,

    /** At its final place: `motion.fade` and nothing else, for a full screen that gives way to another screen (ADR-231). */
    Plain,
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
    private val window: () -> IntSize,
    private val reduceMotion: () -> Boolean,
    private val keyboard: () -> Int,
    card: MutableState<MorphCard?>,
) {
    /** The only card of the lists that is an origin: the last one that was tapped. */
    var card: MorphCard? by card
        private set

    /**
     * The list item whose card was held last, so the menu "Opciones" comes out of it and goes back to it ([hold]); null
     * once nothing is to go back to it ([release]).
     */
    var held: String? by mutableStateOf(null)
        private set

    /** The card of the list item [item] is held: its menu opens now. */
    fun hold(item: String) {
        held = item
    }

    /** What the menu opened from is about to leave the list: the menu fades at its place instead of going back. */
    fun release() {
        held = null
    }

    /** The day of the calendar that was tapped, until its view opens ([takeTapOn]). */
    private var tappedDay: LocalDate? = null

    /** Whether where the card is, or if it still is, is not known yet: its panel does not close until it is. */
    private var awaitsCard by mutableStateOf(false)

    /** What the surfaces ask for: the keys open now. The transition follows it, a few frames later. */
    private var asked by mutableStateOf(emptyList<MorphKey>())

    /**
     * The surfaces that were already open when the host was first composed, as after a fold, which recreates the activity:
     * they are at rest from the first frame, and nothing plays again (spec 18 section 6). [fly] hands them to the transition.
     */
    private var seeded by mutableStateOf(emptySet<MorphKey>())

    /** Whether the host is still in its first composition: what it finds open then, a fold left so. */
    var isNew = true
        private set

    /** The keys about to enter or leave, whose origins already carry the shared bounds. */
    private var armed by mutableStateOf(emptySet<MorphKey>())

    /** The flight each key was given the last time it opened or closed. */
    private var flights by mutableStateOf(emptyMap<MorphKey, MorphFlight>())

    /** The list the transition was last sent to, a frame or two before the transition itself. */
    private var heading = state.targetState

    /**
     * The keys that are opening or closing. The transition knows only the lists of its last change, so a key that another
     * opening or close cut in on stays here until everything is at rest: both fly at once (spec 18 section 3.5).
     */
    private var flying by mutableStateOf(emptySet<MorphKey>())

    /**
     * The keys that fade over one that morphs, as they close at once: what morphs is drawn over everything, so they have to
     * be drawn over it.
     */
    private var lifted by mutableStateOf(emptySet<MorphKey>())

    /** Whether the flight under way began with everything at rest, so going back the way it came ends at rest too. */
    private var direct = true

    /** What moves the transition now. */
    private var flight: Job? = null

    private val isMoving: Boolean get() = transition.currentState != transition.targetState

    private val origins = HashMap<MorphKey, MorphOrigin>()

    /** How far each surface is in its flight, for the origin that fades over it. */
    private val progresses = mutableStateMapOf<MorphKey, () -> Float>()

    /** What closes each open surface. */
    private val dismissals = HashMap<MorphKey, () -> Unit>()

    /** The keys that closed without going back to where they came from ([MorphFlight.Plain]). */
    private val plain = HashSet<MorphKey>()

    /** The keys that opened over another one, which was open already. */
    private val stacked = HashSet<MorphKey>()

    /** Whether something is open, so "Atrás" is for it. */
    val isAnyOpen: Boolean get() = asked.isNotEmpty()

    /**
     * The spring of a flight: [Springs.morphOpen] when the key enters, [Springs.morphClose] when it leaves.
     */
    fun boundsTransform(key: MorphKey) = BoundsTransform { _, _ ->
        val token = if (key in transition.targetState) Springs.morphOpen else Springs.morphClose
        spring(token.dampingRatio, token.stiffness, Rect.VisibilityThreshold)
    }

    /** The surface of [key] is composed, and open. Called before it reads the transition. */
    fun seed(key: MorphKey) {
        if (isNew) seeded = seeded + key
    }

    /** Whether [key] is in the list [open] of the transition, or is on its way to it with no flight. */
    fun isIn(open: List<MorphKey>, key: MorphKey): Boolean = key in open || key in seeded

    /** The surface of [key] opens: it goes on top of the open ones. [onDismiss] is what "Atrás" does to it. */
    fun open(key: MorphKey, onDismiss: () -> Unit) {
        dismissals[key] = onDismiss
        plain.remove(key)
        if (key in asked) return
        // The view of a day is a list like any other, and not something that has another thing over it.
        if (asked.all { it is MorphKey.Day }) stacked.remove(key) else stacked.add(key)
        asked = asked + key
    }

    /**
     * The surface of [key] that opened with this [onDismiss] closes, or is gone. While one screen gives way to another both
     * may have that of one key: the one that goes does not close the one that stays. If it [fades] it does that and no more.
     */
    fun close(key: MorphKey, onDismiss: () -> Unit, fades: Boolean) {
        if (dismissals[key] !== onDismiss) return
        dismissals.remove(key)
        if (fades) plain.add(key)
        asked = asked - key
    }

    /** Whether another surface is open over that of [key], which then answers to nothing (spec 18 section 3.6). */
    fun isCovered(key: MorphKey): Boolean = key in asked && asked.last() != key

    /** Whether the surface of [key] opened over another one. */
    fun isStacked(key: MorphKey): Boolean = key in stacked

    /** Whether the surface of [key] is drawn over whatever flies ([lifted]), from a little before it does. */
    fun isLifted(key: MorphKey): Boolean = key in lifted && isShown(key)

    /** Whether the surface of [key] is open, opening or closing: its origin is then not drawn. */
    fun isShown(key: MorphKey): Boolean =
        isIn(transition.currentState, key) || key in transition.targetState || isFlying(key)

    /** Whether the surface of [key] is open and nothing moves it, not even a back gesture. */
    fun isAtRest(key: MorphKey): Boolean = key in transition.currentState && key in transition.targetState

    /** Whether a full screen is over the content: a change of what is under it is not seen, and does not move. */
    val isFullScreenShown: Boolean get() = isShown(MorphKey.Settings) || isShown(MorphKey.Ritual)

    /**
     * Whether the ritual comes out of its row in the menu "Más", or goes back to it, and not out of the segment: while the
     * menu is open, and as it gives way to the ritual.
     */
    val isRitualOfMenu: Boolean
        get() = MorphKey.More in asked || (MorphKey.Ritual in asked && isShown(MorphKey.More))

    /** Whether the surface of [key] flies out of its origin or back into it. */
    fun isMorphing(key: MorphKey): Boolean = isFlying(key) && flightOf(key) == MorphFlight.Morph

    /** Whether [key] is opening or closing now. */
    fun isFlying(key: MorphKey): Boolean = isMoving && key in flying

    /**
     * Whether the origin of [key] carries the shared bounds: only in flight, or about to be. An origin that kept them while
     * its surface is at rest would give it back its old size when it closes, and one that got them in the frame of the
     * opening would be too late and the surface would appear at full size.
     */
    fun isAttached(key: MorphKey): Boolean = key in armed || isMorphing(key)

    /** How much is left to see of the origin of [key], if it fades: all of it until it opens, and nothing once it has. */
    fun originAlpha(key: MorphKey): Float = when {
        !isShown(key) -> 1f
        isMorphing(key) -> MorphTokens.faceAlpha(progresses[key]?.invoke() ?: 0f)
        else -> 0f
    }

    /** The surface of [key] is as far in its flight as [progress] says. */
    fun addProgress(key: MorphKey, progress: () -> Float) {
        progresses[key] = progress
    }

    fun removeProgress(key: MorphKey, progress: () -> Float) {
        if (progresses[key] === progress) progresses.remove(key)
    }

    fun flightOf(key: MorphKey): MorphFlight = flights[key] ?: MorphFlight.Fade

    /**
     * Decides how [key] opens or closes, once for that flight: it morphs if reduce motion is off and its origin is composed,
     * shown and in sight; otherwise there is nothing to come out of or to go back into, and it fades. On [closing] the keyboard
     * does not count: the one in front of the origin is that of the surface that closes, and it goes with it.
     */
    private fun decide(key: MorphKey, closing: Boolean): MorphFlight {
        if (card?.key == key && card?.gone == true) return MorphFlight.Fade
        val place = origins[key]?.takeIf { it.isShown() }?.coordinates?.takeIf { it.isAttached }
        val inSight = place != null && isInSight(place.boundsInRoot(), window(), if (closing) 0 else keyboard())
        return if (inSight && !reduceMotion()) MorphFlight.Morph else MorphFlight.Fade
    }

    /** The view of the day [date] opens because it was tapped on the calendar. */
    fun dayTapped(date: LocalDate) {
        tappedDay = date
    }

    /** Whether the view of [date], which opens now, does because it was tapped. A tap is for one opening. */
    fun takeTapOn(date: LocalDate): Boolean = (tappedDay == date).also { tappedDay = null }

    /** Closes the surface of [key] if it is still opening, as a tap on its origin does. */
    fun turnBack(key: MorphKey) {
        if (key in asked && isFlying(key)) dismissals[key]?.invoke()
    }

    /** The card of the list item [item] is the one that opens now. */
    fun openFromCard(item: String) {
        if (card?.item != item || card?.gone == true) card = MorphCard(MorphKey.Row(item), item)
    }

    /** The panel of the card closes, and the list is about to change under it. */
    fun awaitCard() {
        awaitsCard = true
    }

    fun stopAwaitingCard() {
        awaitsCard = false
    }

    /** The card is now that of the list item [item]. */
    fun cardIsAt(item: String) {
        card = card?.copy(item = item)
        awaitsCard = false
    }

    /** The card is in the list no more. */
    fun cardIsGone() {
        card = card?.copy(gone = true)
        awaitsCard = false
    }

    fun addOrigin(key: MorphKey, origin: MorphOrigin) {
        origins[key] = origin
    }

    fun removeOrigin(key: MorphKey, origin: MorphOrigin) {
        if (origins[key] === origin) origins.remove(key)
    }

    fun origin(key: MorphKey): MorphOrigin? = origins[key]

    /** Where the origin of [key] is now, or null when it is nowhere or on its way out. */
    fun spotOf(key: MorphKey): MorphSpot? {
        val origin = origins[key]?.takeIf { it.isShown() } ?: return null
        val place = origin.coordinates?.takeIf { it.isAttached } ?: return null
        return MorphSpot(Rect(place.positionInRoot(), origin.size.toSize()), origin.growsUp)
    }

    /** Moves the transition to what the surfaces ask for, for as long as the host is composed. */
    suspend fun fly() = coroutineScope {
        isNew = false
        if (seeded.isNotEmpty()) {
            heading = asked.filter { it in seeded }
            state.snapTo(heading)
            seeded = emptySet()
        }
        snapshotFlow { asked }.collectLatest { next ->
            armed = emptySet()
            val from = heading
            if (next == from) return@collectLatest
            val opening = next - from.toSet()
            val closing = from - next.toSet()
            if (awaitsCard && closing.any { it == card?.key }) {
                val told = withTimeoutOrNull(MorphTokens.CARD_WAIT_MS) { snapshotFlow { awaitsCard }.first { !it } }
                if (told == null) cardIsGone()
            }
            val atRest = !isMoving && state.targetState == from
            val inFlight = if (atRest) emptySet() else flying
            // A key in flight is being reversed: it goes back the way it came.
            // A surface that closes as another one comes out of a button in it: what is in it cannot fly twice, and it fades.
            val givesWay = opening.mapNotNull { origins[it]?.holder }.toSet()
            val decided = (opening + closing).filterNot { it in inFlight }.associateWith { key ->
                when {
                    key in opening -> decide(key, closing = false)
                    key in plain -> MorphFlight.Plain
                    // Of several that close at once only the lowest morphs: the origins of the others go with it (section 3.6).
                    key != closing.first() || key in givesWay -> MorphFlight.Fade
                    else -> decide(key, closing = true)
                }
            }
            flights = flights + decided
            val under = closing.firstOrNull()?.takeIf { flightOf(it) == MorphFlight.Morph }
            val over = if (under == null) emptySet() else closing.filter { it != under && flightOf(it) == MorphFlight.Fade }.toSet()
            lifted = if (atRest) over else lifted - opening.toSet() + over
            val arming = decided.filterValues { it == MorphFlight.Morph }.keys
            if (arming.isNotEmpty()) {
                // The origins are laid out with their shared bounds before the keys enter or leave the list.
                armed = arming
                withFrameNanos {}
                withFrameNanos {}
            }
            val turnsRound = !atRest && direct && next == state.currentState && !reduceMotion()
            if (atRest) direct = true else if (!turnsRound && next != state.targetState) direct = false
            heading = next
            flying = inFlight + opening + closing
            // Outside this block, so a flight goes on while the next one is being armed.
            flight?.cancel()
            flight = this@coroutineScope.launch {
                when {
                    turnsRound -> rewind(next, keepsSpeed = true)
                    reduceMotion() -> withContext(FullSpeed) { state.animateTo(next) }
                    else -> state.animateTo(next)
                }
            }
            if (!turnsRound) snapshotFlow { state.targetState }.first { it == next }
            armed = emptySet()
        }
    }

    /**
     * "Atrás" with its gesture (spec 18 section 3.5): the surface on top follows [progress] a part of the way to its origin,
     * and when the gesture ends it is dismissed and goes on from there. A gesture that is taken back cancels this, and in
     * [scope] the surface goes back to its place. With reduce motion, or if it starts in the middle of a flight, the gesture
     * moves nothing until it ends; with no gesture (a button) [progress] is empty and only the dismissal is left.
     */
    suspend fun back(progress: Flow<Float>, scope: CoroutineScope) {
        val stack = asked
        val top = stack.lastOrNull() ?: return progress.collect()
        val follows = !reduceMotion() && !isMoving && heading == stack && state.targetState == stack
        if (!follows) {
            progress.collect()
        } else {
            try {
                follow(progress, stack)
            } catch (e: CancellationException) {
                armed = emptySet()
                if (isMoving && asked == stack) {
                    flight?.cancel()
                    flight = scope.launch { rewind(stack, keepsSpeed = false) }
                }
                throw e
            }
        }
        dismissals[top]?.invoke()
    }

    /** Seeks the close of the top of [stack] with the gesture. Nothing else moves the transition while [asked] is that stack. */
    private suspend fun follow(progress: Flow<Float>, stack: List<MorphKey>) {
        val top = stack.last()
        var started = false
        progress.conflate().collect { finger ->
            if (!started) {
                started = true
                val how = decide(top, closing = true)
                flights = flights + (top to how)
                if (how == MorphFlight.Morph) {
                    armed = setOf(top)
                    withFrameNanos {}
                    withFrameNanos {}
                }
                direct = true
                flying = setOf(top)
            }
            if (asked == stack) state.seekTo((finger * MorphTokens.BACK_SEEK_MAX).coerceIn(0f, 1f), stack - top)
            armed = emptySet()
        }
    }

    /**
     * Takes the flight under way back to [start], where it began, by the way it came and, if it [keepsSpeed], from the speed
     * it has. Nothing can jump on it. `animateTo(start)` would also turn it round, but Compose then adds the speed of the new flight to that of
     * the old one, which goes on underneath, and the surface lurches forward before it turns.
     */
    private suspend fun rewind(start: List<MorphKey>, keepsSpeed: Boolean) {
        val target = state.targetState
        val lasts = transition.totalDurationNanos / 1_000_000_000f
        coroutineScope {
            val fraction = Animatable(state.fraction, visibilityThreshold = 0.001f)
            val follow = launch { snapshotFlow { fraction.value }.collect { state.seekTo(it.coerceIn(0f, 1f), target) } }
            val spring = spring<Float>(Springs.morphClose.dampingRatio, Springs.morphClose.stiffness)
            fraction.animateTo(0f, spring, initialVelocity = if (keepsSpeed && lasts > 0f) 1f / lasts else 0f)
            follow.cancel()
        }
        state.snapTo(start)
    }
}

/** The card outlives a fold, which finds the edit panel open. */
private val CardSaver = listSaver<MorphCard?, String>(
    save = { card -> if (card == null) emptyList() else listOf(card.key.itemKey, card.item) },
    restore = { (key, item) -> MorphCard(MorphKey.Row(key), item) },
)

/** Whether an origin with these [bounds] (what its clips leave of it) is in sight in the [window], above the [keyboard]. */
internal fun isInSight(bounds: Rect, window: IntSize, keyboard: Int): Boolean {
    val area = bounds.intersect(Rect(0f, 0f, window.width.toFloat(), (window.height - keyboard).toFloat()))
    return area.width > 0f && area.height > 0f
}

/** The [MorphHost] around the composition, or null outside one (a screen composed on its own). */
internal val LocalMorphHost = staticCompositionLocalOf<MorphHostState?> { null }

/**
 * The one place every morph of the app happens in (spec 18 section 4.1, ADR-235): a [SharedTransitionLayout] that fills the
 * window, at the root, above both panes, so an origin in one pane and what it opens in the other are in the same scope.
 *
 * "Atrás" is the host's while something is open, and closes what was opened last; then it is of whoever composes this one.
 *
 * It is composed unconditionally, in both pane forms and with reduce motion on or off: a layout that came and went would
 * change the identity of everything inside it and lose its saved state on a fold (ADR-214).
 */
@Composable
internal fun MorphHost(content: @Composable () -> Unit) {
    val state = remember { SeekableTransitionState(emptyList<MorphKey>()) }
    val transition = rememberTransition(state, label = "morph")
    val reduceMotion by rememberUpdatedState(LocalReduceMotion.current)
    val density = LocalDensity.current
    val keyboard by rememberUpdatedState(WindowInsets.ime.let { ime -> { ime.getBottom(density) } })
    var window by remember { mutableStateOf(IntSize.Zero) }
    val card = rememberSaveable(stateSaver = CardSaver) { mutableStateOf(null) }
    SharedTransitionLayout(Modifier.fillMaxSize().onSizeChanged { window = it }.testTag(MORPH_HOST_TAG)) {
        val host = remember(this, transition) {
            MorphHostState(this, state, transition, { window }, { reduceMotion }, { keyboard() }, card)
        }
        CompositionLocalProvider(LocalMorphHost provides host) { content() }
        val scope = rememberCoroutineScope()
        PredictiveBackHandler(enabled = host.isAnyOpen) { events -> host.back(events.map { it.progress }, scope) }
        LaunchedEffect(host) { host.fly() }
    }
}
