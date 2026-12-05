package dev.tonatiuham.dotmark.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.domain.projection.EntryRow

/**
 * Root screen. Tracer version: every `RepositoryState` is rendered with its UI-SPEC copy; the glass list and the
 * state cards replace these plain Texts in later plans without changing this `when`.
 */
@Composable
fun AppRoot(viewModel: AppViewModel) {
    RepositoryLifecycleEffect(viewModel.repository)
    val state by viewModel.repositoryState.collectAsStateWithLifecycle()
    val pendientes by viewModel.pendientes.collectAsStateWithLifecycle()
    when (state) {
        is RepositoryState.Loaded -> {
            val list = pendientes
            if (list != null) {
                LazyColumn(Modifier.fillMaxSize()) {
                    items(list.rows, key = { it.key }) { row ->
                        TaskRow(row = row, onCircleTap = { viewModel.onCircleTap(list, row) })
                    }
                }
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

@Composable
private fun TaskRow(row: EntryRow, onCircleTap: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = onCircleTap,
            modifier = Modifier
                .size(48.dp)
                .semantics { contentDescription = "Marcar como hecha" },
        ) {
            Box(
                Modifier
                    .size(20.dp)
                    .border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape),
            )
        }
        Text(row.text)
    }
}
