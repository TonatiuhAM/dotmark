package dev.tonatiuham.dotmark.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.data.RecentFile
import dev.tonatiuham.dotmark.ui.layout.SelectionMarker
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing

/** At most this many recent files are listed, in the settings and in the left panel (D-13, spec 04 section 3.2, D-16). */
internal const val MAX_LISTED_RECENTS = 5

/** Every control is at least 48 dp (spec 01 section 6). */
private val Target = 48.dp

/**
 * One recent file as the settings and the left panel draw it (ADR-176 point 74, ADR-196, amended by ADR-209): a 48 dp row with
 * its [label] on one line (a middle ellipsis when it does not fit) that opens it. The label is the file name, with its parent
 * folder when two listed recents share a name (`recentLabels`, C-02); the stored path stays the identity of the row: TalkBack
 * reads the full path (`recent.path` as the content description of the label), "Quitar" is described with it, and the tap opens it.
 * An unavailable file is dimmed (`textDim`), does not react to a tap and offers "Quitar", which only forgets it (the file on
 * disk is not touched); it has no message text.
 *
 * With [selected] (the active file in the panel) the row has the `selection` background and the shared [SelectionMarker]
 * (UI-SPEC accent list, item 2, Q9), is exposed as selected and a tap does nothing (ADR-176 point 74). [reserveMarker] keeps
 * the marker's space on the rows that are not selected, so the labels of the panel line up; the settings leave it off, so
 * their look does not change.
 */
@Composable
internal fun RecentFileRow(
    recent: RecentFile,
    label: String,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
    rowTag: String,
    removeTag: String,
    selected: Boolean = false,
    reserveMarker: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = LocalDotmarkColors.current
    val withMarker = selected || reserveMarker
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Target)
            .testTag(rowTag)
            .then(
                if (selected) {
                    Modifier.clip(RoundedCornerShape(Radii.row)).background(colors.selection)
                } else {
                    Modifier
                },
            )
            // In the panel every row says whether it is the selected one; the settings list carries no selection state. The row
            // merges its label, so a screen reader stops on one node that reads the path and the state together, also on the
            // active and the unavailable rows, which have no click of their own (review WR-02). "Quitar" stays its own button.
            .then(if (withMarker) Modifier.semantics(mergeDescendants = true) { this.selected = selected } else Modifier)
            // The active file is already shown: its tap does nothing. An unavailable file does not react either.
            .then(if (recent.available && !selected) Modifier.clickable(role = Role.Button, onClick = onOpen) else Modifier)
            .then(if (withMarker) Modifier.padding(horizontal = Spacing.md) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        if (withMarker) SelectionMarker(selected)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (recent.available) colors.textPrimary else colors.textDim,
            maxLines = 1,
            overflow = TextOverflow.MiddleEllipsis,
            modifier = Modifier.weight(1f).semantics { contentDescription = recent.path },
        )
        if (!recent.available) {
            SettingsButton(
                label = ACTION_REMOVE_RECENT,
                onClick = onRemove,
                description = "$ACTION_REMOVE_RECENT ${recent.path}",
                modifier = Modifier.testTag(removeTag),
            )
        }
    }
}
