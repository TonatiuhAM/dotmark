package dev.tonatiuham.dotmark.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.domain.projection.RowKind
import dev.tonatiuham.dotmark.ui.motion.HapticMoment
import dev.tonatiuham.dotmark.ui.motion.LocalHaptics
import dev.tonatiuham.dotmark.ui.motion.Springs
import dev.tonatiuham.dotmark.ui.motion.motionSpring
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors

/** Visible size of the state glyph; the touch target around it is [IndicatorTarget] (spec 01 section 6). */
private val GlyphSize = 24.dp

/** Touch target of the indicator, 48 dp (spec 01 section 6). */
val IndicatorTarget = 48.dp

private val GlyphStroke = 2.dp

/**
 * The state indicator of a task row (spec 01 section 7, UI-SPEC row table) inside a 48 dp target. Tapping it plays
 * `haptic.check` and calls [onTap]. Notes and malformed entries have no indicator, so nothing is drawn for them.
 */
@Composable
fun StateIndicator(kind: RowKind, onTap: () -> Unit, modifier: Modifier = Modifier) {
    val state = (kind as? RowKind.Task)?.state ?: return
    val haptics = LocalHaptics.current
    val description = if (state == TaskState.DONE) DESCRIPTION_MARK_PENDING else DESCRIPTION_MARK_DONE
    Box(
        modifier = modifier
            .size(IndicatorTarget)
            .semantics { contentDescription = description }
            .clickable(role = Role.Button) {
                haptics.perform(HapticMoment.CHECK)
                onTap()
            },
        contentAlignment = Alignment.Center,
    ) {
        StateGlyph(state = state, modifier = Modifier.size(GlyphSize))
    }
}

/** Size of the box of a [StateMark]: the glyph with a small margin, no touch target because it does nothing. */
private val MarkBox = 32.dp

/**
 * The state glyph of [kind] as a read-only mark: no tap, no haptic, no semantics. Used where an entry is shown but
 * cannot be acted on (the child entries of the `MigrationCard`, ADR-150). A note or a malformed entry keeps the empty
 * box, so the text of every entry in a column starts at the same edge.
 */
@Composable
fun StateMark(kind: RowKind, modifier: Modifier = Modifier) {
    val state = (kind as? RowKind.Task)?.state
    Box(modifier.size(MarkBox), contentAlignment = Alignment.Center) {
        if (state != null) StateGlyph(state = state, modifier = Modifier.size(GlyphSize))
    }
}

/**
 * The name of a task state as spec 03 section 3.2 writes it (Pendiente, Hecha, Migrada, Cancelada, Desconocido); what a
 * screen reader says about the state of a row, which the drawn glyph and the strike-through do not tell.
 */
internal fun TaskState.stateName(): String = when (this) {
    TaskState.PENDING -> "Pendiente"
    TaskState.DONE -> "Hecha"
    TaskState.MIGRATED -> "Migrada"
    TaskState.CANCELLED -> "Cancelada"
    TaskState.UNKNOWN -> "Desconocido"
}

internal const val DESCRIPTION_MARK_DONE = "Marcar como hecha"
internal const val DESCRIPTION_MARK_PENDING = "Marcar como pendiente"

/** The drawn glyph of one task state. The done fill animates with `spring.bouncy` (spring.reduced under reduce motion). */
@Composable
private fun StateGlyph(state: TaskState, modifier: Modifier = Modifier) {
    val colors = LocalDotmarkColors.current
    val fill by animateFloatAsState(
        targetValue = if (state == TaskState.DONE) 1f else 0f,
        animationSpec = motionSpring(Springs.bouncy),
        label = "indicator.fill",
    )
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = GlyphStroke.toPx()
            when (state) {
                TaskState.PENDING, TaskState.DONE -> {
                    val progress = fill.coerceIn(0f, 1f)
                    drawCircleOutline(lerp(colors.overlay, colors.stateDone, progress), stroke)
                    if (progress > 0f) {
                        drawCircle(colors.stateDone.copy(alpha = progress), radius = size.minDimension / 2f)
                        drawCheck(colors.onAccent.copy(alpha = progress), stroke)
                    }
                }
                TaskState.MIGRATED -> drawArrowForward(colors.stateMigrated, stroke)
                TaskState.CANCELLED -> {
                    drawCircleOutline(colors.stateCancelled, stroke)
                    drawStripe(colors.stateCancelled, stroke)
                }
                TaskState.UNKNOWN -> drawCircleOutline(colors.stateUnknown, stroke)
            }
        }
        if (state == TaskState.UNKNOWN) {
            Text(text = "?", style = MaterialTheme.typography.labelMedium, color = colors.stateUnknown)
        }
    }
}

/** `arrow_forward` drawn in the project, in [color]; used by the migrated indicator and the swipe background. */
@Composable
internal fun ArrowForwardIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) { drawArrowForward(color, GlyphStroke.toPx()) }
}

/** The cancel glyph (circle with a stripe) in [color]; used by the swipe background. */
@Composable
internal fun CancelIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawCircleOutline(color, GlyphStroke.toPx())
        drawStripe(color, GlyphStroke.toPx())
    }
}

private fun DrawScope.drawCircleOutline(color: Color, strokeWidth: Float) {
    drawCircle(color = color, radius = (size.minDimension - strokeWidth) / 2f, style = Stroke(width = strokeWidth))
}

private fun DrawScope.drawCheck(color: Color, strokeWidth: Float) {
    val path = Path().apply {
        moveTo(size.width * 0.28f, size.height * 0.52f)
        lineTo(size.width * 0.44f, size.height * 0.67f)
        lineTo(size.width * 0.74f, size.height * 0.35f)
    }
    drawPath(path, color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawArrowForward(color: Color, strokeWidth: Float) {
    val y = size.height / 2f
    val tail = size.width * 0.18f
    val tip = size.width * 0.82f
    val style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawLine(color, Offset(tail, y), Offset(tip, y), strokeWidth, StrokeCap.Round)
    val head = Path().apply {
        moveTo(size.width * 0.55f, size.height * 0.22f)
        lineTo(tip, y)
        lineTo(size.width * 0.55f, size.height * 0.78f)
    }
    drawPath(head, color, style = style)
}

private fun DrawScope.drawStripe(color: Color, strokeWidth: Float) {
    val y = size.height / 2f
    drawLine(color, Offset(size.width * 0.28f, y), Offset(size.width * 0.72f, y), strokeWidth, StrokeCap.Round)
}
