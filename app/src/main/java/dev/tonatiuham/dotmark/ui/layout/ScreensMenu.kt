package dev.tonatiuham.dotmark.ui.layout

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.ui.components.ACTION_CLOSE
import dev.tonatiuham.dotmark.ui.displayName
import dev.tonatiuham.dotmark.ui.glass.GlassLevel
import dev.tonatiuham.dotmark.ui.glass.GlassSurface
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.motion.Springs
import dev.tonatiuham.dotmark.ui.motion.motionSpring
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing

/** Test tag of every entry of the menu. */
internal const val SCREENS_MENU_ENTRY_TAG = "screensMenuEntry"

/** The sixth entry of the menu (spec 14 section 3.2, UI-SPEC "Copywriting Contract"). */
internal const val RITUAL_MENU_ENTRY = "Ritual de migración"

/** The mark beside the ritual entry when the ritual was completed today (spec 10 section 3, ADR-093). */
internal const val RITUAL_DONE_TODAY_MARK = "✓ hecho hoy"

/** Minimum height of a menu entry: the 48 dp touch target (spec 01 section 6). */
private val EntryMinHeight = 48.dp

/** Width cap of the panel (UI-SPEC "ScreensMenu"). */
private val PanelMaxWidth = 320.dp

private const val PANEL_WIDTH_FRACTION = 0.8f

/** The five list entries of the menu, in order (spec 14 section 3.2); the ritual entry is the sixth, after them. */
private val MenuEntries = listOf(
    ListScreen.PENDIENTES,
    ListScreen.TERMINADAS,
    ListScreen.MIGRADAS,
    ListScreen.CANCELADAS,
    ListScreen.NOTAS,
)

/**
 * The screens menu (spec 14 section 3.2, ADR-050): an in-window glass side panel (`glass.blur.sheet`, 80% of the
 * container width, at most 320 dp) over a scrim, never a separate window. It enters and leaves with scale, opacity and
 * offset from the rail at the bottom corner of the [thumbSide] with `spring.bouncy`: the bottom end, or the bottom start
 * with "Modo zurdo" (D-09). The container is the window on the outer screen and the content pane on the inner one. Entries are 48 dp rows in a scrolling column, so a
 * large font scrolls instead of clipping; [current] carries the selection background and an accent marker (null while a
 * day view is shown, so no list is selected). Tapping
 * the scrim calls [onDismiss]; tapping an entry calls [onSelect]. The sixth entry, "Ritual de migración", calls
 * [onRitual] and carries "✓ hecho hoy" at its end while [ritualDoneToday] is true (spec 10, RIT-02).
 */
@Composable
fun ScreensMenu(
    visible: Boolean,
    current: ListScreen?,
    onSelect: (ListScreen) -> Unit,
    onRitual: () -> Unit,
    ritualDoneToday: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    thumbSide: ThumbSide = ThumbSide.End,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val panelWidth = minOf(maxWidth * PANEL_WIDTH_FRACTION, PanelMaxWidth)
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(MotionTokens.FADE_MS)),
            exit = fadeOut(tween(MotionTokens.FADE_MS)),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = SCRIM_ALPHA))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = ACTION_CLOSE,
                        role = Role.Button,
                        onClick = onDismiss,
                    ),
            )
        }
        // The panel opens from the thumb side (D-09, the mirror of ADR-167): it scales from the bottom corner of the rail and
        // slides in from that side, a quarter of its width.
        val start = thumbSide == ThumbSide.Start
        val towardRail = if (start) TransformOrigin(0f, 1f) else TransformOrigin(1f, 1f)
        val slideFrom: (Int) -> Int = { fullWidth -> if (start) -fullWidth / 4 else fullWidth / 4 }
        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(if (start) Alignment.BottomStart else Alignment.BottomEnd),
            enter = fadeIn(motionSpring(Springs.bouncy)) +
                scaleIn(motionSpring(Springs.bouncy), initialScale = 0.8f, transformOrigin = towardRail) +
                slideInHorizontally(motionSpring<IntOffset>(Springs.bouncy), slideFrom),
            exit = fadeOut(motionSpring(Springs.bouncy)) +
                scaleOut(motionSpring(Springs.bouncy), targetScale = 0.8f, transformOrigin = towardRail) +
                slideOutHorizontally(motionSpring<IntOffset>(Springs.bouncy), slideFrom),
        ) {
            GlassSurface(
                level = GlassLevel.SHEET,
                shape = RoundedCornerShape(Radii.surface),
                modifier = Modifier
                    .systemBarsPadding()
                    .padding(Spacing.lg)
                    .width(panelWidth)
                    // The menu has no heading: its spoken title is the name of the rail button that opens it (ADR-180).
                    .semantics { paneTitle = DESCRIPTION_SCREENS },
            ) {
                Column(
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(Spacing.sm),
                ) {
                    MenuEntries.forEach { screen ->
                        MenuEntry(name = screen.displayName(), selected = screen == current, onClick = { onSelect(screen) })
                    }
                    MenuEntry(
                        name = RITUAL_MENU_ENTRY,
                        selected = false,
                        onClick = onRitual,
                        trailing = if (ritualDoneToday) RITUAL_DONE_TODAY_MARK else null,
                    )
                }
            }
        }
    }
}

/**
 * One 48 dp row of a list of destinations: the screens menu and the screens of the left panel share it, so the selected
 * look is one. The selected row has the `selection` background and the [SelectionMarker]; a long [name] wraps onto more
 * lines instead of being cut (UI-SPEC Q8). [tag] is the test tag of the row, so the two lists do not collide.
 */
@Composable
internal fun MenuEntry(
    name: String,
    selected: Boolean,
    onClick: () -> Unit,
    trailing: String? = null,
    tag: String = SCREENS_MENU_ENTRY_TAG,
) {
    val colors = LocalDotmarkColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = EntryMinHeight)
            .testTag(tag)
            .clip(RoundedCornerShape(Radii.row))
            .background(if (selected) colors.selection else Color.Transparent)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SelectionMarker(selected)
        Text(
            text = name,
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

/** Test tag of the [SelectionMarker] of the selected row only; an unselected row's marker space carries no tag. */
internal const val SELECTION_MARKER_TAG = "selectionMarker"

/**
 * The 4 x 24 dp accent marker of the selected row (UI-SPEC accent list, item 2, extended to the rows of the left panel by
 * Q9); the space is kept on the rows that are not selected.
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

/** The scrim over the list while the menu is open. The specs name the scrim but give no opacity; 0.32 is the M3 default. */
private const val SCRIM_ALPHA = 0.32f
