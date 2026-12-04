package mx.ipn.escom.agendaia.alarms

import kotlinx.serialization.json.JsonObject
import mx.ipn.escom.agendaia.core.ui.Formats
import mx.ipn.escom.agendaia.tools.Args
import mx.ipn.escom.agendaia.tools.Feature
import mx.ipn.escom.agendaia.tools.Tool
import mx.ipn.escom.agendaia.tools.ToolResult
import mx.ipn.escom.agendaia.tools.ToolSchema
import java.time.LocalDateTime

/** Herramienta `poner_alarma` (diapositiva 6). El reloj y el launcher se inyectan para poder probarla. */
class PonerAlarmaTool(
    private val launcher: AlarmLauncher,
    private val now: () -> LocalDateTime = { LocalDateTime.now() },
) : Tool {
    override val name = "poner_alarma"
    override val description =
        "Pone una alarma en la app de Reloj del teléfono. Solo funciona para los próximos 7 días; " +
            "para fechas más lejanas usa crear_recordatorio."
    override val parameters: JsonObject = ToolSchema.obj {
        dateTime("fecha_hora", "Momento en que debe sonar la alarma", required = true)
        string("mensaje", "Nombre o etiqueta de la alarma")
    }
    override val requiresConfirmation = true
    override val feature = Feature.NONE
    override val androidPermissions = listOf("com.android.alarm.permission.SET_ALARM")

    override fun summarize(args: JsonObject): String {
        val whenText = Args.dateTime(args, "fecha_hora")?.let { Formats.dateTime(it) } ?: "fecha por definir"
        val msg = Args.string(args, "mensaje")
        return "Poner alarma · $whenText" + (msg?.let { " — $it" } ?: "")
    }

    override suspend fun execute(args: JsonObject): ToolResult = try {
        val target = Args.dateTime(args, "fecha_hora")
            ?: return ToolResult.error("Falta «fecha_hora» o no es válida (usa AAAA-MM-DDTHH:MM).")
        val msg = Args.string(args, "mensaje").orEmpty()
        when (val plan = AlarmPlanner.plan(target, now(), msg)) {
            is AlarmPlan.Error -> ToolResult.error(plan.message)
            is AlarmPlan.Ok -> {
                val r = launcher.setAlarm(plan.request)
                if (r.isSuccess) {
                    val hora = "%02d:%02d".format(plan.request.hour, plan.request.minute)
                    ToolResult.ok("Alarma programada a las $hora." + (plan.warning?.let { " $it" } ?: ""))
                } else {
                    ToolResult.error(r.exceptionOrNull()?.message ?: "No se pudo programar la alarma.")
                }
            }
        }
    } catch (e: Exception) {
        ToolResult.error("No se pudo programar la alarma: ${e.message ?: "error desconocido"}")
    }
}
