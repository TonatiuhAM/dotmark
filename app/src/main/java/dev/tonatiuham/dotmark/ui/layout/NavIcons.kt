package dev.tonatiuham.dotmark.ui.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.ui.Screen
import dev.tonatiuham.dotmark.ui.components.drawNoteIcon
import dev.tonatiuham.dotmark.ui.components.drawNoteIconFilled
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import kotlin.math.cos
import kotlin.math.sin

/** Touch target of a 48 dp navigation control (spec 01 section 6); the calendar's day cells use it too. */
internal val RailButtonSize = 48.dp

/** Visible size and stroke of the navigation icons drawn in this file (spec 17 §4.4, UI-SPEC "Icons"). */
internal val IconSize = 24.dp
internal val IconStroke = 2.dp

/** The stroke of an active line icon (Pendientes, Migradas, Ritual): 3 dp in accent (UI-SPEC "Icons", P-11; ADR-247). */
internal val ActiveIconStroke = 3.dp

/** The ritual's row in the "Más" popover and in the sidebar's "Pantallas" (spec 17 §3.2, §3.3). */
internal const val RITUAL_MENU_ENTRY = "Ritual de migración"

/** The mark beside the ritual row when the ritual was completed today (spec 10 section 3, ADR-093). */
internal const val RITUAL_DONE_TODAY_MARK = "✓ hecho hoy"

/** The name of the filter control: the one-pane Filtros circle, which opens the filter sheet (spec 17 §3.2, answer 14 b). */
internal const val DESCRIPTION_FILTER = "Filtros"
internal const val DESCRIPTION_SETTINGS = "Configuración"

/** The spoken name of the capsule's last segment (spec 17 §4.5). */
internal const val DESCRIPTION_MORE = "Más"

/** The state of the Filtros control while a filter is active: what the accent dot says to TalkBack (spec 09 section 3.3). */
internal const val STATE_FILTER_ACTIVE = "Filtro activo"

/**
 * The colors of a section icon (spec 17 §4.4, UI-SPEC "Icons"): [inactive] is the dimmed outline (`textSecondary`), [active]
 * the filled or thicker accent shape, and [onActive] the mark drawn on an active filled disc (`onAccent`).
 */
@Immutable
internal data class NavIconColors(val inactive: Color, val active: Color, val onActive: Color)

/** The section icon colors of the current theme. */
@Composable
internal fun navIconColors(): NavIconColors {
    val colors = LocalDotmarkColors.current
    return NavIconColors(inactive = colors.textSecondary, active = colors.accent, onActive = colors.onAccent)
}

/** A section icon: drawn on the 24 dp canvas in its active or inactive treatment. */
internal typealias SectionIcon = DrawScope.(colors: NavIconColors, active: Boolean) -> Unit

/**
 * The icon of [screen]'s section (spec 17 §4.4): Pendientes, Notas, Terminadas, Migradas, Canceladas or the ritual; null for
 * a screen that is not a section (a day view, the settings).
 */
internal fun sectionIcon(screen: Screen): SectionIcon? = when (screen) {
    is Screen.Entries -> when (screen.list) {
        ListScreen.PENDIENTES -> DrawScope::drawPendientesIcon
        ListScreen.NOTAS -> DrawScope::drawNotasIcon
        ListScreen.TERMINADAS -> DrawScope::drawTerminadasIcon
        ListScreen.MIGRADAS -> DrawScope::drawMigradasIcon
        ListScreen.CANCELADAS -> DrawScope::drawCanceladasIcon
    }
    Screen.Ritual -> DrawScope::drawRitualIcon
    is Screen.Day, Screen.Settings -> null
}

// Icons of Material Symbols Rounded, drawn in the project on the 24 dp canvas as fractions of it (no icon dependency, D13).

private fun DrawScope.line(color: Color, strokeWidth: Float, x0: Float, y0: Float, x1: Float, y1: Float) {
    drawLine(color, Offset(size.width * x0, size.height * y0), Offset(size.width * x1, size.height * y1), strokeWidth, StrokeCap.Round)
}

