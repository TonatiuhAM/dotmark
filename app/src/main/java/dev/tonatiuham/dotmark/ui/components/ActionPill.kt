package dev.tonatiuham.dotmark.ui.components

import android.graphics.Matrix
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RadialGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import dev.tonatiuham.dotmark.ui.glass.RimParams
import dev.tonatiuham.dotmark.ui.glass.brightened
import dev.tonatiuham.dotmark.ui.glass.glassRim
import dev.tonatiuham.dotmark.ui.glass.glassShadow
import dev.tonatiuham.dotmark.ui.layout.IconSize
import dev.tonatiuham.dotmark.ui.layout.IconStroke
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.motion.rememberPressFeedback
import dev.tonatiuham.dotmark.ui.theme.DotmarkColors
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Spacing

// The values of ADR-242 (d), chosen on the Z Fold on 2026-12-09: the user kept them as they were. Plan 05.1-15 writes it there.

/** How much of its colour (`tonal`) the fill of a tonal button has. */
private const val TONAL_ALPHA_DARK = 0.60f
private const val TONAL_ALPHA_LIGHT = 0.60f

/** In the dark theme the delete button is a faint red with an edge; in the light one it is solid. */
private const val DELETE_FILL_ALPHA_DARK = 0.15f
private const val DELETE_EDGE_ALPHA_DARK = 0.35f

/** The light inside a button of glass, at its brightest, as a part of the alpha of the top of its rim. */
private const val GLOW_OF_RIM = 0.6f

/**
 * The oval that the light of the top left corner does not enter, as parts of the width and the height of the button, and
 * how many times as far as its edge the light is at its brightest. The other corner is the same one turned around.
 */
private const val GLOW_CENTRE_X = 0.85f
private const val GLOW_CENTRE_Y = 0.98f
private const val GLOW_RADIUS = 0.80f
private const val GLOW_REACH = 1.45f

/** The steps of the gradient of that light, which grows slowly at first, so that where it starts is not seen. */
private const val GLOW_STEPS = 4

/**
 * The primary button of the panel "Crear" (spec 07 section 4.1, ADR-252): the rim of its glass is brighter than that of the
 * others, and with nothing to create it is all of it at this opacity, so it keeps its shape and its accent.
 */
private const val PRIMARY_RIM_TOP_ALPHA = 0.55f
private const val PRIMARY_RIM_SIDE_ALPHA = 0.18f
internal const val PRIMARY_DISABLED_ALPHA = 0.40f

/** How high a button is, at least. */
private val ActionPillHeight = 52.dp

/** From its ends to what is in it, and between its icon and its label. An icon has some air of its own. */
private val LabelPadding = Spacing.xl
private val IconPadding = Spacing.lg
private val IconGap = Spacing.sm

private val PillShape = RoundedCornerShape(percent = 50)

/** Test tag of the icon of a button. */
internal const val ACTION_PILL_ICON_TAG = "actionPillIcon"

/** What a button of the panel looks like. */
enum class ActionPillLook {
    /** An action: a little lighter than the panel, with the rim of the glass. */
    TONAL,

    /** "Borrar", in the error colour. */
    DELETE,

    /** The button of the sheet that does what it is for, in the accent. */
    ACCENT,
}

/** The colours of a button; [rim] is its edge, [glow] the light in its corners and [shadow] what it throws, if it has them. */
@Immutable
internal data class ActionPillFace(
    val fill: Color,
    val ink: Color,
    val rim: RimParams? = null,
    val glow: Color? = null,
    val shadow: Shadow? = null,
)

/** An enabled button of [fill] and [ink]; with a [rim] it is of glass, and the light in its corners is that of the rim. */
private fun raisedFace(colors: DotmarkColors, fill: Color, ink: Color, rim: RimParams? = null) = ActionPillFace(
    fill = fill,
    ink = ink,
    rim = rim,
    glow = rim?.run { color.copy(alpha = topAlpha * GLOW_OF_RIM) },
    shadow = glassShadow(colors),
)

/** The face of a button that looks like [look] in the theme of these [colors]. One that is not [enabled] is neutral. */
internal fun actionPillFace(look: ActionPillLook, enabled: Boolean, colors: DotmarkColors): ActionPillFace {
    val glass = RimParams()
    if (!enabled) return ActionPillFace(colors.surface, colors.textDim, glass.takeIf { look == ActionPillLook.TONAL })
    return when (look) {
        ActionPillLook.TONAL ->
            raisedFace(colors, colors.tonal.copy(alpha = if (colors.isDark) TONAL_ALPHA_DARK else TONAL_ALPHA_LIGHT), colors.textPrimary, glass)
        ActionPillLook.DELETE -> if (colors.isDark) {
            val edge = RimParams(topAlpha = DELETE_EDGE_ALPHA_DARK, sideAlpha = DELETE_EDGE_ALPHA_DARK, color = colors.error)
            raisedFace(colors, colors.error.copy(alpha = DELETE_FILL_ALPHA_DARK), colors.error, edge)
        } else {
            raisedFace(colors, colors.error, colors.onAccent)
        }
        ActionPillLook.ACCENT -> raisedFace(colors, colors.accent, colors.onAccent)
    }
}

/**
 * The face of the primary button of the panel "Crear" (spec 07 section 4.1, ADR-252): the accent with the light and the
 * brighter rim of glass, and its shadow. It is the same enabled or not: disabled, the whole button is seen at
 * [PRIMARY_DISABLED_ALPHA].
 */
internal fun primaryPillFace(colors: DotmarkColors): ActionPillFace =
    raisedFace(colors, colors.accent, colors.onAccent, RimParams(PRIMARY_RIM_TOP_ALPHA, PRIMARY_RIM_SIDE_ALPHA))

