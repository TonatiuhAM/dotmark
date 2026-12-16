package dev.tonatiuham.dotmark.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke

// The icons of the settings in glass cards (spec 15 section 4.1), drawn in the project on a canvas of 24 by 24 as those of
// the navigation (NavIcons) and of the panel (PanelIcons) are, with no new dependency. Each is a [PanelIcon].

private const val GRID = 24f

/** A path on the 24 by 24 grid, scaled to the canvas. */
private class GridPath(private val unit: Float) {
    val path = Path()

    fun move(x: Float, y: Float) = path.moveTo(x * unit, y * unit)

    fun line(x: Float, y: Float) = path.lineTo(x * unit, y * unit)

    fun curve(x1: Float, y1: Float, x2: Float, y2: Float, x: Float, y: Float) =
        path.cubicTo(x1 * unit, y1 * unit, x2 * unit, y2 * unit, x * unit, y * unit)

    fun close() = path.close()
}

private fun DrawScope.grid(build: GridPath.() -> Unit): Path = GridPath(size.width / GRID).apply(build).path

private fun DrawScope.stroke(color: Color, strokeWidth: Float, path: Path) =
    drawPath(path, color, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))

/** Lines from each of the [points] of the grid to the next one. */
private fun DrawScope.polyline(color: Color, strokeWidth: Float, vararg points: Pair<Float, Float>) = stroke(
    color,
    strokeWidth,
    grid { points.forEachIndexed { i, (x, y) -> if (i == 0) move(x, y) else line(x, y) } },
)

private fun DrawScope.dot(color: Color, x: Float, y: Float, radius: Float) {
    val unit = size.width / GRID
    drawCircle(color, radius * unit, Offset(x * unit, y * unit))
}

/** "Archivo activo" and "Elegir otro": a folder with its tab. */
internal fun DrawScope.drawFolderIcon(color: Color, strokeWidth: Float) {
    polyline(color, strokeWidth, 3f to 18.5f, 3f to 5.5f, 9.5f to 5.5f, 11.5f to 8f, 21f to 8f, 21f to 18.5f, 3f to 18.5f)
    polyline(color, strokeWidth, 3f to 11f, 21f to 11f)
}

/** "Modo zurdo": an open hand, four fingers and the thumb. */
internal fun DrawScope.drawHandIcon(color: Color, strokeWidth: Float) {
    polyline(color, strokeWidth, 8f to 13f, 8f to 6.5f)
    polyline(color, strokeWidth, 11f to 11.5f, 11f to 4.5f)
    polyline(color, strokeWidth, 14f to 11.5f, 14f to 5f)
    polyline(color, strokeWidth, 17f to 12f, 17f to 7.5f)
    stroke(
        color,
        strokeWidth,
        grid {
            move(17f, 12f)
            line(17f, 15.5f)
            curve(17f, 19f, 15f, 21f, 12f, 21f)
            curve(9.6f, 21f, 8.6f, 19.8f, 7.3f, 18f)
            line(4.7f, 14.3f)
            curve(4.1f, 13.4f, 4.8f, 12.2f, 5.8f, 12.6f)
            line(8f, 14.2f)
        },
    )
}

/** "Color de acento": a palette with its paints and the hole for the thumb. */
internal fun DrawScope.drawPaletteIcon(color: Color, strokeWidth: Float) {
    stroke(
        color,
        strokeWidth,
        grid {
            move(12f, 3f)
            curve(7f, 3f, 3f, 7f, 3f, 12f)
            curve(3f, 17f, 7f, 21f, 12f, 21f)
            curve(13.3f, 21f, 14f, 20.1f, 14f, 19.1f)
            curve(14f, 18.1f, 13.3f, 17.6f, 13.3f, 16.6f)
            curve(13.3f, 15.6f, 14.1f, 14.9f, 15.1f, 14.9f)
            line(17f, 14.9f)
            curve(19.2f, 14.9f, 21f, 13.1f, 21f, 10.9f)
            curve(21f, 6.5f, 17f, 3f, 12f, 3f)
            close()
        },
    )
    dot(color, 7.5f, 11.5f, 1.3f)
    dot(color, 9.5f, 7.3f, 1.3f)
    dot(color, 14.5f, 7.3f, 1.3f)
    dot(color, 17f, 10.6f, 1.3f)
}

/** "Notificaciones": a bell. */
internal fun DrawScope.drawBellIcon(color: Color, strokeWidth: Float) {
    stroke(
        color,
        strokeWidth,
        grid {
            move(6f, 16.5f)
            line(6f, 11f)
            curve(6f, 7.7f, 8.7f, 5f, 12f, 5f)
            curve(15.3f, 5f, 18f, 7.7f, 18f, 11f)
            line(18f, 16.5f)
            line(19.5f, 18f)
            line(4.5f, 18f)
            close()
        },
    )
    polyline(color, strokeWidth, 12f to 3f, 12f to 5f)
    stroke(color, strokeWidth, grid { move(10f, 20.5f); curve(10.5f, 21.7f, 13.5f, 21.7f, 14f, 20.5f) })
}

