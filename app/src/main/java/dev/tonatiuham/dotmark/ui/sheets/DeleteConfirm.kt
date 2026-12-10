package dev.tonatiuham.dotmark.ui.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.tonatiuham.dotmark.ui.components.ActionPill
import dev.tonatiuham.dotmark.ui.components.ActionPillLook
import dev.tonatiuham.dotmark.ui.components.drawBinIcon
import dev.tonatiuham.dotmark.ui.morph.MorphKey
import dev.tonatiuham.dotmark.ui.morph.MorphKind
import dev.tonatiuham.dotmark.ui.morph.MorphSurface
import dev.tonatiuham.dotmark.ui.morph.morphClose
import dev.tonatiuham.dotmark.ui.theme.GlassTokens
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Spacing

/** Test tag of the "Borrar" that deletes, which has the label of the one of the edit panel. */
internal const val DELETE_CONFIRM_TAG = "deleteConfirm"

/** What the confirmation of a delete asks (ADR-242 (a)). */
internal const val TEXT_DELETE_TASK = "¿Borrar esta tarea?"
internal const val TEXT_DELETE_NOTE = "¿Borrar esta nota?"

/** What goes with an entry that has [children], or null if it has none (ADR-242 (a)). */
internal fun deleteChildrenSentence(children: Int): String? = when (children) {
    0 -> null
    1 -> "También se borrará su hija."
    else -> "También se borrarán sus $children hijas."
}

/**
 * The confirmation of a delete (spec 06 section 3.4.3, ADR-241): the glass panel "Borrar" of the edit panel becomes, over
 * it. It says that the task, or the note if [isNote], goes and how many [children] go with it: all of those that would.
 * [onConfirm], its own "Borrar", is the only thing that deletes. "Dejar como está", its scrim and "Atrás" call [onCancel].
 *
 * It is drawn over the foot of the edit panel, whose "Borrar" is at the left; here that is at the right, so a second quick
 * tap in the same place finds nothing that deletes.
 */
@Composable
fun DeleteConfirm(
    isNote: Boolean,
    children: Int,
    busy: Boolean,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    onReopen: () -> Unit = {},
) {
    val colors = LocalDotmarkColors.current
    MorphSurface(
        key = MorphKey.Delete,
        open = visible,
        kind = MorphKind.Panel,
        title = ACTION_DELETE,
        onDismiss = onCancel,
        modifier = modifier,
        onReopen = onReopen,
    ) {
        Text(
            text = if (isNote) TEXT_DELETE_NOTE else TEXT_DELETE_TASK,
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        deleteChildrenSentence(children)?.let { sentence ->
            Text(
                text = sentence,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary,
                modifier = Modifier.padding(top = Spacing.sm),
            )
        }
        Row(
            // The panel scrolls, so the edge of the buttons needs some room not to be cut.
            modifier = Modifier.fillMaxWidth().padding(top = Spacing.xxl, bottom = GlassTokens.rimWidth),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) {
                ActionPill(ACTION_LEAVE_AS_IS, onCancel, Modifier.morphClose(), enabled = !busy)
            }
            ActionPill(
                label = ACTION_DELETE,
                onClick = onConfirm,
                modifier = Modifier.testTag(DELETE_CONFIRM_TAG),
                look = ActionPillLook.DELETE,
                icon = DrawScope::drawBinIcon,
                enabled = !busy,
            )
        }
    }
}
