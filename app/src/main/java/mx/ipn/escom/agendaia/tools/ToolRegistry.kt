package mx.ipn.escom.agendaia.tools

import mx.ipn.escom.agendaia.settings.AppSettings

/**
 * Catálogo de herramientas. Aplica las **dos capas de permisos** (diapositiva 9):
 * una herramienta solo se ofrece al modelo si su interruptor en Ajustes está
 * encendido (capa 2) y si Android concedió sus permisos (capa 1).
 */
class ToolRegistry(val all: List<Tool>) {

    init {
        val repeated = all.groupBy { it.name }.filterValues { it.size > 1 }.keys
        require(repeated.isEmpty()) { "Herramientas con nombre repetido: $repeated" }
    }

    fun find(name: String): Tool? = all.firstOrNull { it.name == name }

    fun available(settings: AppSettings, isGranted: (String) -> Boolean): List<Tool> =
        all.filter { ToolGate.isAllowed(it, settings, isGranted) }
}

object ToolGate {
    fun featureEnabled(feature: Feature, settings: AppSettings): Boolean = when (feature) {
        Feature.CALENDAR -> settings.calendarEnabled
        Feature.MICROPHONE -> settings.microphoneEnabled
        Feature.NOTIFICATIONS -> settings.notificationsEnabled
        Feature.NONE -> true
    }

    fun isAllowed(tool: Tool, settings: AppSettings, isGranted: (String) -> Boolean): Boolean =
        featureEnabled(tool.feature, settings) && tool.androidPermissions.all(isGranted)

    /** Motivo legible por el que una herramienta no está disponible, o `null` si sí lo está. */
    fun blockedReason(tool: Tool, settings: AppSettings, isGranted: (String) -> Boolean): String? = when {
        !featureEnabled(tool.feature, settings) ->
            "La función «${tool.feature.label()}» está desactivada en Ajustes de la app."
        !tool.androidPermissions.all(isGranted) ->
            "Falta conceder en Android el permiso: ${tool.androidPermissions.filterNot(isGranted).joinToString { it.substringAfterLast('.') }}."
        else -> null
    }

    private fun Feature.label() = when (this) {
        Feature.CALENDAR -> "Calendario"
        Feature.MICROPHONE -> "Micrófono"
        Feature.NOTIFICATIONS -> "Notificaciones"
        Feature.NONE -> "General"
    }
}
