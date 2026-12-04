package mx.ipn.escom.agendaia.alarms

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock

/** Puerta hacia la app de Reloj; la interfaz permite probar las herramientas con un fake en la JVM. */
interface AlarmLauncher {
    fun setAlarm(request: AlarmRequest): Result<Unit>
}

/** Usa el Intent estándar `ACTION_SET_ALARM` (permiso normal SET_ALARM, sin pantalla propia). */
class AndroidAlarmLauncher(private val context: Context) : AlarmLauncher {

    override fun setAlarm(request: AlarmRequest): Result<Unit> {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, request.hour)
            putExtra(AlarmClock.EXTRA_MINUTES, request.minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, request.message)
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            if (request.days.isNotEmpty()) {
                putIntegerArrayListExtra(AlarmClock.EXTRA_DAYS, ArrayList(request.days))
            }
            // Se lanza desde un Context de aplicación, por eso necesita su propia tarea.
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (intent.resolveActivity(context.packageManager) == null) {
            return Result.failure(IllegalStateException(NO_CLOCK_APP))
        }
        return try {
            context.startActivity(intent)
            Result.success(Unit)
        } catch (e: ActivityNotFoundException) {
            Result.failure(IllegalStateException(NO_CLOCK_APP))
        } catch (e: SecurityException) {
            Result.failure(IllegalStateException("No hay permiso para programar alarmas en este teléfono."))
        }
    }

    private companion object {
        const val NO_CLOCK_APP = "No se encontró una app de Reloj para programar la alarma."
    }
}