/** The [shadow] of a button, around it and not under it, where it would darken a fill that lets it through. */
private fun Modifier.pillShadow(shadow: Shadow): Modifier = drawWithCache {
    val painter = obtainShadowContext().createDropShadowPainter(PillShape, shadow)
    val pill = Path().apply { addOutline(PillShape.createOutline(size, layoutDirection, this@drawWithCache)) }
    onDrawBehind {
        clipPath(pill, ClipOp.Difference) {
            with(painter) { draw(size) }
        }
    }
}

/** A light of this [color] inside a button, along its edge at the top left and at the bottom right: two gradients. */
private fun Modifier.pillGlow(color: Color): Modifier = drawWithCache {
    val corner = CornerRadius(size.minDimension / 2f)
    val topLeft = GlowBrush(color)
    onDrawBehind {
        drawRoundRect(topLeft, cornerRadius = corner)
        rotate(180f) { drawRoundRect(topLeft, cornerRadius = corner) }
    }
}

/** The light of the top left corner: nothing in the oval, and more and more of it out of it. */
private class GlowBrush(private val color: Color) : ShaderBrush() {
    private val steps = List(GLOW_STEPS + 1) { it / GLOW_STEPS.toFloat() }

    override fun createShader(size: Size): Shader = RadialGradientShader(
        center = Offset.Zero,
        radius = GLOW_REACH,
        colors = steps.map { color.copy(alpha = color.alpha * it * it) },
        colorStops = steps.map { lerp(1f / GLOW_REACH, 1f, it) },
    ).apply {
        val oval = Matrix()
        oval.setScale(size.width * GLOW_RADIUS, size.height * GLOW_RADIUS)
        oval.postTranslate(size.width * GLOW_CENTRE_X, size.height * GLOW_CENTRE_Y)
        setLocalMatrix(oval)
    }
}

/**
 * A button of the create and edit panel (spec 01 section 7.2, ADR-239): a pill with its [icon], if it has one, at the left
 * of its [label]; without one the label is in the middle. It has no blur of its own, as the panel is glass already:
 * of the glass it has the rim, a light in two corners and the shadow, which take no room. A press scales it to `press.scale` and brightens it. A label that does not fit goes to another line and the pill grows.
 *
 * [modifier] goes on its whole shape, so it is also where `morphSource` goes.
 */
@Composable
fun ActionPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    look: ActionPillLook = ActionPillLook.TONAL,
    icon: PanelIcon? = null,
    enabled: Boolean = true,
) = PillButton(actionPillFace(look, enabled, LocalDotmarkColors.current), label, onClick, modifier, icon, enabled, primary = false)

/**
 * The primary button of the panel "Crear" (spec 07 section 4.1, ADR-252): an [ActionPill] of [primaryPillFace], the most
 * visible thing of the panel. Not [enabled] it keeps its shape and its accent at [PRIMARY_DISABLED_ALPHA], and does nothing;
 * it turns on, and its [label] changes, with a short fade (`motion.fade`, `motion.fade.reduced` with reduce motion).
 */
@Composable
fun PrimaryPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: PanelIcon? = null,
    enabled: Boolean = true,
) = PillButton(primaryPillFace(LocalDotmarkColors.current), label, onClick, modifier, icon, enabled, primary = true)

@Composable
private fun PillButton(
    face: ActionPillFace,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier,
    icon: PanelIcon?,
    enabled: Boolean,
    primary: Boolean,
) {
    val source = remember { MutableInteractionSource() }
    val press = rememberPressFeedback(source)
    // Remembered, or each frame of a press would make the gradients and the shadow again.
    val shadow = remember(face.shadow) { face.shadow?.let { Modifier.pillShadow(it) } ?: Modifier }
    val glow = remember(face.glow) { face.glow?.let { Modifier.pillGlow(it) } ?: Modifier }
    val fill = face.fill.copy(alpha = (face.fill.alpha + press.brighten).coerceIn(0f, 1f))
    val reduce = LocalReduceMotion.current
    val fade = if (reduce) MotionTokens.FADE_REDUCED_MS else MotionTokens.FADE_MS
    val seen by animateFloatAsState(
        targetValue = if (primary && !enabled) PRIMARY_DISABLED_ALPHA else 1f,
        animationSpec = tween(fade),
        label = "enabled",
    )
    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = press.scale
                scaleY = press.scale
                alpha = seen
            }
            .heightIn(min = ActionPillHeight)
            .then(if (face.rim == null) Modifier else Modifier.glassRim(PillShape, face.rim.brightened(press.brighten)))
            .then(shadow)
            .background(fill, PillShape)
            .then(glow)
            .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(start = if (icon == null) LabelPadding else IconPadding, end = LabelPadding)
            .padding(vertical = Spacing.sm),
        horizontalArrangement = if (icon == null) Arrangement.Center else Arrangement.spacedBy(IconGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Canvas(Modifier.size(IconSize).testTag(ACTION_PILL_ICON_TAG)) { icon(face.ink, IconStroke.toPx()) }
        }
        if (primary) {
            AnimatedContent(
                targetState = label,
                modifier = Modifier.weight(1f, fill = false),
                transitionSpec = {
                    (fadeIn(tween(fade)) togetherWith fadeOut(tween(fade)))
                        .using(if (reduce) SizeTransform { _, _ -> snap() } else SizeTransform(clip = false))
                },
                label = "label",
            ) { shown ->
                Text(text = shown, style = MaterialTheme.typography.labelLarge, color = face.ink, textAlign = TextAlign.Start)
            }
        } else {
            Text(
                text = label,
                modifier = Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.labelLarge,
                color = face.ink,
                textAlign = if (icon == null) TextAlign.Center else TextAlign.Start,
            )
        }
    }
}
