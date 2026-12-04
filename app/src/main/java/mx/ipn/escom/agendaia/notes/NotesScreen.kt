package mx.ipn.escom.agendaia.notes

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import mx.ipn.escom.agendaia.R
import mx.ipn.escom.agendaia.core.ui.Category
import mx.ipn.escom.agendaia.core.ui.Formats
import java.time.Instant
import java.time.ZoneId

/** Pantalla «Mis notas» (pestaña Notas). */
@Composable
fun NotesScreen() {
    val context = LocalContext.current
    val vm: NotesViewModel = viewModel(factory = viewModelFactory {
        initializer { NotesViewModel(notesRepository(context.applicationContext)) }
    })
    val state by vm.state.collectAsStateWithLifecycle()
    var sheetOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<NoteEntity?>(null) }
    var toDelete by remember { mutableStateOf<NoteEntity?>(null) }

    Scaffold(
        // El Scaffold de AppNavigation ya aplica las barras del sistema; no repetirlas.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editing = null; sheetOpen = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.notas_nueva)) },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            Text(stringResource(R.string.notas_titulo), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 16.dp))
            Text(
                if (state.total == 1) stringResource(R.string.notas_contador_una)
                else stringResource(R.string.notas_contador_varias, state.total),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.size(12.dp))
            OutlinedTextField(
                value = state.query,
                onValueChange = vm::setQuery,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text(stringResource(R.string.notas_buscar)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { vm.setQuery("") }) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.notas_limpiar_busqueda))
                        }
                    }
                },
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                item {
                    FilterChip(selected = state.category == null, onClick = { vm.setCategory(null) },
                        label = { Text(stringResource(R.string.notas_filtro_todas)) })
                }
                items(Category.entries) { c ->
                    FilterChip(selected = state.category == c, onClick = { vm.setCategory(c) }, label = { Text(c.label) })
                }
            }
            if (state.notes.isEmpty()) {
                EmptyNotes(hasNotes = state.total > 0)
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp), // espacio para que el FAB no tape la última tarjeta
                ) {
                    items(state.notes, key = { it.id }) { note ->
                        NoteCard(note, onEdit = { editing = note; sheetOpen = true }, onDelete = { toDelete = note })
                    }
                }
            }
        }
    }

    if (sheetOpen) NuevaNotaSheet(onDismiss = { sheetOpen = false; editing = null }, editing = editing)

    toDelete?.let { note ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text(stringResource(R.string.notas_confirmar_titulo)) },
            text = { Text(stringResource(R.string.notas_confirmar_detalle, note.title.ifBlank { stringResource(R.string.notas_sin_titulo) })) },
            confirmButton = {
                TextButton(onClick = { vm.delete(note); toDelete = null }) { Text(stringResource(R.string.notas_eliminar_confirmar)) }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text(stringResource(R.string.accion_cancelar)) } },
        )
    }
}

@Composable
private fun EmptyNotes(hasNotes: Boolean) {
    Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Icons.Default.StickyNote2, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.size(12.dp))
        if (hasNotes) {
            Text(stringResource(R.string.notas_sin_resultados), style = MaterialTheme.typography.bodyLarge)
        } else {
            Text(stringResource(R.string.notas_vacio_titulo), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.notas_vacio_detalle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun NoteCard(note: NoteEntity, onEdit: () -> Unit, onDelete: () -> Unit) {
    val title = note.title.ifBlank { stringResource(R.string.notas_sin_titulo) }
    val date = Formats.dateTime(Instant.ofEpochMilli(note.updatedAt).atZone(ZoneId.systemDefault()).toLocalDateTime())
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp, end = 4.dp)) {
            // La categoría va como texto, no solo como color.
            Text(note.category.uppercase(Formats.locale), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (note.content.isNotBlank()) {
                Text(note.content, maxLines = 3, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 12.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(date, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.notas_editar, title)) }
                IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.notas_eliminar, title)) }
            }
        }
    }
}
