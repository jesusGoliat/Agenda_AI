package mx.ipn.escom.agendaia.notes

import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import mx.ipn.escom.agendaia.R
import mx.ipn.escom.agendaia.core.ui.Category
import mx.ipn.escom.agendaia.core.ui.CategoryField
import mx.ipn.escom.agendaia.core.ui.FormSheet

/** Hoja para crear una nota o, si [editing] no es nulo, editarla. */
@Composable
fun NuevaNotaSheet(onDismiss: () -> Unit, editing: NoteEntity? = null) {
    val context = LocalContext.current
    val repo = remember { notesRepository(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf(editing?.title.orEmpty()) }
    var content by remember { mutableStateOf(editing?.content.orEmpty()) }
    var category by remember { mutableStateOf(Category.fromLabel(editing?.category)) }

    FormSheet(
        title = stringResource(if (editing == null) R.string.notas_nueva else R.string.notas_editar_titulo),
        icon = Icons.Default.StickyNote2,
        onDismiss = onDismiss,
        onSave = {
            scope.launch {
                try {
                    if (editing == null) repo.add(title, content, category.label)
                    else repo.update(editing, title, content, category.label)
                    Toast.makeText(context, context.getString(R.string.notas_guardada), Toast.LENGTH_SHORT).show()
                    onDismiss()
                } catch (e: IllegalArgumentException) {
                    Toast.makeText(context, e.message ?: context.getString(R.string.notas_error_guardar), Toast.LENGTH_LONG).show()
                }
            }
        },
        saveEnabled = title.isNotBlank() || content.isNotBlank(),
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it.take(NoteRepository.MAX_TITLE) },
            label = { Text(stringResource(R.string.campo_titulo)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = content,
            onValueChange = { content = it.take(NoteRepository.MAX_CONTENT) },
            label = { Text(stringResource(R.string.notas_campo_contenido)) },
            minLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )
        CategoryField(category, { category = it }, Modifier.fillMaxWidth())
    }
}
