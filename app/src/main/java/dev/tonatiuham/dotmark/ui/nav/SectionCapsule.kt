package dev.tonatiuham.dotmark.ui.nav

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.ui.Screen
import dev.tonatiuham.dotmark.ui.displayName
import dev.tonatiuham.dotmark.ui.glass.GlassLevel
import dev.tonatiuham.dotmark.ui.glass.GlassSurface
import dev.tonatiuham.dotmark.ui.layout.DESCRIPTION_MORE
import dev.tonatiuham.dotmark.ui.layout.IconSize
import dev.tonatiuham.dotmark.ui.layout.NavIconColors
import dev.tonatiuham.dotmark.ui.layout.RITUAL_MENU_ENTRY
import dev.tonatiuham.dotmark.ui.layout.SectionIcon
import dev.tonatiuham.dotmark.ui.layout.drawMoreIcon
import dev.tonatiuham.dotmark.ui.layout.navIconColors
import dev.tonatiuham.dotmark.ui.layout.sectionIcon
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.motion.PressFeedback
import dev.tonatiuham.dotmark.ui.motion.rememberPressFeedback
import dev.tonatiuham.dotmark.ui.theme.Spacing

/** Test tag of the section capsule. */
internal const val SECTION_CAPSULE_TAG = "sectionCapsule"

/** A segment of the capsule is 52 x 52 dp, its own touch target (spec 17 §3.2, §4.5; D14). */
internal val CapsuleSegmentSize = CIRCLE_SIZE_DP.dp

/** The capsule is as wide as a segment, with a radius of half its width (UI-SPEC "Material", SectionCapsule row). */
internal val CapsuleWidth = CapsuleSegmentSize

/** The capsule's pill is a 44 dp circle, inset `space.xs` from the capsule on every side (UI-SPEC P-1). */
private val CapsulePillInset = Spacing.xs

/** The three sections with their own segment, top to bottom; the fourth segment is "Más" (spec 17 §3.2). */
private val CapsuleSections = listOf(ListScreen.PENDIENTES, ListScreen.NOTAS, ListScreen.TERMINADAS)

/** RED stub of plan 05.1-10: test semantics of the segment whose icon is drawn active. */
internal val ActiveIcon = androidx.compose.ui.semantics.SemanticsPropertyKey<Boolean>("ActiveIcon")

/** The "Más" segment, the last of the four. */
private const val MORE_SLOT = 3

/** The name "Más" says as its state while [screen] sits inside it (spec 17 §4.5): Migradas, Canceladas or the ritual. */
private fun nameInMore(screen: Screen): String? = when (screen) {
    is Screen.Entries -> screen.list.displayName()
    Screen.Ritual -> RITUAL_MENU_ENTRY
    is Screen.Day, Screen.Settings -> null
}

/**
 * The section capsule of the one-pane screen (spec 17 §3.2, §4.1 `SectionCapsule`; D1, D9, D14): one vertical glass
 * capsule (`GlassLevel.RAIL`, radius 26 dp, `glass.shadow`) 52 dp wide with four 52 x 52 dp segments, Pendientes, Notas,
 * Terminadas and "Más" from top to bottom, in one `selectableGroup`. Each segment is a `Role.Tab` named for TalkBack; the
 * segment of [shown] (by [pillSlot] on one pane) is the selected one and draws its icon active. While [shown] is Migradas,
 * Canceladas or the ritual the "Más" segment is the selected one, draws that section's icon active instead of its three dots
 * and says the section's name as its state (D9, ADR-232). A day view or the settings select none (spec 17 §3.5).
 *
 * The [LiquidPill][drawLiquidPill] is drawn behind the icons in the draw phase at [indicator]'s animated position: a 44 dp
 * circle inset `space.xs` (P-1), its height stretched along its travel by [SectionIndicatorState.stretch] (P-13, never with
 * reduce motion) around its own center, faded by the indicator's alpha (P-14). A press scales the segment to
 * `press.scale.control` 0,92 and brightens the whole capsule (NAV-20, NAV-21, ADR-168). A tap on Pendientes, Notas or
 * Terminadas calls [onSection]; a tap on "Más" calls [onMore]; neither writes to the file. The capsule carries the test
 * semantics [PillSlot] and [PillVisible]. It has no drag: that is plan 05.1-10.
 */
