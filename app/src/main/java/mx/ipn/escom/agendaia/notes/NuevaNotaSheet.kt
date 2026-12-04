package mx.ipn.escom.agendaia.notes

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import mx.ipn.escom.agendaia.core.ui.FormSheet

// STUB del PR base: se reemplaza en el PR del módulo «notes».
@Composable
fun NuevaNotaSheet(onDismiss: () -> Unit) {
    FormSheet(title = "Nueva nota", icon = Icons.Default.StickyNote2, onDismiss = onDismiss, onSave = {}, saveEnabled = false) {
        Text("Disponible cuando se integre el módulo «notes».")
    }
}
