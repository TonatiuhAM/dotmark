package dev.tonatiuham.dotmark.ui

import androidx.compose.runtime.Composable
import java.time.ZonedDateTime

/** Milliseconds from [now] to the next local midnight (ADR-264 R-3). */
internal fun millisToNextDay(now: ZonedDateTime): Long = 0L

/** Calls [onDayMayHaveChanged] at every local midnight while it is in the composition (ADR-264 R-3). */
@Composable
internal fun DayChangeEffect(onDayMayHaveChanged: () -> Unit, now: () -> ZonedDateTime = { ZonedDateTime.now() }) {
}
