package mx.ipn.escom.agendaia.reminders

import android.content.Context
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** Programa un aviso futuro. Devuelve el id del trabajo o un error con mensaje para el usuario. */
interface ReminderScheduler {
    fun schedule(title: String, text: String, at: LocalDateTime): Result<String>
}

/** WorkManager sobrevive a reinicios del teléfono y no exige el permiso de alarmas exactas. */
class WorkManagerReminderScheduler(private val context: Context) : ReminderScheduler {

    override fun schedule(title: String, text: String, at: LocalDateTime): Result<String> {
        val delay = Duration.between(LocalDateTime.now(), at)
        if (delay.isNegative || delay.isZero) {
            return Result.failure(IllegalArgumentException("Esa fecha y hora ya pasó."))
        }
        if (delay > Duration.ofDays(365)) {
            return Result.failure(IllegalArgumentException("El recordatorio no puede ser a más de un año."))
        }
        return try {
            val request = OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS)
                .setInputData(workDataOf(ReminderWorker.KEY_TITLE to title, ReminderWorker.KEY_TEXT to text))
                .addTag(TAG)
                .build()
            WorkManager.getInstance(context).enqueue(request)
            Result.success(request.id.toString())
        } catch (e: Exception) {
            Result.failure(IllegalStateException("No se pudo programar el recordatorio: ${e.message ?: "error desconocido"}"))
        }
    }

    companion object { const val TAG = "recordatorio" }
}
