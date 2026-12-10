package dev.tonatiuham.dotmark.ui.morph

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onPlaced

/** What the taps on a surface do while it opens or closes (spec 18 section 3.5). */
internal class MorphTaps(private val origin: () -> MorphOrigin?, private val isFlying: () -> Boolean) {
    private var open = true
    private var onDismiss: () -> Unit = {}
    private var onReopen: () -> Unit = {}

    /** Whether this close was already asked to turn round: the state takes a frame to say so. */
    private var reopening = false

    private val controls = mutableListOf<MorphControl>()

    /** Whether the surface is closing, and so inert. */
    val closing: Boolean get() = !open

    fun update(open: Boolean, onDismiss: () -> Unit, onReopen: () -> Unit) {
        if (open != this.open) reopening = false
        this.open = open
        this.onDismiss = onDismiss
        this.onReopen = onReopen
    }

    /** Closes the surface, or opens it again if it is closing. */
    fun turn() {
        if (open) {
            onDismiss()
        } else if (!reopening) {
            reopening = true
            onReopen()
        }
    }

    /** Whether a tap [at] this point of the root turns the flight round: on the origin, or on a control that closes. */
    fun turnsAt(at: Offset): Boolean {
        val onOrigin = (closing || isFlying()) && origin()?.coordinates.isAt(at)
        return onOrigin || (closing && controls.any { it.place.isAt(at) })
    }

    fun add(control: MorphControl) {
        controls += control
    }

    fun remove(control: MorphControl) {
        controls -= control
    }
}

/** Where a control that closes a surface is. */
internal class MorphControl {
    var place: LayoutCoordinates? = null
}

private fun LayoutCoordinates?.isAt(point: Offset): Boolean = this != null && isAttached && boundsInRoot().contains(point)

/** The taps of the surface around, or null outside one. */
internal val LocalMorphTaps = staticCompositionLocalOf<MorphTaps?> { null }

/**
 * Marks a control of a [MorphSurface] that only closes it (a "Cerrar", a "Dejar como está"): a tap on it while the surface
 * closes opens it again. Every other control is inert then.
 */
internal fun Modifier.morphClose(): Modifier = composed {
    val taps = LocalMorphTaps.current ?: return@composed Modifier
    val control = remember { MorphControl() }
    DisposableEffect(taps, control) {
        taps.add(control)
        onDispose { taps.remove(control) }
    }
    Modifier.onPlaced { control.place = it }
}

/**
 * The taps and the keys of a surface before anything in it gets them: while it closes none passes (T-05.1-26), and the ones
 * [MorphTaps.turnsAt] says turn the flight round. Nor does a tap pass while what the surface shows is still [unseen], so a
 * second quick tap on what opened it never falls on a button that is not there yet to be seen. "Atrás" is not the
 * surface's: it passes.
 */
internal fun Modifier.flightTaps(taps: MorphTaps, unseen: () -> Boolean): Modifier = composed {
    val isUnseen by rememberUpdatedState(unseen)
    val surface = remember { MorphControl() }
    Modifier
        .onPlaced { surface.place = it }
        .onPreviewKeyEvent { taps.closing && it.key != Key.Back && it.key != Key.Escape }
        .pointerInput(taps) {
            awaitPointerEventScope {
                // Where a tap that turns the flight round went down, for as long as it is a tap.
                var start: Offset? = null
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.first()
                    if (change.changedToDownIgnoreConsumed()) {
                        val at = surface.place?.takeIf { it.isAttached }?.localToRoot(change.position)
                        start = change.position.takeIf { at != null && taps.turnsAt(at) }
                    }
                    val from = start
                    if (from == null && !taps.closing && !isUnseen()) continue
                    event.changes.forEach { it.consume() }
                    if (from == null) continue
                    if ((change.position - from).getDistance() > viewConfiguration.touchSlop) start = null
                    if (change.changedToUpIgnoreConsumed() && start != null) {
                        start = null
                        taps.turn()
                    }
                }
            }
        }
}
