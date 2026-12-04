package mx.ipn.escom.agendaia.alarms

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.util.Locale

/** Alarma que se le pide a la app de Reloj. [days] usa constantes de `java.util.Calendar` (domingo = 1). */
data class AlarmRequest(
    val hour: Int,
    val minute: Int,
    val message: String,
    val days: List<Int> = emptyList(),
)

/** Resultado de [AlarmPlanner.plan]. */
sealed interface AlarmPlan {
    data class Ok(val request: AlarmRequest, val warning: String?) : AlarmPlan
    data class Error(val message: String) : AlarmPlan
}

/**
 * Lógica pura: `AlarmClock` solo programa una hora del día (con repetición opcional por
 * día de la semana), no una fecha concreta. Aquí decidimos cómo aproximar la fecha
 * pedida y avisamos al usuario cuando la alarma quedará repetida.
 */
object AlarmPlanner {
    private val locale = Locale("es", "MX")

    fun plan(target: LocalDateTime, now: LocalDateTime, message: String = ""): AlarmPlan {
        if (!target.isAfter(now)) {
            return AlarmPlan.Error("Esa fecha y hora ya pasó. Elige un momento futuro.")
        }
        val until = Duration.between(now, target)
        return when {
            // Dentro de 24 h es la próxima ocurrencia de esa hora: una alarma normal basta.
            until <= Duration.ofHours(24) ->
                AlarmPlan.Ok(AlarmRequest(target.hour, target.minute, message), warning = null)

            until <= Duration.ofDays(7) -> {
                val dia = target.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
                AlarmPlan.Ok(
                    AlarmRequest(target.hour, target.minute, message, listOf(calendarDay(target.dayOfWeek))),
                    warning = "Android solo permite alarmas por día de la semana: quedó repetida cada $dia; " +
                        "bórrala después del evento.",
                )
            }

            else -> AlarmPlan.Error(
                "Las alarmas solo pueden programarse dentro de los próximos 7 días. " +
                    "Para una fecha más lejana crea un recordatorio.",
            )
        }
    }

    /** `DayOfWeek` (lunes = 1) a `Calendar.DAY_OF_WEEK` (domingo = 1). */
    fun calendarDay(day: DayOfWeek): Int = day.value % 7 + 1
}
