package dev.tonatiuham.dotmark.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import dev.tonatiuham.dotmark.domain.tags.tagAccent
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.motion.Springs
import dev.tonatiuham.dotmark.ui.motion.motionSpring
import dev.tonatiuham.dotmark.ui.theme.DotmarkColors
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Spacing
import dev.tonatiuham.dotmark.ui.theme.color
import dev.tonatiuham.dotmark.ui.theme.inkOn
import java.util.Locale
import kotlin.math.roundToInt

// The values of ADR-242 (d), to be confirmed on the Fold (plan 05.1-32).

/** How high a pill is to the eye. */
private val PillHeight = 32.dp

/** How much of its colour a pill that is not assigned has. */
private const val AVAILABLE_ALPHA = 0.70f

/** Between one pill and the next. */
internal val PillGap = Spacing.sm

/** From the ends of a pill to what is in it, and between its name and its sign. */
private val PillPadding = Spacing.md
private val SignGap = Spacing.sm

/** The "+" and the "×", and how thick they are. */
private val SignSize = 10.dp
private val SignStroke = 1.5.dp

/** How high a pill is to the touch (spec 01 section 6). */
private val Target = 48.dp

/** Test tag of a pill as it is seen, inside what can be touched. */
internal const val TAG_PILL_TAG = "tagPill"

/** Click labels of a pill: one removes its tag and the other assigns it. */
internal const val ACTION_REMOVE_TAG = "Quitar"
internal const val ACTION_ADD_TAG = "Añadir"

/** What a pill of the tag row is. */
enum class TagPillKind {
    /** A tag the entry has, solid and with an "×". */
    ASSIGNED,

    /** A tag of the file the entry does not have, dimmer and with a "+". */
    AVAILABLE,

    /** "+ Crear «texto»", which looks like the available one it is about to be. */
    NEW,
}

/** The fill of a pill of the colour [accent]: whole if its tag is assigned. What is behind shows through the rest. */
internal fun pillFill(accent: Color, kind: TagPillKind): Color =
    if (kind == TagPillKind.ASSIGNED) accent else accent.copy(alpha = AVAILABLE_ALPHA)

/** The colour of what is written on that pill, over a panel of these [colors]. */
internal fun pillInk(accent: Color, kind: TagPillKind, colors: DotmarkColors): Color =
    inkOn(pillFill(accent, kind).compositeOver(colors.glassUnderlay))

/**
 * A pill of the tag row (spec 01 section 7.2, ADR-239): the tag [name] filled with its own colour, one line high, with what
 * tapping it does as a sign at its side. A pill whose [kind] changes keeps its size, and its sign changes side softly (at
 * once and fading, with reduce motion). [face] goes on what is seen of it, inside the 48 dp that can be touched.
 */
@Composable
fun TagPill(name: String, kind: TagPillKind, onClick: () -> Unit, modifier: Modifier = Modifier, face: Modifier = Modifier) {
    val accent = tagAccent(name).color()
    val ink = pillInk(accent, kind, LocalDotmarkColors.current)
    val assigned = if (kind == TagPillKind.ASSIGNED) 1f else 0f
    val reduce = LocalReduceMotion.current
    val spring = motionSpring<Float>(Springs.bouncy)
    val place = animateFloatAsState(assigned, if (reduce) snap() else spring, label = "place")
    val look = animateFloatAsState(assigned, if (reduce) tween(MotionTokens.FADE_REDUCED_MS) else spring, label = "look")
    val touches = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .heightIn(min = Target)
            .widthIn(min = Target)
            .clickable(
                interactionSource = touches,
                indication = null,
                onClickLabel = if (kind == TagPillKind.ASSIGNED) ACTION_REMOVE_TAG else ACTION_ADD_TAG,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Layout(
            content = {
                Text(
                    text = if (kind == TagPillKind.NEW) "Crear «$name»" else name.uppercase(Locale.ROOT),
                    style = MaterialTheme.typography.labelMedium,
                    color = ink,
                    maxLines = 1,
                    softWrap = false,
                )
            },
            modifier = face
                .testTag(TAG_PILL_TAG)
                .clip(RoundedCornerShape(percent = 50))
                .drawBehind { drawFace(accent, ink, look.value.coerceIn(0f, 1f)) }
                .indication(touches, ripple()),
        ) { measurables, constraints ->
            val ends = PillPadding.roundToPx()
            val sign = (SignGap + SignSize).roundToPx()
            val text = measurables.single().measure(Constraints())
            val width = constraints.constrainWidth(text.width + 2 * ends + sign)
            val height = constraints.constrainHeight(maxOf(PillHeight.roundToPx(), text.height + 2 * Spacing.xs.roundToPx()))
            layout(width, height) {
                text.place(ends + (sign * (1f - place.value)).roundToInt(), (height - text.height) / 2)
            }
        }
    }
}

/** The fill of a pill as [assigned] as that, from 0 to 1, with its "+" at the start or its "×" at the end. */
private fun DrawScope.drawFace(accent: Color, ink: Color, assigned: Float) {
    drawRect(accent, alpha = lerp(AVAILABLE_ALPHA, 1f, assigned))
    val inset = (PillPadding + SignSize / 2).toPx()
    drawSign(ink, 1f - assigned, Offset(inset, center.y), turned = false, SignSize)
    drawSign(ink, assigned, Offset(size.width - inset, center.y), turned = true, SignSize)
}

/** A "+" at [centre], or an "×" if it is [turned]. */
private fun DrawScope.drawSign(ink: Color, alpha: Float, centre: Offset, turned: Boolean, length: Dp) {
    // As wide one as the other.
    val half = length.toPx() / 2f * if (turned) 0.8f else 1f
    val (a, b) = if (turned) Offset(half, half) to Offset(half, -half) else Offset(half, 0f) to Offset(0f, half)
    for (arm in listOf(a, b)) drawLine(ink, centre - arm, centre + arm, SignStroke.toPx(), StrokeCap.Round, alpha = alpha)
}
