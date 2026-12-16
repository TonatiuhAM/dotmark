package dev.tonatiuham.dotmark.ui.filter

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.domain.projection.DayFilter
import dev.tonatiuham.dotmark.domain.projection.DAY_LAST_SEVEN_LABEL
import dev.tonatiuham.dotmark.domain.projection.DAY_TODAY_LABEL
import dev.tonatiuham.dotmark.domain.projection.DAY_YESTERDAY_LABEL
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing

/** Area label of the day part of the filter (ADR-264 P-2). */
internal const val LABEL_DAY = "Día"

/** Click label of an unselected shortcut chip; the selected one is read with [ACTION_REMOVE_FILTER_TAG] (UI-SPEC "Spoken strings"). */
internal const val ACTION_CHOOSE_DAY = "Elegir"

/** Test tags of the shortcut chips of the sheet: this prefix plus [DAY_SHORTCUT_IDS] of the chip. */
internal const val FILTER_DAY_TAG_PREFIX = "filterDay:"

/** The shortcut chips of the day part, in the order they are drawn (ADR-264 D-04) and the id each one has in a test tag. */
private val DayShortcuts: List<Triple<DayFilter, String, String>> = listOf(
    Triple(DayFilter.Today, "today", DAY_TODAY_LABEL),
    Triple(DayFilter.Yesterday, "yesterday", DAY_YESTERDAY_LABEL),
    Triple(DayFilter.LastSevenDays, "last7", DAY_LAST_SEVEN_LABEL),
)

/** The 48 dp touch box of a chip and the 32 dp the chip itself is drawn with (spec 01 section 6, UI-SPEC "Shortcut chips"). */
private val Target = 48.dp
private val ChipHeight = 32.dp

/**
 * The «Día» block of the filter options (ADR-264 D-04, P-2, P-3): the area label and the shortcut chips «Hoy», «Ayer» and
 * «Últimos 7 días», mutually exclusive, each drawn neutral (the selected one with the `selection` fill) and with no accent. A
 * tap reports the chip tapped to [onChange]; the shared rules of [FilterSelection.chooseDay] decide that the selected one
 * removes the day. [tagPrefix] is the test tag of this copy plus the id of the chip, so the sheet and the inline filter can
 * be on screen together.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DayFilterBlock(
    days: DayFilter?,
    onChange: (DayFilter) -> Unit,
    tagPrefix: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        AreaLabel(LABEL_DAY)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            DayShortcuts.forEach { (shortcut, id, text) ->
                DayChoiceChip(
                    label = text,
                    selected = days == shortcut,
                    tag = tagPrefix + id,
                    onClick = { onChange(shortcut) },
                )
            }
        }
    }
}

/** One shortcut chip: a selectable choice of 32 dp inside a 48 dp touch box, filled with `selection` when it is the day. */
@Composable
private fun DayChoiceChip(label: String, selected: Boolean, tag: String, onClick: () -> Unit) {
    val colors = LocalDotmarkColors.current
    val fade = tween<Color>(if (LocalReduceMotion.current) MotionTokens.FADE_REDUCED_MS else MotionTokens.FADE_MS)
    val fill by animateColorAsState(if (selected) colors.selection else Color.Transparent, fade, label = "dayChipFill")
    val text by animateColorAsState(if (selected) colors.textPrimary else colors.textSecondary, fade, label = "dayChipText")
    val shape = RoundedCornerShape(Radii.chip)
    Box(
        modifier = Modifier
            .heightIn(min = Target)
            .testTag(tag)
            .semantics(mergeDescendants = true) { this.selected = selected }
            .clickable(onClickLabel = if (selected) ACTION_REMOVE_FILTER_TAG else ACTION_CHOOSE_DAY, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = ChipHeight)
                .clip(shape)
                .background(fill)
                .border(1.dp, colors.overlay, shape)
                .padding(horizontal = Spacing.md),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = label, style = MaterialTheme.typography.labelLarge, color = text)
        }
    }
}
