package dev.tonatiuham.dotmark.ui.morph

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** How far down the finger has to take the handle for the panel to close when it is lifted. */
private val CloseDistance = 96.dp

/** How fast a flick down has to be to close the panel, however short it is, in dp a second. */
private val FlingSpeed = 1000.dp

/** How far down the finger takes the panel all the way the gesture of "Atrás" can take it. */
private val FollowSpan = 240.dp

/** One drag of the handle: how far it went and the gesture it gives the host. */
private class HandleDrag {
    var distance = 0f
    var progress: Channel<Float>? = null
    var gesture: Job? = null

    fun start(host: MorphHostState?, scope: CoroutineScope) {
        distance = 0f
        if (host == null) return
        val channel = Channel<Float>(Channel.CONFLATED)
        progress = channel
        gesture = scope.launch { host.back(channel.receiveAsFlow(), scope) }
    }

    fun move(delta: Float, span: Float) {
        distance = (distance + delta).coerceAtLeast(0f)
        progress?.trySend((distance / span).coerceIn(0f, 1f))
    }

    /** Ends the drag: closes the surface if [closes], or puts it back. Without a host it calls [dismiss]. */
    fun stop(closes: Boolean, dismiss: () -> Unit) {
        val channel = progress
        val job = gesture
        progress = null
        gesture = null
        when {
            channel == null -> if (closes) dismiss()
            closes -> channel.close()
            else -> job?.cancel()
        }
    }
}

/**
 * A drag down on this closes the surface around it as "Atrás" with its gesture does (spec 07 section 4.1, spec 18 section
 * 3.5): while the finger is down the surface follows it a part of the way to its origin, and when it is lifted past
 * [CloseDistance], or with a flick faster than [FlingSpeed], the surface is dismissed and goes on from there; otherwise it
 * springs back. With reduce motion nothing moves until it is lifted. Without a [MorphHost] it only calls [onDismiss].
 */
internal fun Modifier.dragToClose(onDismiss: () -> Unit): Modifier = composed {
    val host = LocalMorphHost.current
    val scope = rememberCoroutineScope()
    val dismiss by rememberUpdatedState(onDismiss)
    val density = LocalDensity.current
    val (close, fling, span) = with(density) { Triple(CloseDistance.toPx(), FlingSpeed.toPx(), FollowSpan.toPx()) }
    val drag = remember { HandleDrag() }
    draggable(
        state = rememberDraggableState { delta -> drag.move(delta, span) },
        orientation = Orientation.Vertical,
        onDragStarted = { drag.start(host, scope) },
        onDragStopped = { speed -> drag.stop(closes = drag.distance >= close || speed >= fling, dismiss = { dismiss() }) },
    )
}
