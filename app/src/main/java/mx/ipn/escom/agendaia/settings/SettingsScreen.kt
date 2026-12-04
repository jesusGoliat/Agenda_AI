package mx.ipn.escom.agendaia.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import mx.ipn.escom.agendaia.R
import mx.ipn.escom.agendaia.appContainer
import mx.ipn.escom.agendaia.core.permissions.AppPermissions
import mx.ipn.escom.agendaia.core.permissions.rememberPermissionRequest

/**
 * Ajustes (diapositiva 10). Los permisos tienen dos capas (diapositiva 9): el interruptor
 * de la app (capa 2, DataStore) y el permiso real de Android (capa 1), que se muestra aparte.
 */
@Composable
fun SettingsScreen(onOpenHistory: () -> Unit) {
    val context = LocalContext.current
    val repo = context.appContainer.settings
    val settings by repo.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    val scope = rememberCoroutineScope()
    // Se incrementa en ON_RESUME para releer los permisos si el usuario los cambió en el sistema.
    var resumeTick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { resumeTick++ }

    var editingName by remember { mutableStateOf(false) }

    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.ajustes_titulo), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            stringResource(R.string.ajustes_subtitulo),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        ProfileCard(settings.userName) { editingName = true }

        SectionLabel(stringResource(R.string.ajustes_seccion_apariencia))
        SettingsCard {
            SwitchRow(stringResource(R.string.ajustes_modo_oscuro), null, settings.darkMode) {
                scope.launch { repo.setDarkMode(it) }
            }
        }

        SectionLabel(stringResource(R.string.ajustes_seccion_asistente))
        SettingsCard {
            SwitchRow(
                stringResource(R.string.ajustes_confirmaciones),
                stringResource(R.string.ajustes_confirmaciones_desc),
                settings.confirmations,
            ) { scope.launch { repo.setConfirmations(it) } }
            HorizontalDivider()
            SwitchRow(stringResource(R.string.ajustes_leer_voz), null, settings.speakResponses) {
                scope.launch { repo.setSpeakResponses(it) }
            }
        }

        SectionLabel(stringResource(R.string.ajustes_seccion_permisos))
        SettingsCard {
            PermissionFeatureRow(
                title = stringResource(R.string.ajustes_calendario),
                permissions = AppPermissions.calendar,
                enabled = settings.calendarEnabled,
                resumeTick = resumeTick,
                onEnabled = { scope.launch { repo.setCalendarEnabled(it) } },
            )
            HorizontalDivider()
            PermissionFeatureRow(
                title = stringResource(R.string.ajustes_microfono),
                permissions = AppPermissions.microphone,
                enabled = settings.microphoneEnabled,
                resumeTick = resumeTick,
                onEnabled = { scope.launch { repo.setMicrophoneEnabled(it) } },
            )
            HorizontalDivider()
            PermissionFeatureRow(
                title = stringResource(R.string.ajustes_notificaciones),
                permissions = AppPermissions.notifications,
                enabled = settings.notificationsEnabled,
                resumeTick = resumeTick,
                onEnabled = { scope.launch { repo.setNotificationsEnabled(it) } },
            )
        }

        SectionLabel(stringResource(R.string.ajustes_seccion_datos))
        SettingsCard {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(role = Role.Button, onClick = onOpenHistory)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.ajustes_historial), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
            }
        }

        Text(
            stringResource(R.string.ajustes_pie),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        )
    }

    if (editingName) {
        NameDialog(
            initial = settings.userName,
            onDismiss = { editingName = false },
            onSave = { name ->
                scope.launch { repo.setUserName(name) }
                editingName = false
            },
        )
    }
}

private fun initialsOf(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when (parts.size) {
        0 -> "?"
        1 -> parts[0].take(2)
        else -> "${parts[0].first()}${parts[1].first()}"
    }.uppercase()
}

@Composable
private fun ProfileCard(name: String, onEdit: () -> Unit) {
    val brush = Brush.linearGradient(listOf(Color(0xFF4F46E5), Color(0xFF7C3AED)))
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(brush)
            .clickable(role = Role.Button, onClick = onEdit)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(56.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
            Text(initialsOf(name), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Text(
            name.ifBlank { stringResource(R.string.ajustes_perfil_sin_nombre) },
            Modifier.weight(1f),
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.ajustes_perfil_editar), tint = Color.White)
    }
}

@Composable
private fun NameDialog(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ajustes_perfil_editar)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(40) },
                label = { Text(stringResource(R.string.ajustes_nombre_campo)) },
                singleLine = true,
            )
        },
        confirmButton = { TextButton(onClick = { onSave(text) }) { Text(stringResource(R.string.accion_guardar)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.accion_cancelar)) } },
    )
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp, start = 4.dp),
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) { Column { content() } }
}

@Composable
private fun SwitchRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Interruptor de la función (capa 2) con el estado del permiso de Android (capa 1) debajo.
 * Si el permiso falta, encender el interruptor lo solicita; la función solo queda activa si se concede.
 */
@Composable
private fun PermissionFeatureRow(
    title: String,
    permissions: List<String>,
    enabled: Boolean,
    resumeTick: Int,
    onEnabled: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(AppPermissions.allGranted(context, permissions)) }
    var permanentlyDenied by remember { mutableStateOf(false) }
    LaunchedEffect(resumeTick) {
        granted = AppPermissions.allGranted(context, permissions)
        if (granted) permanentlyDenied = false
    }

    var enableAfterGrant by remember { mutableStateOf(false) }
    val request = rememberPermissionRequest(permissions) { ok ->
        granted = ok
        if (ok) {
            permanentlyDenied = false
            if (enableAfterGrant) onEnabled(true)
        } else {
            // Si Android ya no ofrece explicación, el diálogo no volverá a salir: hay que ir a Ajustes.
            val activity = context.findActivity()
            permanentlyDenied = activity != null && permissions.any {
                !AppPermissions.isGranted(context, it) && !activity.shouldShowRequestPermissionRationale(it)
            }
        }
        enableAfterGrant = false
    }

    Column(Modifier.fillMaxWidth()) {
        SwitchRow(title, null, enabled) { on ->
            if (on && !granted) {
                enableAfterGrant = true
                request()
            } else {
                onEnabled(on)
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val status = stringResource(if (granted) R.string.ajustes_concedido else R.string.ajustes_no_concedido)
            Text(
                stringResource(R.string.ajustes_permiso_android, status),
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )
            if (!granted) {
                if (permanentlyDenied) {
                    OutlinedButton(
                        onClick = { context.startActivity(appDetailsIntent(context)) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text(stringResource(R.string.ajustes_abrir_sistema)) }
                } else {
                    OutlinedButton(onClick = request, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.ajustes_conceder))
                    }
                }
            }
        }
    }
}

private fun appDetailsIntent(context: Context) =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
