package mx.ipn.escom.agendaia.notes

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import mx.ipn.escom.agendaia.core.ui.Category
import mx.ipn.escom.agendaia.tools.Args
import mx.ipn.escom.agendaia.tools.Feature
import mx.ipn.escom.agendaia.tools.Tool
import mx.ipn.escom.agendaia.tools.ToolResult
import mx.ipn.escom.agendaia.tools.ToolSchema

/** `guardar_nota`: modifica datos, por eso requiere confirmación del usuario. */
class GuardarNotaTool(private val repo: NoteRepository) : Tool {
    override val name = "guardar_nota"
    override val description = "Guarda una nota de texto en la app. Úsala cuando el usuario pida anotar o recordar información."
    override val parameters = ToolSchema.obj {
        string("titulo", "Título breve de la nota", required = true)
        string("contenido", "Texto completo de la nota")
        enum("categoria", "Categoría de la nota", Category.labels)
    }
    override val requiresConfirmation = true
    override val feature = Feature.NONE
    override val androidPermissions: List<String> = emptyList()

    override fun summarize(args: JsonObject): String =
        "Guardar nota “${Args.string(args, "titulo") ?: "sin título"}”"

    override suspend fun execute(args: JsonObject): ToolResult {
        val title = Args.string(args, "titulo") ?: return ToolResult.error("Falta el título de la nota.")
        return try {
            val id = repo.add(title, Args.stringOrEmpty(args, "contenido"), Args.string(args, "categoria") ?: Category.PERSONAL.label)
            ToolResult.ok("Nota “$title” guardada (id $id).")
        } catch (e: IllegalArgumentException) {
            ToolResult.error(e.message ?: "Datos de la nota inválidos.")
        } catch (e: Exception) {
            ToolResult.error("No se pudo guardar la nota.")
        }
    }
}

/** `buscar_notas`: solo lectura, no necesita confirmación. */
class BuscarNotasTool(private val repo: NoteRepository) : Tool {
    override val name = "buscar_notas"
    override val description = "Busca notas guardadas por texto en el título o contenido."
    override val parameters = ToolSchema.obj {
        string("texto", "Texto a buscar", required = true)
    }
    override val requiresConfirmation = false
    override val feature = Feature.NONE
    override val androidPermissions: List<String> = emptyList()

    override fun summarize(args: JsonObject): String =
        "Buscar notas con “${Args.string(args, "texto") ?: ""}”"

    override suspend fun execute(args: JsonObject): ToolResult {
        val text = Args.string(args, "texto") ?: return ToolResult.error("Falta el texto a buscar.")
        return try {
            val found = repo.search(text)
            if (found.isEmpty()) return ToolResult.ok("No encontré notas con “$text”.", JsonArray(emptyList()))
            val top = found.take(MAX_RESULTS)
            val lines = top.joinToString("\n") { "• ${it.title.ifBlank { "(sin título)" }}: ${it.content.take(120)}" }
            val data = JsonArray(top.map {
                buildJsonObject {
                    put("id", it.id)
                    put("titulo", it.title)
                    put("contenido", it.content)
                    put("categoria", it.category)
                }
            })
            ToolResult.ok("Encontré ${found.size} nota(s) con “$text”:\n$lines", data)
        } catch (e: Exception) {
            ToolResult.error("No se pudo buscar en las notas.")
        }
    }

    private companion object { const val MAX_RESULTS = 10 }
}
