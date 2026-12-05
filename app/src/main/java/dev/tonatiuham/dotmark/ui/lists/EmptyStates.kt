package dev.tonatiuham.dotmark.ui.lists

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.tonatiuham.dotmark.domain.projection.ListScreen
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

/** The empty state of a loaded file with nothing to list on [screen]; it is one more item of the list, never a screen. */
@Composable
fun EmptyState(screen: ListScreen, modifier: Modifier = Modifier) {
    val colors = LocalDotmarkColors.current
    Column(modifier = modifier.fillMaxWidth().padding(vertical = Spacing.xxl)) {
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
