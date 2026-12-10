package dev.tonatiuham.dotmark.ui.components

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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.ui.glass.RimParams
import dev.tonatiuham.dotmark.ui.glass.brightened
import dev.tonatiuham.dotmark.ui.glass.glassRim
import dev.tonatiuham.dotmark.ui.layout.IconSize
import dev.tonatiuham.dotmark.ui.layout.IconStroke
import dev.tonatiuham.dotmark.ui.motion.rememberPressFeedback
import dev.tonatiuham.dotmark.ui.theme.DotmarkColors
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Spacing

// The values of ADR-242 (d), to be confirmed on the Fold (plan 05.1-32).

/** How much of its colour (`tonal`) the fill of a tonal button has. */
private const val TONAL_ALPHA_DARK = 0.60f
private const val TONAL_ALPHA_LIGHT = 0.60f

/** In the dark theme the delete button is a faint red with an edge; in the light one it is solid. */
private const val DELETE_FILL_ALPHA_DARK = 0.15f
private const val DELETE_EDGE_ALPHA_DARK = 0.35f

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

/** The colours of a button; [rim] is its edge, if it has one. */
@Immutable
internal data class ActionPillFace(val fill: Color, val ink: Color, val rim: RimParams? = null)

/** The face of a button that looks like [look] in the theme of these [colors]. One that is not [enabled] is neutral. */
internal fun actionPillFace(look: ActionPillLook, enabled: Boolean, colors: DotmarkColors): ActionPillFace {
    val glass = RimParams()
    if (!enabled) return ActionPillFace(colors.surface, colors.textDim, glass.takeIf { look == ActionPillLook.TONAL })
    return when (look) {
        ActionPillLook.TONAL ->
            ActionPillFace(colors.tonal.copy(alpha = if (colors.isDark) TONAL_ALPHA_DARK else TONAL_ALPHA_LIGHT), colors.textPrimary, glass)
        ActionPillLook.DELETE -> if (colors.isDark) {
            val edge = RimParams(topAlpha = DELETE_EDGE_ALPHA_DARK, sideAlpha = DELETE_EDGE_ALPHA_DARK, color = colors.error)
            ActionPillFace(colors.error.copy(alpha = DELETE_FILL_ALPHA_DARK), colors.error, edge)
        } else {
            ActionPillFace(colors.error, colors.onAccent)
        }
        ActionPillLook.ACCENT -> ActionPillFace(colors.accent, colors.onAccent)
    }
}

/**
 * A button of the create and edit panel (spec 01 section 7.2, ADR-239): a pill with its [icon], if it has one, at the left
 * of its [label]; without one the label is in the middle. It has no blur of its own, as the panel is glass already. A
 * press scales it to `press.scale` and brightens it. A label that does not fit goes to another line and the pill grows.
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
) {
    val face = actionPillFace(look, enabled, LocalDotmarkColors.current)
    val source = remember { MutableInteractionSource() }
    val press = rememberPressFeedback(source)
    val fill = face.fill.copy(alpha = (face.fill.alpha + press.brighten).coerceIn(0f, 1f))
    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = press.scale
                scaleY = press.scale
            }
            .heightIn(min = ActionPillHeight)
            .then(if (face.rim == null) Modifier else Modifier.glassRim(PillShape, face.rim.brightened(press.brighten)))
            .background(fill, PillShape)
            .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(start = if (icon == null) LabelPadding else IconPadding, end = LabelPadding)
            .padding(vertical = Spacing.sm),
        horizontalArrangement = if (icon == null) Arrangement.Center else Arrangement.spacedBy(IconGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Canvas(Modifier.size(IconSize).testTag(ACTION_PILL_ICON_TAG)) { icon(face.ink, IconStroke.toPx()) }
        }
        Text(
            text = label,
            modifier = Modifier.weight(1f, fill = false),
            style = MaterialTheme.typography.labelLarge,
            color = face.ink,
            textAlign = if (icon == null) TextAlign.Center else TextAlign.Start,
        )
    }
}