internal fun DrawScope.drawFilterListIcon(color: Color, strokeWidth: Float) {
    line(color, strokeWidth, 0.12f, 0.28f, 0.88f, 0.28f)
    line(color, strokeWidth, 0.28f, 0.50f, 0.72f, 0.50f)
    line(color, strokeWidth, 0.42f, 0.72f, 0.58f, 0.72f)
}

internal fun DrawScope.drawSettingsIcon(color: Color, strokeWidth: Float) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val ring = size.width * 0.28f
    val teeth = size.width * 0.42f
    drawCircle(color, radius = ring, center = center, style = Stroke(strokeWidth))
    drawCircle(color, radius = size.width * 0.10f, center = center, style = Stroke(strokeWidth))
    for (i in 0 until 8) {
        val angle = Math.toRadians(i * 45.0)
        val dx = cos(angle).toFloat()
        val dy = sin(angle).toFloat()
        drawLine(
            color,
            Offset(center.x + dx * ring, center.y + dy * ring),
            Offset(center.x + dx * teeth, center.y + dy * teeth),
            strokeWidth,
            StrokeCap.Round,
        )
    }
}

internal fun DrawScope.drawAddIcon(color: Color, strokeWidth: Float) {
    line(color, strokeWidth, 0.20f, 0.50f, 0.80f, 0.50f)
    line(color, strokeWidth, 0.50f, 0.20f, 0.50f, 0.80f)
}

/** The stroke and color of a line icon: 2 dp `textSecondary` inactive, 3 dp accent active. */
private fun DrawScope.lineStyle(colors: NavIconColors, active: Boolean): Pair<Color, Float> =
    if (active) colors.active to ActiveIconStroke.toPx() else colors.inactive to IconStroke.toPx()

/** A point of the canvas given as fractions of it. */
private fun DrawScope.at(x: Float, y: Float): Offset = Offset(size.width * x, size.height * y)

/**
 * Pendientes: an empty ring of radius 0.375, as the circle of a pending task; active, the same ring at 3 dp in accent, still
 * empty, as the user asked (spec 17 §4.4, ADR-247).
 */
internal fun DrawScope.drawPendientesIcon(colors: NavIconColors, active: Boolean) {
    val (color, stroke) = lineStyle(colors, active)
    drawCircle(color, radius = size.width * 0.375f, center = center, style = Stroke(stroke))
}

/**
 * Notas: the note sheet with its corner folded that the edit panel draws for "Añadir subnota" (`sticky_note_2`), never three
 * lines alone, which read as a menu; active, the sheet filled in accent with its lines in onAccent (spec 17 §4.4, ADR-247).
 */
internal fun DrawScope.drawNotasIcon(colors: NavIconColors, active: Boolean) {
    if (active) drawNoteIconFilled(colors.active, colors.onActive, IconStroke.toPx()) else drawNoteIcon(colors.inactive, IconStroke.toPx())
}

/** The check of Terminadas, from (0.33, 0.52) through (0.45, 0.64) to (0.68, 0.38). */
private fun DrawScope.check(color: Color, strokeWidth: Float) {
    line(color, strokeWidth, 0.33f, 0.52f, 0.45f, 0.64f)
    line(color, strokeWidth, 0.45f, 0.64f, 0.68f, 0.38f)
}

/** Terminadas (`check_circle`): a ring of radius 0.4167 with the check; active, a solid accent disc with the check in onAccent. */
internal fun DrawScope.drawTerminadasIcon(colors: NavIconColors, active: Boolean) {
    val radius = size.width * 0.4167f
    val stroke = IconStroke.toPx()
    if (active) {
        drawCircle(colors.active, radius = radius, center = center)
        check(colors.onActive, stroke)
    } else {
        drawCircle(colors.inactive, radius = radius, center = center, style = Stroke(stroke))
        check(colors.inactive, stroke)
    }
}

/**
 * "Más" (`more_horiz`): three dots of radius 0.083 at x 0.22, 0.50 and 0.78. It is never drawn active: while the pill is on
 * "Más" the segment draws the active section's icon instead (D9), so [active] is ignored.
 */
@Suppress("UNUSED_PARAMETER")
internal fun DrawScope.drawMoreIcon(colors: NavIconColors, active: Boolean) {
    listOf(0.22f, 0.50f, 0.78f).forEach { x -> drawCircle(colors.inactive, radius = size.width * 0.083f, center = at(x, 0.50f)) }
}

