package dev.tonatiuham.dotmark.ui.nav

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.ui.Screen
import dev.tonatiuham.dotmark.ui.displayName
import dev.tonatiuham.dotmark.ui.glass.GlassLevel
import dev.tonatiuham.dotmark.ui.layout.AddButtonSize
import dev.tonatiuham.dotmark.ui.layout.ControlsEdge
import dev.tonatiuham.dotmark.ui.layout.IconSize
import dev.tonatiuham.dotmark.ui.layout.NavIconColors
import dev.tonatiuham.dotmark.ui.layout.RITUAL_DONE_TODAY_MARK
import dev.tonatiuham.dotmark.ui.layout.RITUAL_MENU_ENTRY
import dev.tonatiuham.dotmark.ui.layout.SectionIcon
import dev.tonatiuham.dotmark.ui.layout.ThumbSide
import dev.tonatiuham.dotmark.ui.layout.drawCanceladasIcon
import dev.tonatiuham.dotmark.ui.layout.drawMigradasIcon
import dev.tonatiuham.dotmark.ui.layout.drawRitualIcon
import dev.tonatiuham.dotmark.ui.layout.navIconColors
import dev.tonatiuham.dotmark.ui.morph.LocalMorphHost
import dev.tonatiuham.dotmark.ui.morph.MorphKey
import dev.tonatiuham.dotmark.ui.morph.MorphKind
import dev.tonatiuham.dotmark.ui.morph.MorphSurface
import dev.tonatiuham.dotmark.ui.morph.morphClose
import dev.tonatiuham.dotmark.ui.morph.morphOption
import dev.tonatiuham.dotmark.ui.morph.morphSource
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.motion.PressFeedback
import dev.tonatiuham.dotmark.ui.motion.rememberPressFeedback
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing

/** Test tag of every row of the "Más" popover. */
internal const val MORE_ENTRY_TAG = "moreEntry"

/** The spoken title of the popover: the name of the button that opens it (spec 17 §4.5, ADR-223). */
internal const val PANE_TITLE_MORE = "Más"

/** Test semantics: whether a popover row draws its icon in the active treatment (the shown section's row, UI-SPEC "Icons"). */
internal val MoreIconActive = SemanticsPropertyKey<Boolean>("MoreIconActive")
internal var SemanticsPropertyReceiver.moreIconActive by MoreIconActive

/** The popover wraps its content between 200 and 280 dp (UI-SPEC P-2); the menu of a task too. */
internal val PopoverMinWidth = 200.dp
internal val PopoverMaxWidth = 280.dp

/** A row is at least the 48 dp touch target (spec 17 §4.5). */
private val RowMinHeight = 48.dp

/**
 * From the thumb-side edge to the popover: the capsule's 18 dp edge margin (ADR-234), the 52 dp capsule and the 8 dp gap (UI-SPEC P-2),
 * so the popover opens beside the capsule on the content side.
 */
internal val PopoverEdgeOffset: Dp = ControlsEdge + CapsuleWidth + Spacing.sm

/**
 * From the navigation-bar inset to the bottom of the "Más" segment: the "+" margin `space.lg`, the 56 dp "+" and the
 * `space.md` gap above it (ListFrame's bottom stack), so the popover's bottom meets the segment's bottom.
 */
internal val PopoverBottomOffset: Dp = Spacing.lg + AddButtonSize + Spacing.md

/** The two list sections of the popover, then the ritual row (spec 17 §3.2). */
private val MoreSections = listOf(ListScreen.MIGRADAS, ListScreen.CANCELADAS)

/** The icon of a list section of the popover. */
private fun moreIcon(list: ListScreen): SectionIcon = when (list) {
    ListScreen.MIGRADAS -> DrawScope::drawMigradasIcon
    else -> DrawScope::drawCanceladasIcon
}

/**
 * The "Más" popover of the one-pane screen (spec 17 §3.2 "Flujo «Más»", §4.1 `MorePopover`; D8, D9, ADR-223): the "Más"
 * segment of the capsule, grown ([MorphSurface], spec 18 §3.4 row 4). While [visible], its scrim covers the whole container,
 * the capsule, the circles and the "+" included; it is a button "Cerrar" whose tap calls [onDismiss] and does nothing else,
 * and as the topmost hit it takes every touch over the window, so nothing under it is reached; a drag on it is consumed and
 * closes nothing (ADR-230 R-8). [onReopen] opens it again while it closes.
 *
 * The popover is a `GlassLevel.RAIL` surface with `radius.surface` and `glass.shadow`, beside the "Más" segment on the
 * content side of the capsule (left of it, or right of it for [ThumbSide.Start], ADR-226), [PopoverEdgeOffset] from the
 * thumb-side edge, its bottom at the segment's bottom ([PopoverBottomOffset] above the navigation bar) so it grows upward,
 * its top clamped at the status-bar inset + `space.sm`; 200 to 280 dp wide, wrapping its content (UI-SPEC P-2). Its spoken
 * title is "Más". Its three rows, Migradas, Canceladas and "Ritual de migración", are buttons of at least 48 dp with their
 * icon, active for the [shown] section, and their label in `bodyLarge`, which wraps and is never cut; the ritual row ends with
 * "✓ hecho hoy" while [ritualDoneToday]. No row has a selection background or marker. Choosing a list calls [onSelect];
 * the ritual row, which becomes the ritual, calls [onRitual] when [ritualEnabled], else only [onDismiss] (a read-only file, ADR-177). A press scales the
 * row to `press.scale.control` and brightens the whole popover (NAV-21, ADR-168).
 */
