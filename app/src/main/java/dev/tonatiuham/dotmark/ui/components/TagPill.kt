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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import dev.tonatiuham.dotmark.domain.tags.tagAccent
import dev.tonatiuham.dotmark.ui.morph.MorphTokens
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.motion.Springs
import dev.tonatiuham.dotmark.ui.motion.motionSpring
import dev.tonatiuham.dotmark.ui.theme.DotmarkColors
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing
import dev.tonatiuham.dotmark.ui.theme.color
import dev.tonatiuham.dotmark.ui.theme.inkOn
import java.util.Locale
import kotlin.math.roundToInt

// The values of ADR-242 (d), chosen on the Z Fold on 2026-12-09: the user kept them as they were. Plan 05.1-15 writes it there.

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
        TagFace(
            label = if (kind == TagPillKind.NEW) "Crear «$name»" else name.uppercase(Locale.ROOT),
            accent = accent,
            ink = ink,
            isPill = true,
            place = { place.value },
            look = { look.value.coerceIn(0f, 1f) },
            modifier = face.testTag(TAG_PILL_TAG),
            touches = touches,
        )
    }
}

/**
 * The chip of the tag [name] while its card flies (spec 18 section 3.3 point 2): a [TagChip] at its own size, and the pill it
 * came from at the size of that.
 */
@Composable
internal fun FlyingTagChip(name: String, color: Color, modifier: Modifier = Modifier) {
    TagFace(
        label = name.uppercase(Locale.ROOT),
        accent = color,
        ink = LocalDotmarkColors.current.onAccent,
        isPill = false,
        place = { 1f },
        look = { 1f },
        modifier = modifier,
    )
}

/** How wide the pill of a tag is in the row, if its name is [name] wide. */
internal fun Density.pillWidth(name: Int): Int = maxOf(name + pillRoom(), Target.roundToPx())

/** How much wider than its name a pill is, and a chip. */
private fun Density.pillRoom(): Int = 2 * PillPadding.roundToPx() + signRoom()

private fun Density.chipRoom(): Int = 2 * Spacing.sm.roundToPx()

/** What the sign of a pill takes at its side. */
private fun Density.signRoom(): Int = (SignGap + SignSize).roundToPx()

/** How far from a chip (0) to a pill (1) a tag [width] wide is, if its name is [name] wide. */
private fun Density.wayToPill(width: Float, name: Int): Float =
    ((width - name - chipRoom()) / (pillRoom() - chipRoom())).coerceIn(0f, 1f)

/** The corners of a tag: those of a chip, those of a pill or, in flight, what it is between the two. */
private class TagShape : Shape {
    /** How wide the name in it is. */
    var name = 0

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val radius = lerp(with(density) { Radii.chip.toPx() }, size.height / 2f, density.wayToPill(size.width, name))
        return Outline.Rounded(RoundRect(size.toRect(), CornerRadius(radius)))
    }
}

/**
 * What is seen of a tag, on either end of a flight: the pill of the panel (if it [isPill]) and the chip of the card, which
 * is what flies back. Each is drawn at the size the flight has got to, so a pill as small as a chip is a chip and the
 * other way round, with nothing that jumps between the two. The sign of a pill is not on a chip: it comes in the second
 * half of the way and goes in the first half of the way back, like all that is in the panel.
 *
 * [place] says where the sign is, from before the name (0) to after it (1), and [look] how assigned it looks.
 */
@Composable
private fun TagFace(
    label: String,
    accent: Color,
    ink: Color,
    isPill: Boolean,
    place: () -> Float,
    look: () -> Float,
    modifier: Modifier,
    touches: MutableInteractionSource? = null,
) {
    val shape = remember { TagShape() }
    Layout(
        content = {
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = ink, maxLines = 1, softWrap = false)
        },
        modifier = modifier
            .clip(shape)
            .drawBehind { drawFace(accent, ink, look(), seen = MorphTokens.contentAlpha(wayToPill(size.width, shape.name))) }
            .then(if (touches == null) Modifier else Modifier.indication(touches, ripple())),
    ) { measurables, constraints ->
        val name = measurables.single().measure(Constraints())
        shape.name = name.width
        val chipHeight = name.height + 2 * Spacing.xs.roundToPx()
        val width = constraints.constrainWidth(name.width + if (isPill) pillRoom() else chipRoom())
        val height = constraints.constrainHeight(if (isPill) maxOf(PillHeight.roundToPx(), chipHeight) else chipHeight)
        val inPill = PillPadding.toPx() + signRoom() * (1f - place())
        layout(width, height) {
            val x = lerp(Spacing.sm.toPx(), inPill, wayToPill(width.toFloat(), name.width))
            name.place(x.roundToInt(), (height - name.height) / 2)
        }
    }
}

/** The fill of a tag that looks as [assigned] as that, from 0 to 1, and its sign, as much of it as is [seen]. */
private fun DrawScope.drawFace(accent: Color, ink: Color, assigned: Float, seen: Float) {
    drawRect(accent, alpha = lerp(AVAILABLE_ALPHA, 1f, assigned))
    val inset = (PillPadding + SignSize / 2).toPx()
    drawSign(ink, seen * (1f - assigned), Offset(inset, center.y), turned = false, SignSize)
    drawSign(ink, seen * assigned, Offset(size.width - inset, center.y), turned = true, SignSize)
}

/** A "+" at [centre], or an "×" if it is [turned]. */
private fun DrawScope.drawSign(ink: Color, alpha: Float, centre: Offset, turned: Boolean, length: Dp) {
    // As wide one as the other.
    val half = length.toPx() / 2f * if (turned) 0.8f else 1f
    val (a, b) = if (turned) Offset(half, half) to Offset(half, -half) else Offset(half, 0f) to Offset(0f, half)
    for (arm in listOf(a, b)) drawLine(ink, centre - arm, centre + arm, SignStroke.toPx(), StrokeCap.Round, alpha = alpha)
}
