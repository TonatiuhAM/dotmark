package dev.tonatiuham.dotmark.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

// The icons of the buttons of the create and edit panel (spec 01 section 7.2), drawn in the project on a canvas of 24 by 24
// as those of the navigation are (NavIcons), with their stroke.

/** An icon, drawn in a colour with a stroke that wide. */
typealias PanelIcon = DrawScope.(Color, Float) -> Unit

/** How wide and how high the canvas the icons are given in is. */
private const val GRID = 24f

/** Lines from each of the [points] of the canvas to the next one. */
private fun DrawScope.lines(color: Color, strokeWidth: Float, vararg points: Pair<Float, Float>) {
    val path = Path()
    points.forEachIndexed { i, (x, y) ->
        val at = Offset(x, y) * (size.width / GRID)
        if (i == 0) path.moveTo(at.x, at.y) else path.lineTo(at.x, at.y)
    }
    outline(color, strokeWidth, path)
}

private fun DrawScope.outline(color: Color, strokeWidth: Float, path: Path) =
    drawPath(path, color, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))

/** "Añadir subtarea" (`checklist`): two ticks and the line of each. */
internal fun DrawScope.drawChecklistIcon(color: Color, strokeWidth: Float) {
    for (y in listOf(0f, 8f)) {
        lines(color, strokeWidth, 3f to 7f + y, 5.5f to 9.5f + y, 10f to 5f + y)
        lines(color, strokeWidth, 14f to 8f + y, 21f to 8f + y)
    }
}

/** "Añadir subnota" (`sticky_note_2`): a sheet with three lines and its corner folded. */
internal fun DrawScope.drawNoteIcon(color: Color, strokeWidth: Float) {
    outline(color, strokeWidth, noteSheet())
    noteLines(color, strokeWidth)
}

/**
 * The same note sheet filled with [fill], its lines and its fold drawn in [ink] on it: the active Notas section icon (spec 17
 * §4.4, ADR-247), as the other active section icons are filled in accent.
 */
internal fun DrawScope.drawNoteIconFilled(fill: Color, ink: Color, strokeWidth: Float) {
    val sheet = noteSheet()
    drawPath(sheet, fill)
    outline(fill, strokeWidth, sheet)
    lines(ink, strokeWidth, NOTE_FAR to NOTE_FOLD, NOTE_FOLD to NOTE_FOLD, NOTE_FOLD to NOTE_FAR)
    noteLines(ink, strokeWidth)
}

/** Where the note sheet starts and ends, where its corner folds and the radius of its other corners, on the 24 grid. */
private const val NOTE_NEAR = 3.5f
private const val NOTE_FAR = 20.5f
private const val NOTE_FOLD = 14.5f
private const val NOTE_ROUND = 4f

/** The outline of the note sheet, its folded corner included. */
private fun DrawScope.noteSheet(): Path {
    val unit = size.width / GRID
    val (near, far) = NOTE_NEAR * unit to NOTE_FAR * unit
    val (fold, round) = NOTE_FOLD * unit to NOTE_ROUND * unit
    return Path().apply {
        moveTo(far, fold)
        arcTo(Rect(Offset(far - round, near), Size(round, round)), 0f, -90f, forceMoveTo = false)
        arcTo(Rect(Offset(near, near), Size(round, round)), 270f, -90f, forceMoveTo = false)
        arcTo(Rect(Offset(near, far - round), Size(round, round)), 180f, -90f, forceMoveTo = false)
        lineTo(fold, far)
        lineTo(far, fold)
        lineTo(fold, fold)
        lineTo(fold, far)
    }
}

/** The three lines written on the note sheet, the last one short. */
private fun DrawScope.noteLines(color: Color, strokeWidth: Float) {
    lines(color, strokeWidth, 7.5f to 8f, 16.5f to 8f)
    lines(color, strokeWidth, 7.5f to 11.5f, 16.5f to 11.5f)
    lines(color, strokeWidth, 7.5f to 15f, 10.5f to 15f)
}

/** "Convertir en…" (`repeat`): two arrows, each going to where the other comes from. */
internal fun DrawScope.drawSwapIcon(color: Color, strokeWidth: Float) {
    lines(color, strokeWidth, 5f to 11f, 5f to 7f, 20f to 7f)
    lines(color, strokeWidth, 17f to 4f, 20f to 7f, 17f to 10f)
    lines(color, strokeWidth, 19f to 13f, 19f to 17f, 4f to 17f)
    lines(color, strokeWidth, 7f to 14f, 4f to 17f, 7f to 20f)
}

/** "Borrar" (`delete`): a bin with its lid. */
internal fun DrawScope.drawBinIcon(color: Color, strokeWidth: Float) {
    lines(color, strokeWidth, 4f to 6f, 20f to 6f)
    lines(color, strokeWidth, 9f to 6f, 9f to 3.5f, 15f to 3.5f, 15f to 6f)
    lines(color, strokeWidth, 6f to 6f, 6f to 20.5f, 18f to 20.5f, 18f to 6f)
    lines(color, strokeWidth, 10f to 10f, 10f to 16.5f)
    lines(color, strokeWidth, 14f to 10f, 14f to 16.5f)
}

/**
 * The field "Tags" of the panel "Crear" (`sell`): a tag with its hole by the square corner at the top left, the rest of it
 * going to the bottom right.
 */
internal fun DrawScope.drawTagIcon(color: Color, strokeWidth: Float) {
    lines(color, strokeWidth, 3.5f to 3.5f, 3.5f to 11f, 13f to 20.5f, 20.5f to 13f, 11f to 3.5f, 3.5f to 3.5f)
    drawCircle(color, radius = 1.6f * size.width / GRID, center = Offset(7.75f, 7.75f) * (size.width / GRID))
}
