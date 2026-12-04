package mx.ipn.escom.agendaia.reminders

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import mx.ipn.escom.agendaia.core.ui.FormSheet

// STUB del PR base: se reemplaza en el PR del módulo «reminders».
@Composable
fun NuevoRecordatorioSheet(onDismiss: () -> Unit) {
    FormSheet(title = "Nuevo recordatorio", icon = Icons.Default.NotificationsActive, onDismiss = onDismiss, onSave = {}, saveEnabled = false) {
        Text("Disponible cuando se integre el módulo «reminders».")
    }
}
