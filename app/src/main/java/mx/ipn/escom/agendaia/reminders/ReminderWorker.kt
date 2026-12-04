package mx.ipn.escom.agendaia.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/** Se ejecuta a la hora del recordatorio y solo publica la notificación. */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        ReminderNotifications.notify(
            applicationContext,
            inputData.getString(KEY_TITLE).orEmpty(),
            inputData.getString(KEY_TEXT).orEmpty(),
        )
        return Result.success()
    }

    companion object {
        const val KEY_TITLE = "titulo"
        const val KEY_TEXT = "texto"
    }
}
