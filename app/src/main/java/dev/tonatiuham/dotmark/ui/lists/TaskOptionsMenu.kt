package dev.tonatiuham.dotmark.ui.lists

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.toSize
import dev.tonatiuham.dotmark.domain.projection.RowKind
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.ui.glass.GlassLevel
import dev.tonatiuham.dotmark.ui.layout.ThumbSide
import dev.tonatiuham.dotmark.ui.layout.drawTerminadasIcon
import dev.tonatiuham.dotmark.ui.layout.navIconColors
import dev.tonatiuham.dotmark.ui.morph.LocalMorphHost
import dev.tonatiuham.dotmark.ui.morph.MorphKey
import dev.tonatiuham.dotmark.ui.morph.MorphKind
import dev.tonatiuham.dotmark.ui.morph.MorphSurface
import dev.tonatiuham.dotmark.ui.morph.morphOption
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.motion.rememberPressFeedback
import dev.tonatiuham.dotmark.ui.nav.MoreRow
import dev.tonatiuham.dotmark.ui.nav.PopoverMaxWidth
import dev.tonatiuham.dotmark.ui.nav.PopoverMinWidth
import dev.tonatiuham.dotmark.ui.theme.Spacing
import kotlin.math.roundToInt

/** The spoken title of the menu of a task (spec 06 §3.4.4, ADR-250). */
internal const val PANE_TITLE_OPTIONS = "Opciones"

/** Its one option, which does what the circle does (spec 06 §3.1). */
internal const val OPTION_MARK_DONE = "Marcar como terminada"

/** Test tag of the rows of the menu of a task. */
internal const val TASK_OPTION_TAG = "taskOption"

/**
 * Whether a long press on an entry of [kind] opens its menu: only a pending task (spec 06 §3.4.4, ADR-250; an unknown one
 * has none, by the user's decision of 2026-12-12).
 */
internal fun hasOptions(kind: RowKind): Boolean = kind is RowKind.Task && kind.state == TaskState.PENDING

/**
 * The menu "Opciones" of a held task (spec 06 §3.4.4, ADR-250 (c)): an anchored surface of the morph system, like "Más"
 * (spec 18 sections 3.2 and 4.1), that comes out of the card of [key] and goes back to it, over the scrim "Cerrar", which
 * like "Atrás" calls [onDismiss]. It is glass at the rail level with `radius.surface`, beside the card on the content side of
 * its [thumbSide] edge: under it if it fits, else over it. Its one row, "Marcar como terminada" (the row of "Más", with the
 * icon of Terminadas), calls [onDone]. [onReopen] opens it again while it closes. With reduce motion it only fades.
 */
@Composable
internal fun TaskOptionsMenu(
    key: MorphKey.Options,
    visible: Boolean,
    thumbSide: ThumbSide,
    onDone: () -> Unit,
    onDismiss: () -> Unit,
    onReopen: () -> Unit = {},
) {
    val source = remember { MutableInteractionSource() }
    val press = rememberPressFeedback(source, MotionTokens.PRESS_SCALE_CONTROL)
    val place = rememberCardPlace(key, visible, thumbSide)
    MorphSurface(
        key = key,
        open = visible,
        kind = MorphKind.Anchored(place, GlassLevel.RAIL, brighten = press.brighten),
        title = PANE_TITLE_OPTIONS,
        onDismiss = onDismiss,
        onReopen = onReopen,
    ) {
        Column(
            Modifier
                .widthIn(min = PopoverMinWidth, max = PopoverMaxWidth)
                .width(IntrinsicSize.Max)
                .padding(Spacing.sm),
        ) {
            MoreRow(
                label = OPTION_MARK_DONE,
                icon = DrawScope::drawTerminadasIcon,
                active = false,
                iconColors = navIconColors(),
                source = source,
                press = press,
                onClick = onDone,
                modifier = Modifier.morphOption(0),
                tag = TASK_OPTION_TAG,
            )
        }
    }
}

/**
 * The place of the menu beside the card of [key], as it was when the menu opened: the card's edge on the [thumbSide], and
 * `space.sm` under the card if the menu fits there, else `space.sm` over it, kept `space.sm` inside the window and its bars.
 * Without a card it goes to the middle. A menu that opens is not placed until the card is known, a frame or two later.
 */
@Composable
private fun rememberCardPlace(key: MorphKey, open: Boolean, thumbSide: ThumbSide): Modifier {
    val host = LocalMorphHost.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navigationBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var box by remember { mutableStateOf(Rect.Zero) }
    var card by remember { mutableStateOf<Rect?>(null) }
    var isFound by remember { mutableStateOf(!open) }
    remember(open, box) {
        if (open) host?.spotOf(key)?.let { card = it.bounds }
        if (card != null) isFound = true
    }
    LaunchedEffect(open, box) {
        if (open) {
            repeat(2) {
                withFrameNanos {}
                host?.spotOf(key)?.let { card = it.bounds }
            }
        }
        isFound = true
    }
    return Modifier
        .fillMaxSize()
        .onPlaced { box = Rect(it.positionInRoot(), it.size.toSize()) }
        .layout { measurable, constraints ->
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val gap = Spacing.sm.roundToPx()
            val top = statusBarTop.roundToPx() + gap
            val bottom = (height - navigationBarBottom.roundToPx() - gap).coerceAtLeast(top)
            val surface = measurable.measure(Constraints(maxWidth = (width - 2 * gap).coerceAtLeast(0), maxHeight = bottom - top))
            val at = card?.translate(-box.left, -box.top)
            val x = when {
                at == null -> (width - surface.width) / 2
                thumbSide == ThumbSide.End -> at.right.roundToInt() - surface.width
                else -> at.left.roundToInt()
            }.coerceIn(gap, (width - gap - surface.width).coerceAtLeast(gap))
            val under = at?.bottom?.roundToInt()?.plus(gap)
            val over = at?.top?.roundToInt()?.minus(gap + surface.height)
            val y = when {
                under == null || over == null -> (height - surface.height) / 2
                under + surface.height <= bottom -> under
                over >= top -> over
                else -> under
            }.coerceIn(top, (bottom - surface.height).coerceAtLeast(top))
            layout(width, height) { if (isFound) surface.place(x, y) }
        }
}