/** "Mostrar las notas de hoy en Pendientes": a sheet with lines and a pencil. */
internal fun DrawScope.drawNotesIcon(color: Color, strokeWidth: Float) {
    polyline(color, strokeWidth, 11f to 20.5f, 4.5f to 20.5f, 4.5f to 3.5f, 16.5f to 3.5f, 16.5f to 10f)
    polyline(color, strokeWidth, 7.5f to 8f, 13.5f to 8f)
    polyline(color, strokeWidth, 7.5f to 11.5f, 13.5f to 11.5f)
    polyline(color, strokeWidth, 7.5f to 15f, 10f to 15f)
    polyline(color, strokeWidth, 19.4f to 12.6f, 21f to 14.2f, 14.6f to 20.6f, 12.6f to 21f, 13f to 19f, 19.4f to 12.6f)
}

/** "Permiso de almacenamiento": a drive. */
internal fun DrawScope.drawDriveIcon(color: Color, strokeWidth: Float) {
    polyline(color, strokeWidth, 3f to 13f, 5.5f to 5.5f, 18.5f to 5.5f, 21f to 13f)
    polyline(color, strokeWidth, 3f to 13f, 3f to 19f, 21f to 19f, 21f to 13f, 3f to 13f)
    polyline(color, strokeWidth, 16f to 16f, 17.5f to 16f)
}

/** The back arrow of the settings. */
internal fun DrawScope.drawBackArrowIcon(color: Color, strokeWidth: Float) {
    polyline(color, strokeWidth, 20f to 12f, 4.5f to 12f)
    polyline(color, strokeWidth, 10.5f to 5.5f, 4f to 12f, 10.5f to 18.5f)
}

/** A check: the chosen recent and a granted permission. */
internal fun DrawScope.drawCheckIcon(color: Color, strokeWidth: Float) {
    polyline(color, strokeWidth, 6f to 12.5f, 10.2f to 16.5f, 18f to 8f)
}

/** The cross of the small remove button of a recent that is not available. */
internal fun DrawScope.drawCrossIcon(color: Color, strokeWidth: Float) {
    polyline(color, strokeWidth, 7f to 7f, 17f to 17f)
    polyline(color, strokeWidth, 17f to 7f, 7f to 17f)
}

/** A warning: a triangle of [color] with its sign in [ink]. */
internal fun DrawScope.drawWarningIcon(color: Color, ink: Color, strokeWidth: Float) {
    val triangle = grid {
        move(12f, 3.5f)
        line(21.5f, 20f)
        line(2.5f, 20f)
        close()
    }
    drawPath(triangle, color, style = Fill)
    stroke(color, strokeWidth, triangle)
    polyline(ink, strokeWidth, 12f to 9.5f, 12f to 14f)
    dot(ink, 12f, 17f, strokeWidth / (size.width / GRID) * 0.7f)
}

/** A full circle of [color] with a check in [ink]: "Concedido" and the chosen recent. */
internal fun DrawScope.drawCheckedCircleIcon(color: Color, ink: Color, strokeWidth: Float) {
    drawCircle(color, size.minDimension / 2f)
    val inner = size.width * 0.2f
    // The check inside, smaller than the circle.
    val unit = (size.width - 2 * inner) / GRID
    val path = Path().apply {
        moveTo(inner + 6f * unit, inner + 12.5f * unit)
        lineTo(inner + 10.2f * unit, inner + 16.5f * unit)
        lineTo(inner + 18f * unit, inner + 8f * unit)
    }
    drawPath(path, ink, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/**
 * A calendar page with its two rings and its top bar: the calendar of [drawCalendarCheckIcon] without the check. It is the
 * icon of the «Otro día o rango» row of the day filter (ADR-264 P-4), drawn in the project on the same grid and stroke.
 */
internal fun DrawScope.drawCalendarIcon(color: Color, strokeWidth: Float) {
    stroke(
        color,
        strokeWidth,
        grid {
            move(6f, 5f)
            line(18f, 5f)
            curve(19.4f, 5f, 20.5f, 6.1f, 20.5f, 7.5f)
            line(20.5f, 18f)
            curve(20.5f, 19.4f, 19.4f, 20.5f, 18f, 20.5f)
            line(6f, 20.5f)
            curve(4.6f, 20.5f, 3.5f, 19.4f, 3.5f, 18f)
            line(3.5f, 7.5f)
            curve(3.5f, 6.1f, 4.6f, 5f, 6f, 5f)
            close()
        },
    )
    polyline(color, strokeWidth, 3.5f to 9.5f, 20.5f to 9.5f)
    polyline(color, strokeWidth, 8f to 3f, 8f to 6.5f)
    polyline(color, strokeWidth, 16f to 3f, 16f to 6.5f)
}

/**
 * The Pendientes block of the home (spec 05 section 3.1.1, `event_available`): a calendar, its two rings and its top bar, with
 * a check on its page.
 */
internal fun DrawScope.drawCalendarCheckIcon(color: Color, strokeWidth: Float) {
    drawCalendarIcon(color, strokeWidth)
    polyline(color, strokeWidth, 8.5f to 15f, 11f to 17.5f, 15.5f to 13f)
}
