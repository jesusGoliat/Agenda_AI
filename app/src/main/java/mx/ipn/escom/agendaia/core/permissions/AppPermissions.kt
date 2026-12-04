package mx.ipn.escom.agendaia.core.permissions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.core.content.ContextCompat

/**
 * Permisos de Android (capa 1 de la diapositiva 9), agrupados por función de la app.
 * Centralizarlos evita repetir cadenas del manifest en cada módulo.
 */
object AppPermissions {
    val calendar: List<String> = listOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
    val microphone: List<String> = listOf(Manifest.permission.RECORD_AUDIO)

    /** POST_NOTIFICATIONS solo existe (y se pide) desde Android 13; antes no hay nada que pedir. */
    val notifications: List<String>
        get() = if (Build.VERSION.SDK_INT >= 33) listOf("android.permission.POST_NOTIFICATIONS") else emptyList()

    fun isGranted(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    /** `true` si todos están concedidos (una lista vacía cuenta como concedida). */
    fun allGranted(context: Context, permissions: List<String>): Boolean =
        permissions.all { isGranted(context, it) }
}

/**
 * Devuelve una función que lanza el diálogo del sistema para [permissions].
 * [onResult] recibe `true` solo si TODOS quedaron concedidos. Si la lista está
 * vacía responde `true` sin mostrar nada.
 */
@Composable
fun rememberPermissionRequest(permissions: List<String>, onResult: (Boolean) -> Unit): () -> Unit {
    val currentOnResult by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        currentOnResult(result.isNotEmpty() && result.values.all { it })
    }
    val currentPermissions by rememberUpdatedState(permissions)
    return {
        if (currentPermissions.isEmpty()) currentOnResult(true)
        else launcher.launch(currentPermissions.toTypedArray())
    }
}