/** Migradas (`arrow_forward`): a line and a chevron pointing right; active, the same at 3 dp in accent. */
internal fun DrawScope.drawMigradasIcon(colors: NavIconColors, active: Boolean) {
    val (color, stroke) = lineStyle(colors, active)
    line(color, stroke, 0.20f, 0.50f, 0.80f, 0.50f)
    line(color, stroke, 0.55f, 0.25f, 0.80f, 0.50f)
    line(color, stroke, 0.80f, 0.50f, 0.55f, 0.75f)
}

/** Canceladas (`cancel`, as `CancelledIndicator`): a ring with a horizontal bar; active, a solid accent disc with the bar in onAccent. */
internal fun DrawScope.drawCanceladasIcon(colors: NavIconColors, active: Boolean) {
    val radius = size.width * 0.4167f
    val stroke = IconStroke.toPx()
    if (active) {
        drawCircle(colors.active, radius = radius, center = center)
        line(colors.onActive, stroke, 0.28f, 0.50f, 0.72f, 0.50f)
    } else {
        drawCircle(colors.inactive, radius = radius, center = center, style = Stroke(stroke))
        line(colors.inactive, stroke, 0.28f, 0.50f, 0.72f, 0.50f)
    }
}

/**
 * The ritual (`autorenew`): two opposing arcs, one over the top running clockwise and one under the bottom, each ending in an
 * arrowhead, so it reads as a cycle and not as the Migradas arrow; active, the same at 3 dp in accent.
 */
internal fun DrawScope.drawRitualIcon(colors: NavIconColors, active: Boolean) {
    val (color, stroke) = lineStyle(colors, active)
    val radius = size.width * 0.33f
    val box = Size(radius * 2f, radius * 2f)
    val topLeft = Offset(center.x - radius, center.y - radius)
    // Compose angles: 0 degrees at three o'clock, growing clockwise.
    listOf(ARC_TOP_START, ARC_BOTTOM_START).forEach { start ->
        drawArc(color, start, ARC_SWEEP, useCenter = false, topLeft = topLeft, size = box, style = Stroke(stroke, cap = StrokeCap.Round))
        arrowhead(color, stroke, radius, Math.toRadians((start + ARC_SWEEP).toDouble()))
    }
}

/** The arcs of the ritual icon start at 200 and 20 degrees and sweep 120 degrees clockwise. */
private const val ARC_TOP_START = 200f
private const val ARC_BOTTOM_START = 20f
private const val ARC_SWEEP = 120f

/** An arrowhead at [angle] on the circle of [radius], pointing along the clockwise tangent there. */
private fun DrawScope.arrowhead(color: Color, strokeWidth: Float, radius: Float, angle: Double) {
    val tip = Offset(center.x + radius * cos(angle).toFloat(), center.y + radius * sin(angle).toFloat())
    // The clockwise tangent at angle a is (-sin a, cos a); the radial direction is (cos a, sin a).
    val along = Offset(-sin(angle).toFloat(), cos(angle).toFloat())
    val radial = Offset(cos(angle).toFloat(), sin(angle).toFloat())
    val length = size.width * 0.16f
    val back = tip - along * length
    drawLine(color, tip, back + radial * (length * 0.8f), strokeWidth, StrokeCap.Round)
    drawLine(color, tip, back - radial * (length * 0.8f), strokeWidth, StrokeCap.Round)
}

/** Test tag of the [SelectionMarker] of the selected row only; an unselected row's marker space carries no tag. */
internal const val SELECTION_MARKER_TAG = "selectionMarker"

/**
 * The 4 x 24 dp accent marker of the selected row (UI-SPEC accent list, item 2): the active file in "Archivos recientes" keeps
 * it (ADR-203, spec 17 §3.1); the space is kept on the rows that are not selected.
 */
@Composable
internal fun SelectionMarker(selected: Boolean) {
    Box(
        Modifier
            .then(if (selected) Modifier.testTag(SELECTION_MARKER_TAG) else Modifier)
            .size(width = 4.dp, height = 24.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(if (selected) LocalDotmarkColors.current.accent else Color.Transparent),
    )
}
