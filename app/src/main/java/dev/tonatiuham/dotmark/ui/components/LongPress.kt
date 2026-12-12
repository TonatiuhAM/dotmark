package dev.tonatiuham.dotmark.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import dev.tonatiuham.dotmark.ui.motion.HapticMoment
import dev.tonatiuham.dotmark.ui.motion.LocalHaptics

/**
 * The long press of a card (spec 06 §3.4.4, ADR-250 (c)): a finger held still for the system's long-press timeout calls
 * [onLongPress] with the system long-press haptic ([HapticMoment.LONG_PRESS]), and the rest of that touch is consumed, so the
 * tap, the swipe or the scroll under it do not happen. A finger that moves past the touch slop before the timeout, or lifts,
 * is left to what is under it: a swipe, a scroll or a tap. It watches the touch before what is inside (the initial pass) and
 * consumes nothing until it fires. It adds no accessibility action: with TalkBack the circle already marks the task done.
 * Without [enabled] it does nothing.
 */
internal fun Modifier.longPressOptions(enabled: Boolean, onLongPress: () -> Unit): Modifier = composed {
    if (!enabled) return@composed Modifier
    val haptics by rememberUpdatedState(LocalHaptics.current)
    val fire by rememberUpdatedState(onLongPress)
    Modifier.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val slop = viewConfiguration.touchSlop
            // True when it lifted or moved before the timeout, null when the timeout came first.
            val gone = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                while (true) {
                    val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed || change.isConsumed) break
                    if ((change.position - down.position).getDistance() > slop) break
                }
                true
            }
            if (gone == null) {
                haptics.perform(HapticMoment.LONG_PRESS)
                fire()
                // The rest of the touch is the long press's: no tap on lifting, no swipe and no scroll.
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    event.changes.forEach { it.consume() }
                } while (event.changes.any { it.pressed })
            }
        }
    }
}
