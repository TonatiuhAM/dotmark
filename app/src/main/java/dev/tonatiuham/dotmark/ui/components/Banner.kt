package dev.tonatiuham.dotmark.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.ui.glass.GlassLevel
import dev.tonatiuham.dotmark.ui.glass.GlassSurface
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing

/** Size of the `warning` mark at the start of a banner. */
private val MarkSize = 8.dp

/** Minimum size of the action of a banner: the 48 dp touch target (spec 01 section 6). */
private val ActionTarget = 48.dp

/** The action of a format banner (UI-SPEC "Copywriting Contract"). */
internal const val ACTION_REVIEW = "Revisar"

/**
 * A discreet notice at the top of the screen (spec 03 section 3.9, spec 04 section 3.8): a glass surface
 * (`glass.blur.rail`, `radius.surface`) with a `warning` mark, the [text] wrapping onto as many lines as it needs and an
 * optional action. The action is shown only when both [actionLabel] and [onAction] are given; [actionModifier] is for its
 * button alone.
 */
@Composable
fun Banner(
    text: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    actionModifier: Modifier = Modifier,
) {
    val colors = LocalDotmarkColors.current
    GlassSurface(
        level = GlassLevel.RAIL,
        shape = RoundedCornerShape(Radii.surface),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = Spacing.md, top = Spacing.xs, bottom = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(MarkSize).background(colors.warning, CircleShape))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary,
                modifier = Modifier
                    .weight(1f)
                    // A banner that appears (a failed or discarded write, a conflict) is read out by TalkBack (review WR-08).
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .padding(horizontal = Spacing.md, vertical = Spacing.sm),
            )
            if (actionLabel != null && onAction != null) {
                Box(
                    modifier = actionModifier
                        .heightIn(min = ActionTarget)
                        .widthIn(min = ActionTarget)
                        .clickable(role = Role.Button, onClick = onAction)
                        .padding(horizontal = Spacing.md),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = actionLabel, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                }
            }
        }
    }
}

/** The text of the `.sync-conflict` banner: singular for one name, plural with the names joined by ", " otherwise. */
internal fun syncConflictBannerText(names: List<String>): String =
    if (names.size == 1) {
        "Hay un archivo de conflicto de Syncthing: ${names.single()}"
    } else {
        "Hay archivos de conflicto de Syncthing: ${names.joinToString(", ")}"
    }

/** The text of the format banner: "Hay 1 problema de formato" for one, "Hay N problemas de formato" otherwise. */
internal fun formatBannerText(count: Int): String =
    if (count == 1) "Hay 1 problema de formato" else "Hay $count problemas de formato"

/**
 * The banner of the `.sync-conflict` files next to the active file (SC-04). The names are plain text of files the
 * repository matched against the active file's name (T-04-20).
 */
@Composable
fun SyncConflictBanner(names: List<String>, modifier: Modifier = Modifier) {
    Banner(text = syncConflictBannerText(names), modifier = modifier)
}

/**
 * The banner of the format problems of the file (spec 03 section 3.9); [onReview] opens their list, and [actionModifier] is
 * for the button that does.
 */
@Composable
fun FormatBanner(count: Int, onReview: () -> Unit, modifier: Modifier = Modifier, actionModifier: Modifier = Modifier) {
    Banner(
        text = formatBannerText(count),
        modifier = modifier,
        actionLabel = ACTION_REVIEW,
        onAction = onReview,
        actionModifier = actionModifier,
    )
}
