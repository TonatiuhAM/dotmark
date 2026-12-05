package dev.tonatiuham.dotmark.ui.ritual

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.domain.projection.RowKind
import dev.tonatiuham.dotmark.domain.ritual.RitualCard
import dev.tonatiuham.dotmark.ui.components.StateIndicator
import dev.tonatiuham.dotmark.ui.components.StateMark
import dev.tonatiuham.dotmark.ui.components.SwipeAction
import dev.tonatiuham.dotmark.ui.components.SwipeRow
import dev.tonatiuham.dotmark.ui.components.TagChipRow
import dev.tonatiuham.dotmark.ui.glass.GlassLevel
import dev.tonatiuham.dotmark.ui.glass.GlassSurface
import dev.tonatiuham.dotmark.ui.motion.Haptics
import dev.tonatiuham.dotmark.ui.motion.LocalHaptics
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing

/** Test tag of the card of the ritual. */
internal const val RITUAL_CARD_TAG = "ritualCard"

/** Test tag of each child entry shown on the card. */
internal const val RITUAL_CHILD_TAG = "ritualChild"

/** A haptic that plays nothing: the circle of the card is a ritual decision, which plays `haptic.ritualDecision` instead of `haptic.check`. */
private val NoHaptics = Haptics { }

/**
 * The card of the migration ritual (spec 10 sections 3 and 4, UI-SPEC "MigrationCard / Ritual"): a `glass.blur.sheet`
 * surface with `radius.sheet` holding the state circle (a tap decides Hecha), the text of [card] wrapping without
 * truncation, its tag chips, the date label and its child entries (ADR-150, ADR-159: the direct children only, each
 * in the style of its own state and read-only). The card is wrapped in a [SwipeRow], so a swipe to the right decides
 * Migrar and a swipe to the left decides Cancelar. Every decision goes through [onDecide]; while [enabled] is false
 * (a write is running, or the card is leaving) the circle and the swipes do nothing.
 */
@Composable
fun MigrationCard(
    card: RitualCard,
    dateLabel: String,
    tagColor: (String) -> Color,
    enabled: Boolean,
    onDecide: (Decision) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalDotmarkColors.current
    // A queued task is PENDING or UNKNOWN (ADR-152): both swipe right and left, and both are marked done by the circle.
    val state = remember(card) { (card.model.kindAt(card.index) as? LineKind.Task)?.state ?: TaskState.PENDING }
    val kind = RowKind.Task(state)
    SwipeRow(
        kind = kind,
        onSwipe = { action ->
            if (enabled) {
                when (action) {
                    SwipeAction.MIGRATE -> onDecide(Decision.MIGRATE)
                    SwipeAction.CANCEL -> onDecide(Decision.CANCEL)
                    SwipeAction.UNMIGRATE, SwipeAction.UNCANCEL -> Unit
                }
            }
        },
        modifier = modifier.fillMaxWidth(),
    ) {
        GlassSurface(
            level = GlassLevel.SHEET,
            shape = RoundedCornerShape(Radii.sheet),
            modifier = Modifier.fillMaxWidth().testTag(RITUAL_CARD_TAG),
        ) {
            // The card can be taller than the window with many children: its content scrolls, vertically only.
            Column(Modifier.verticalScroll(rememberScrollState()).padding(Spacing.md)) {
                Row(verticalAlignment = Alignment.Top) {
                    CompositionLocalProvider(LocalHaptics provides NoHaptics) {
                        StateIndicator(kind = kind, onTap = { if (enabled) onDecide(Decision.DONE) })
                    }
                    Column(Modifier.weight(1f).padding(top = Spacing.md, end = Spacing.md, bottom = Spacing.sm)) {
                        if (card.text.isNotEmpty()) {
                            Text(text = card.text, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                        }
                        if (card.tags.isNotEmpty()) {
                            TagChipRow(tags = card.tags, tagColor = tagColor, modifier = Modifier.padding(top = Spacing.sm))
                        }
                        if (dateLabel.isNotEmpty()) {
                            Text(
                                text = dateLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(top = Spacing.xs),
                            )
                        }
                    }
                }
                card.children.forEach { child -> ChildEntry(child) }
            }
        }
    }
}

/** One child entry of the card: the mark of its own state and its text, read-only (ADR-150). */
@Composable
private fun ChildEntry(row: EntryRow) {
    val colors = LocalDotmarkColors.current
    val struck = (row.kind as? RowKind.Task)?.state.let { it == TaskState.DONE || it == TaskState.CANCELLED }
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = Spacing.md, end = Spacing.md, bottom = Spacing.sm).testTag(RITUAL_CHILD_TAG),
        verticalAlignment = Alignment.Top,
    ) {
        StateMark(kind = row.kind)
        if (row.text.isNotEmpty()) {
            Text(
                text = row.text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (struck) colors.textDim else colors.textPrimary,
                textDecoration = if (struck) TextDecoration.LineThrough else null,
                modifier = Modifier.weight(1f).padding(start = Spacing.sm, top = Spacing.xs),
            )
        }
    }
}
