package mx.ipn.escom.agendaia.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import mx.ipn.escom.agendaia.MainActivity
import mx.ipn.escom.agendaia.R
import mx.ipn.escom.agendaia.core.permissions.AppPermissions

/** Canal y publicación de las notificaciones de recordatorio. */
object ReminderNotifications {
    const val CHANNEL_ID = "recordatorios"

    /** Desde Android 8 las notificaciones requieren canal; crearlo varias veces es inofensivo. */
    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.recordatorio_canal_nombre),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply { description = context.getString(R.string.recordatorio_canal_descripcion) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** Publica la notificación; devuelve `false` si falta el permiso POST_NOTIFICATIONS. */
    fun notify(context: Context, title: String, text: String): Boolean {
        if (!AppPermissions.allGranted(context, AppPermissions.notifications)) return false
        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title.ifBlank { context.getString(R.string.recordatorio_notif_titulo_defecto) })
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        return try {
            // Id distinto por notificación para que no se sustituyan entre sí.
            NotificationManagerCompat.from(context).notify(System.currentTimeMillis().toInt(), notification)
            true
        } catch (e: SecurityException) {
            false
        }
    }
}
