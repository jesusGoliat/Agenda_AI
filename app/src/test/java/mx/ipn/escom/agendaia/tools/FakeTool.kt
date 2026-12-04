package mx.ipn.escom.agendaia.tools

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Herramienta configurable para pruebas; cuenta cuántas veces se ejecutó. */
class FakeTool(
    override val name: String,
    override val requiresConfirmation: Boolean = true,
    override val feature: Feature = Feature.NONE,
    override val androidPermissions: List<String> = emptyList(),
    private val result: ToolResult = ToolResult.ok("hecho"),
) : Tool {
    override val description: String = "fake $name"
    override val parameters: JsonObject = buildJsonObject { put("type", "object") }
    var executions = 0
        private set
    var lastArgs: JsonObject? = null
        private set

    override fun summarize(args: JsonObject) = "Resumen de $name"

    override suspend fun execute(args: JsonObject): ToolResult {
        executions++
        lastArgs = args
        return result
    }
}
