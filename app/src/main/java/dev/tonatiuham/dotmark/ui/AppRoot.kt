package dev.tonatiuham.dotmark.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.projection.ProjectedList
import dev.tonatiuham.dotmark.domain.projection.RowKind
import dev.tonatiuham.dotmark.ui.layout.ScreensMenu
import dev.tonatiuham.dotmark.ui.layout.Shell
import dev.tonatiuham.dotmark.ui.motion.LocalHaptics
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.rememberSystemReduceMotion
import dev.tonatiuham.dotmark.ui.motion.rememberViewHaptics
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors

/**
 * Root screen. A loaded file is shown in the glass [Shell] (rail, "+", screens menu); every other `RepositoryState`
 * is still rendered with its UI-SPEC copy, and the glass state cards replace those plain Texts in later plans without
 * changing this `when`.
 */
@Composable
fun AppRoot(viewModel: AppViewModel) {
    RepositoryLifecycleEffect(viewModel.repository)
    CompositionLocalProvider(
        LocalHaptics provides rememberViewHaptics(),
        LocalReduceMotion provides rememberSystemReduceMotion(),
    ) {
        val state by viewModel.repositoryState.collectAsStateWithLifecycle()
        val screen by viewModel.screen.collectAsStateWithLifecycle()
        val menuOpen by viewModel.menuOpen.collectAsStateWithLifecycle()
        val current by viewModel.current.collectAsStateWithLifecycle()
        // Back closes the menu first, then returns to Pendientes; at Pendientes it is not intercepted (leaves the app).
        BackHandler(enabled = menuOpen || screen != Screen.Home) { viewModel.onBack() }
        when (state) {
            is RepositoryState.Loaded -> {
                val list = current
                val shown = screen
                if (list != null && shown is Screen.Entries) {
                    EntriesScreen(viewModel, shown, list, menuOpen)
                }
            }
            RepositoryState.Loading -> LinearProgressIndicator(
                Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = "Cargando" },
            )
            RepositoryState.NoFile -> Text("Antes de empezar")
            RepositoryState.NoPermission -> Text("Falta el acceso a los archivos")
            is RepositoryState.NotFound -> Text("No se encontró el archivo")
            is RepositoryState.ReadOnly ->
                Text("El archivo no está en UTF-8, así que solo se puede leer. dotmark no lo modificará.")
            is RepositoryState.ReadFailed -> Text("No se pudo leer o escribir el archivo. Revisa que siga ahí.")
        }
    }
}

@Composable
private fun EntriesScreen(viewModel: AppViewModel, screen: Screen.Entries, list: ProjectedList, menuOpen: Boolean) {
    // One scroll state per screen: a new screen starts at the top, a configuration change keeps the position.
    val listState = key(screen) { rememberLazyListState() }
    Shell(
        title = screen.list.displayName(),
        listState = listState,
        filterActive = false,
        onScreens = viewModel::openMenu,
        onFilter = {}, // The filter sheet arrives in plan 04-15.
        onSettings = {}, // The settings screen arrives in plan 04-17.
        onAdd = {}, // The composer arrives in plan 04-13.
        banners = {},
        list = {
            items(list.rows, key = { it.key }) { row ->
                // Interim row of plan 04-01; plan 04-12 swaps it for the TaskRow and NoteRow components. The circle
                // stays on Pendientes only, where its action (complete) is the one already proven.
                PlainEntryRow(
                    row = row,
                    showCircle = screen.list == ListScreen.PENDIENTES && row.kind is RowKind.Task,
                    onCircleTap = { viewModel.onCircleTap(list, row) },
                )
            }
        },
        overlays = {
            ScreensMenu(
                visible = menuOpen,
                current = screen.list,
                onSelect = { viewModel.navigate(Screen.Entries(it)) },
                onDismiss = viewModel::closeMenu,
            )
        },
    )
}

@Composable
private fun PlainEntryRow(row: EntryRow, showCircle: Boolean, onCircleTap: () -> Unit) {
    val colors = LocalDotmarkColors.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (showCircle) {
            IconButton(
                onClick = onCircleTap,
                modifier = Modifier
                    .size(48.dp)
                    .semantics { contentDescription = "Marcar como hecha" },
            ) {
                Box(
                    Modifier
                        .size(20.dp)
                        .border(2.dp, colors.textPrimary, CircleShape),
                )
            }
        }
        Text(row.text, color = colors.textPrimary, style = MaterialTheme.typography.bodyLarge)
    }
}
