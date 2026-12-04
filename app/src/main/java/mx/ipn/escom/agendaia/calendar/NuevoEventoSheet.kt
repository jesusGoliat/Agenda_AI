package mx.ipn.escom.agendaia.calendar

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Event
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import mx.ipn.escom.agendaia.R
import mx.ipn.escom.agendaia.core.ui.Category
import mx.ipn.escom.agendaia.core.ui.CategoryField
import mx.ipn.escom.agendaia.core.ui.DateTimeRow
import mx.ipn.escom.agendaia.core.ui.FormSheet
import java.time.LocalDate
import java.time.LocalTime

/**
 * Captura manual de un evento. [onSaved] (opcional) permite a la pantalla de calendario recargar;
 * HomeScreen sigue llamándola solo con [onDismiss].
 */
@Composable
fun NuevoEventoSheet(onDismiss: () -> Unit, onSaved: () -> Unit = {}) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val gateway = remember { AndroidCalendarGateway(context) }
    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var time by remember { mutableStateOf(LocalTime.now().plusHours(1).withMinute(0).withSecond(0).withNano(0)) }
    var duration by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(Category.PERSONAL) }
    var saving by remember { mutableStateOf(false) }

    fun save() {
        if (saving) return
        saving = true
        val minutes = duration.trim().toIntOrNull()?.coerceIn(5, 1440) ?: 60
        scope.launch {
            try {
                gateway.insert(NewEvent(title.trim(), date.atTime(time), minutes, "", category))
                Toast.makeText(context, context.getString(R.string.evento_guardado), Toast.LENGTH_SHORT).show()
                onSaved()
                onDismiss()
            } catch (e: Exception) {
                saving = false
                val msg = e.message ?: context.getString(R.string.evento_sin_permiso)
                Toast.makeText(context, context.getString(R.string.evento_error, msg), Toast.LENGTH_LONG).show()
            }
        }
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val ok = result[Manifest.permission.WRITE_CALENDAR] == true
        if (ok) save() else Toast.makeText(
            context, context.getString(R.string.evento_error, context.getString(R.string.evento_sin_permiso)), Toast.LENGTH_LONG,
        ).show()
    }

    FormSheet(
        title = stringResource(R.string.cal_nuevo_evento),
        icon = Icons.Default.Event,
        onDismiss = onDismiss,
        onSave = {
            val hasWrite = ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED
            if (hasWrite) save() else launcher.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR))
        },
        saveEnabled = title.isNotBlank() && !saving,
    ) {
        OutlinedTextField(
            value = title, onValueChange = { title = it },
            label = { Text(stringResource(R.string.evento_nombre)) },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        DateTimeRow(date, time, { date = it }, { time = it })
        OutlinedTextField(
            value = duration, onValueChange = { v -> duration = v.filter { it.isDigit() }.take(4) },
            label = { Text(stringResource(R.string.evento_duracion)) },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        CategoryField(category, { category = it }, Modifier.fillMaxWidth())
    }
}
