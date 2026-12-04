package mx.ipn.escom.agendaia.di

import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import mx.ipn.escom.agendaia.alarms.alarmTools
import mx.ipn.escom.agendaia.calendar.calendarTools
import mx.ipn.escom.agendaia.notes.notesTools
import mx.ipn.escom.agendaia.reminders.reminderTools
import mx.ipn.escom.agendaia.settings.SettingsRepository
import mx.ipn.escom.agendaia.tools.ToolRegistry

/**
 * Inyección de dependencias manual: un solo objeto por app, creado en [mx.ipn.escom.agendaia.AgendaApp].
 * Cada módulo aporta sus herramientas con una función `xxxTools(context)` en su propia carpeta,
 * así los PRs de cada integrante no editan este archivo.
 */
class AppContainer(val context: Context) {

    val settings = SettingsRepository(context)

    val toolRegistry: ToolRegistry by lazy {
        ToolRegistry(
            calendarTools(context) +
                alarmTools(context) +
                reminderTools(context) +
                notesTools(context),
        )
    }

    /** Capa 1: ¿Android concedió este permiso? */
    fun isPermissionGranted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}
