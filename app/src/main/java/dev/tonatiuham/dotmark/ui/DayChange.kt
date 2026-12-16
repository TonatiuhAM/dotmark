package dev.tonatiuham.dotmark.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.ZonedDateTime

/** The shortest wait: a clock that reads a hair before midnight after waking can never make the wait spin. */
private const val MIN_WAIT_MILLIS = 1_000L

/**
 * Milliseconds of real time from [now] to the first instant of the next local day (ADR-264 R-3). It is measured on the
 * instant line, so a day of 23 or 25 hours, or one that starts at 01:00, ends where the local clock says it does.
 */
internal fun millisToNextDay(now: ZonedDateTime): Long {
    val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
    return Duration.between(now, nextMidnight).toMillis()
}

/**
 * Calls [onDayMayHaveChanged] at every local midnight while it is in the composition: one wait until the next midnight,
 * never less than one second, then the next one; no periodic loop (ADR-264 R-3, T-06.1-04). The clock of the wait stops while
 * the phone sleeps, so every return to the app starts the wait again from the time it is then. The effect ends with the
 * composition, so nothing runs while the app has no root. [now] is how the effect reads the time (tests move it).
 */
@Composable
internal fun DayChangeEffect(onDayMayHaveChanged: () -> Unit, now: () -> ZonedDateTime = { ZonedDateTime.now() }) {
    val callback by rememberUpdatedState(onDayMayHaveChanged)
    val clock by rememberUpdatedState(now)
    var starts by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { starts++ }
    LaunchedEffect(starts) {
        while (true) {
            delay(maxOf(millisToNextDay(clock()), MIN_WAIT_MILLIS))
            callback()
        }
    }
}