@Composable
fun SectionCapsule(
    shown: Screen,
    indicator: SectionIndicatorState,
    onSection: (ListScreen) -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val iconColors = navIconColors()
    val pill = liquidPillColors()
    val reduceMotion = LocalReduceMotion.current
    val slot = pillSlot(shown, NavForm.ONE_PANE)
    val sources = remember { List(MORE_SLOT + 1) { MutableInteractionSource() } }
    // One press feedback per segment, always the same four in the same order.
    val presses = sources.map { rememberPressFeedback(it, MotionTokens.PRESS_SCALE_CONTROL) }
    GlassSurface(
        level = GlassLevel.RAIL,
        shape = RoundedCornerShape(CapsuleWidth / 2),
        brighten = presses.maxOf { it.brighten },
        shadow = true,
        modifier = modifier
            .width(CapsuleWidth)
            .testTag(SECTION_CAPSULE_TAG)
            .semantics {
                pillSlot = indicator.targetSlot
                pillVisible = indicator.targetSlot != null
            },
    ) {
        Column(
            Modifier
                .selectableGroup()
                .drawBehind {
                    val segment = CapsuleSegmentSize.toPx()
                    val inset = CapsulePillInset.toPx()
                    val diameter = segment - 2 * inset
                    val height = diameter * indicator.stretch(CapsuleSegmentSize.value, reduceMotion)
                    val centerY = (indicator.position.value + 0.5f) * segment
                    drawLiquidPill(
                        topLeft = Offset(inset, centerY - height / 2f),
                        size = Size(diameter, height),
                        cornerRadius = diameter / 2f,
                        fill = pill.fill,
                        rimTop = pill.rimTop,
                        rimSide = pill.rimSide,
                        alpha = indicator.alpha.value,
                    )
                },
        ) {
            CapsuleSections.forEachIndexed { index, list ->
                val selected = slot == index
                CapsuleSegment(
                    description = list.displayName(),
                    selected = selected,
                    stateDescription = null,
                    source = sources[index],
                    press = presses[index],
                    onClick = { onSection(list) },
                    icon = sectionIcon(Screen.Entries(list)) ?: DrawScope::drawMoreIcon,
                    active = selected,
                    iconColors = iconColors,
                )
            }
            val inMore = slot == MORE_SLOT
            CapsuleSegment(
                description = DESCRIPTION_MORE,
                selected = inMore,
                stateDescription = if (inMore) nameInMore(shown) else null,
                source = sources[MORE_SLOT],
                press = presses[MORE_SLOT],
                onClick = onMore,
                icon = (if (inMore) sectionIcon(shown) else null) ?: DrawScope::drawMoreIcon,
                active = inMore,
                iconColors = iconColors,
            )
        }
    }
}

/**
 * One 52 x 52 dp segment: a selectable `Role.Tab` named [description], with [stateDescription] when given, that scales by
 * [press] and draws [icon] centered in its active or inactive treatment. It has no ripple: the press scale and the capsule's
 * brighten are its feedback.
 */
@Composable
private fun CapsuleSegment(
    description: String,
    selected: Boolean,
    stateDescription: String?,
    source: MutableInteractionSource,
    press: PressFeedback,
    onClick: () -> Unit,
    icon: SectionIcon,
    active: Boolean,
    iconColors: NavIconColors,
) {
    Box(
        modifier = Modifier
            .size(CapsuleSegmentSize)
            .graphicsLayer {
                scaleX = press.scale
                scaleY = press.scale
            }
            .semantics {
                contentDescription = description
                if (stateDescription != null) this.stateDescription = stateDescription
            }
            .selectable(
                selected = selected,
                interactionSource = source,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(IconSize)) { icon(iconColors, active) }
    }
}
