package dev.tonatiuham.dotmark.ui.nav

import kotlin.math.abs
import kotlin.math.floor

// The pure geometry of the pill (spec 17 §4.3; UI-SPEC P-6, P-12, P-13). No Compose runtime here, so it is tested on
// the JVM; SectionIndicatorState and the drawing read it.

/**
 * The extra height the "gota" stretch adds at full speed (UI-SPEC P-13): the pill grows to at most 1,4 x its height
 * along its direction of travel.
 */
const val STRETCH_MAX_EXTRA: Float = 0.4f

/** The speed, in dp per second, from which the "gota" stretch is at its cap (UI-SPEC P-13). */
const val STRETCH_FULL_SPEED_DP_PER_S: Float = 600f

/**
 * The height factor of the pill while it travels at [speedDpPerS] (UI-SPEC P-13): `1 + 0,4 x min(|speed| / 600, 1)`,
 * so 1 at rest and at most 1,4; the width is unchanged. With [reduceMotion] the pill never stretches (spec 17 §4.3).
 */
fun stretchFactor(speedDpPerS: Float, reduceMotion: Boolean): Float {
    if (reduceMotion) return 1f
    val ratio = (abs(speedDpPerS) / STRETCH_FULL_SPEED_DP_PER_S).coerceAtMost(1f)
    return 1f + STRETCH_MAX_EXTRA * ratio
}

/**
 * The slot nearest to [position] in slot units, rounding half up and clamped to `0..lastSlot` (UI-SPEC P-12: a drag
 * settles on the nearest segment at release, with no fling projection).
 */
fun nearestSlot(position: Float, lastSlot: Int): Int = floor(position + 0.5f).toInt().coerceIn(0, lastSlot)

/**
 * The top and height of the pill at the fractional row [position] over rows whose tops and heights are [tops] and
 * [heights] (UI-SPEC P-6: the sidebar pill follows the height of the row it is on). Between two rows both values are
 * interpolated linearly, so the pill resizes while it slides from a one-line row to the two-line ritual row; a
 * position outside the rows clamps to the first or the last one.
 */
fun rowSpan(position: Float, tops: FloatArray, heights: FloatArray): Pair<Float, Float> {
    val last = minOf(tops.size, heights.size) - 1
    if (last < 0) return 0f to 0f
    val p = position.coerceIn(0f, last.toFloat())
    val lower = floor(p).toInt().coerceAtMost(last)
    val upper = (lower + 1).coerceAtMost(last)
    val t = p - lower
    val top = tops[lower] + (tops[upper] - tops[lower]) * t
    val height = heights[lower] + (heights[upper] - heights[lower]) * t
    return top to height
}

/**
 * The pill's speed during a capsule drag, in dp per second (UI-SPEC P-13; RESEARCH Pattern 2): an exponential moving
 * average of the sample `|deltaDp| / deltaMillis`, weighted by [factor], over [previous]. A drag moves the pill with
 * `snapTo`, which zeroes the animation velocity, so the capsule estimates the speed itself from each delta. A [deltaMillis]
 * of 0 (two deltas in the same frame) gives no sample and leaves [previous] unchanged.
 */
fun emaSpeed(previous: Float, deltaDp: Float, deltaMillis: Long, factor: Float = 0.5f): Float {
    if (deltaMillis <= 0L) return previous
    val sample = abs(deltaDp) * 1000f / deltaMillis
    return previous + factor * (sample - previous)
}

/**
 * The pill's position in slot units during a capsule drag (spec 17 §3.2; UI-SPEC "The capsule: tap and drag"): the
 * position at the drag's start, [start], plus the finger's total travel [deltaPx] in slots of [slotPx], clamped to
 * `0..lastSlot` so the pill stays between the centers of the first and the last segment and follows the finger one to one.
 */
fun dragPosition(start: Float, deltaPx: Float, slotPx: Float, lastSlot: Int): Float =
    (start + deltaPx / slotPx).coerceIn(0f, lastSlot.toFloat())
