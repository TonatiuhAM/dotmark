package dev.tonatiuham.dotmark.ui.lists

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.ui.filter.CLEAR_FILTER_LABEL
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Spacing

/** The heading of the empty state of [screen] (UI-SPEC "Copywriting Contract"). */
internal fun emptyHeading(screen: ListScreen): String = when (screen) {
    ListScreen.PENDIENTES -> "No tienes tareas pendientes"
    ListScreen.TERMINADAS -> "Aún no hay tareas terminadas"
    ListScreen.MIGRADAS -> "Aún no hay tareas migradas"
    ListScreen.CANCELADAS -> "Aún no hay tareas canceladas"
    ListScreen.NOTAS -> "Aún no hay notas"
}

/** The body of the empty state of [screen]; only Pendientes has one, which points at the "+". */
internal fun emptyBody(screen: ListScreen): String? =
    if (screen == ListScreen.PENDIENTES) "Toca + para agregar una." else null

/** Test tag of the empty state. */
internal const val EMPTY_STATE_TAG = "emptyState"

/** The empty state of a loaded file with nothing to list on [screen]; it is one more item of the list, never a screen. */
@Composable
fun EmptyState(screen: ListScreen, modifier: Modifier = Modifier) {
    val colors = LocalDotmarkColors.current
    Column(modifier = modifier.fillMaxWidth().padding(vertical = Spacing.xxl).testTag(EMPTY_STATE_TAG)) {
        Text(
            text = emptyHeading(screen),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textPrimary,
        )
        emptyBody(screen)?.let { body ->
            Text(
                text = body,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textSecondary,
                modifier = Modifier.padding(top = Spacing.xs),
            )
        }
    }
}

/** The message of the empty-by-filter state (UI-SPEC "Copywriting Contract", spec 01 section 9). */
internal const val FILTER_EMPTY_TEXT = "Ninguna entrada cumple el filtro"

/** The heading when a filter hides every pending task and only the notes of today are left (ADR-264 Q-1). */
internal const val EMPTY_PENDING_BY_FILTER = "Ninguna tarea cumple el filtro"

/** Test tags of the empty-by-filter state and of its action. */
internal const val FILTER_EMPTY_TAG = "filterEmptyState"
internal const val FILTER_EMPTY_CLEAR_TAG = "filterEmptyClear"

/**
 * The empty-by-filter state of a screen that has entries but none meets the active filter: the message and the
 * "Quitar filtro" action ([onClear]); the [heading] is the message of the whole screen unless a filter only hid the pending
 * tasks ([EMPTY_PENDING_BY_FILTER]). Like [EmptyState] it is one more item of the list, never a screen of its own.
 */
@Composable
fun FilterEmptyState(onClear: () -> Unit, modifier: Modifier = Modifier, heading: String = FILTER_EMPTY_TEXT) {
    val colors = LocalDotmarkColors.current
    Column(modifier = modifier.fillMaxWidth().padding(vertical = Spacing.xxl).testTag(FILTER_EMPTY_TAG)) {
        Text(
            text = heading,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textPrimary,
        )
        TextButton(
            onClick = onClear,
            modifier = Modifier.padding(top = Spacing.xs).heightIn(min = 48.dp).testTag(FILTER_EMPTY_CLEAR_TAG),
            colors = ButtonDefaults.textButtonColors(contentColor = colors.textPrimary),
        ) {
            Text(text = CLEAR_FILTER_LABEL, style = MaterialTheme.typography.labelLarge)
        }
    }
}
