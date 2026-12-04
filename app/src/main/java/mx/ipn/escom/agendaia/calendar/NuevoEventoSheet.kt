package mx.ipn.escom.agendaia.calendar

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Event
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import mx.ipn.escom.agendaia.core.ui.FormSheet

// STUB del PR base: se reemplaza en el PR del módulo «calendar».
@Composable
fun NuevoEventoSheet(onDismiss: () -> Unit) {
    FormSheet(title = "Nuevo evento", icon = Icons.Default.Event, onDismiss = onDismiss, onSave = {}, saveEnabled = false) {
        Text("Disponible cuando se integre el módulo «calendar».")
    }
}
