package mx.ipn.escom.agendaia.reminders

import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import mx.ipn.escom.agendaia.R
import mx.ipn.escom.agendaia.core.permissions.AppPermissions
import mx.ipn.escom.agendaia.core.permissions.rememberPermissionRequest
import mx.ipn.escom.agendaia.core.ui.Category
import mx.ipn.escom.agendaia.core.ui.CategoryField
import mx.ipn.escom.agendaia.core.ui.DateTimeRow
import mx.ipn.escom.agendaia.core.ui.FormSheet
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Captura manual de recordatorio; pide POST_NOTIFICATIONS (API 33+) antes de programar. */
@Composable
fun NuevoRecordatorioSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scheduler = remember { WorkManagerReminderScheduler(context.applicationContext) }
    var text by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var time by remember { mutableStateOf(LocalTime.now().plusHours(1).withSecond(0).withNano(0)) }
    var category by remember { mutableStateOf(Category.PERSONAL) }

    fun save() {
        val r = scheduler.schedule(text.trim(), "${category.label} · ${text.trim()}", LocalDateTime.of(date, time))
        if (r.isSuccess) {
            Toast.makeText(context, R.string.recordatorio_programado, Toast.LENGTH_SHORT).show()
            onDismiss()
        } else {
            Toast.makeText(context, r.exceptionOrNull()?.message.orEmpty(), Toast.LENGTH_LONG).show()
        }
    }

    val askPermission = rememberPermissionRequest(AppPermissions.notifications) { granted ->
        if (granted) save() else Toast.makeText(context, R.string.recordatorio_sin_permiso, Toast.LENGTH_LONG).show()
    }

    FormSheet(
        title = stringResource(R.string.recordatorio_titulo),
        icon = Icons.Default.NotificationsActive,
        onDismiss = onDismiss,
        saveEnabled = text.isNotBlank(),
        onSave = { if (AppPermissions.allGranted(context, AppPermissions.notifications)) save() else askPermission() },
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text(stringResource(R.string.recordatorio_que)) },
            modifier = Modifier.fillMaxWidth(),
        )
        DateTimeRow(date, time, { date = it }, { time = it })
        CategoryField(category, { category = it })
    }
}
