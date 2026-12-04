package mx.ipn.escom.agendaia.reminders

import android.content.Context
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.LocalDateTime
import java.util.UUID
import java.util.concurrent.TimeUnit

/** Recordatorio que todavía no se entrega. [title] y [at] son null si el trabajo no los guardó. */
data class PendingReminder(val id: String, val title: String?, val at: LocalDateTime?)

/** WorkInfo no expone los datos de entrada, así que título y hora viajan como tags del trabajo. */
object ReminderTags {
    private const val TITLE = "titulo:"
    private const val AT = "hora:"

    fun of(title: String, at: LocalDateTime): List<String> = listOf(TITLE + title, AT + at)

    fun read(id: String, tags: Set<String>) = PendingReminder(
        id = id,
        title = tags.firstOrNull { it.startsWith(TITLE) }?.removePrefix(TITLE),
        at = tags.firstOrNull { it.startsWith(AT) }?.let { runCatching { LocalDateTime.parse(it.removePrefix(AT)) }.getOrNull() },
    )
}

/** Programa un aviso futuro. Devuelve el id del trabajo o un error con mensaje para el usuario. */
interface ReminderScheduler {
    fun schedule(title: String, text: String, at: LocalDateTime): Result<String>

    /** Recordatorios aún no entregados, del más próximo al más lejano. */
    suspend fun pending(): List<PendingReminder>

    /** Cancela un recordatorio pendiente; false si no existe o ya no está pendiente. */
    suspend fun cancel(id: String): Boolean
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
                .apply { ReminderTags.of(title, at).forEach { addTag(it) } }
                .build()
            WorkManager.getInstance(context).enqueue(request)
            Result.success(request.id.toString())
        } catch (e: Exception) {
            Result.failure(IllegalStateException("No se pudo programar el recordatorio: ${e.message ?: "error desconocido"}"))
        }
    }

    override suspend fun pending(): List<PendingReminder> = withContext(Dispatchers.IO) {
        WorkManager.getInstance(context).getWorkInfosByTag(TAG).get()
            .filter { it.state == WorkInfo.State.ENQUEUED || it.state == WorkInfo.State.BLOCKED }
            .map { ReminderTags.read(it.id.toString(), it.tags) }
            .sortedBy { it.at ?: LocalDateTime.MAX }
    }

    override suspend fun cancel(id: String): Boolean {
        if (pending().none { it.id == id }) return false
        return withContext(Dispatchers.IO) {
            WorkManager.getInstance(context).cancelWorkById(UUID.fromString(id)).result.get()
            true
        }
    }

    companion object { const val TAG = "recordatorio" }
}