@Composable
fun MorePopover(
    visible: Boolean,
    shown: Screen,
    ritualDoneToday: Boolean,
    ritualEnabled: Boolean,
    thumbSide: ThumbSide,
    onSelect: (ListScreen) -> Unit,
    onRitual: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onReopen: () -> Unit = {},
) {
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navigationBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val start = thumbSide == ThumbSide.Start
    val host = LocalMorphHost.current
    val place = Modifier
        .fillMaxSize()
        .padding(
            start = if (start) PopoverEdgeOffset else 0.dp,
            top = statusBarTop + Spacing.sm,
            end = if (start) 0.dp else PopoverEdgeOffset,
            bottom = navigationBarBottom + PopoverBottomOffset,
        )
        .wrapContentSize(if (start) Alignment.BottomStart else Alignment.BottomEnd)
    val sources = remember { List(MoreSections.size + 1) { MutableInteractionSource() } }
    // One press feedback per row, always the same three in the same order.
    val presses = sources.map { rememberPressFeedback(it, MotionTokens.PRESS_SCALE_CONTROL) }
    MorphSurface(
        key = MorphKey.More,
        open = visible,
        kind = MorphKind.Anchored(place, GlassLevel.RAIL, brighten = presses.maxOf { it.brighten }),
        // The popover has no heading: its spoken title is the name of the button that opens it (spec 17 §4.5).
        title = PANE_TITLE_MORE,
        onDismiss = onDismiss,
        modifier = modifier,
        onReopen = onReopen,
    ) {
        Column(
            Modifier
                .widthIn(min = PopoverMinWidth, max = PopoverMaxWidth)
                .width(IntrinsicSize.Max)
                .verticalScroll(rememberScrollState())
                .padding(Spacing.sm),
        ) {
            val iconColors = navIconColors()
            MoreSections.forEachIndexed { index, list ->
                MoreRow(
                    label = list.displayName(),
                    icon = moreIcon(list),
                    active = shown == Screen.Entries(list),
                    iconColors = iconColors,
                    source = sources[index],
                    press = presses[index],
                    onClick = { onSelect(list) },
                    modifier = Modifier.morphOption(index),
                )
            }
            // In a read-only file the ritual's row only closes the popover.
            val ritualRow = Modifier.morphOption(MoreSections.size)
            val comesOut = if (host?.isRitualOfMenu == true) Modifier.morphSource(MorphKey.Ritual, radius = Radii.row) else Modifier
            MoreRow(
                label = RITUAL_MENU_ENTRY,
                icon = DrawScope::drawRitualIcon,
                active = shown == Screen.Ritual,
                iconColors = iconColors,
                source = sources[MoreSections.size],
                press = presses[MoreSections.size],
                onClick = if (ritualEnabled) onRitual else onDismiss,
                modifier = if (ritualEnabled) ritualRow.then(comesOut) else ritualRow.morphClose(),
                trailing = if (ritualDoneToday) RITUAL_DONE_TODAY_MARK else null,
            )
        }
    }
}

/**
 * One row of the popover: a button of at least 48 dp named by its [label] (and [trailing], read as shown), with its [icon] in
 * the active or inactive treatment, the label in `bodyLarge` that wraps with no line limit, and no selection background or
 * marker. It has no ripple: the press scale and the popover's brighten are its feedback. The menu of a task reuses it with
 * its own [tag] (spec 06 §3.4.4).
 */
@Composable
internal fun MoreRow(
    label: String,
    icon: SectionIcon,
    active: Boolean,
    iconColors: NavIconColors,
    source: MutableInteractionSource,
    press: PressFeedback,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: String? = null,
    tag: String = MORE_ENTRY_TAG,
) {
    val colors = LocalDotmarkColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = RowMinHeight)
            .testTag(tag)
            .graphicsLayer {
                scaleX = press.scale
                scaleY = press.scale
            }
            .clip(RoundedCornerShape(Radii.row))
            .semantics { moreIconActive = active }
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(IconSize)) { icon(iconColors, active) }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f).padding(start = Spacing.md, top = Spacing.md, bottom = Spacing.md),
        )
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                modifier = Modifier.padding(start = Spacing.sm),
            )
        }
    }
}
