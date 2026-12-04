package mx.ipn.escom.agendaia.notes

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import mx.ipn.escom.agendaia.R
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
    override val description = "Busca notas guardadas por texto en el título o contenido. Devuelve el id_nota de cada una."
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
            val lines = top.joinToString("\n") { "• ${it.title.ifBlank { "(sin título)" }} (id ${it.id}): ${it.content.take(120)}" }
            val data = JsonArray(top.map {
                buildJsonObject {
                    put("id_nota", it.id)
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

/** Lee `id_nota`; solo se aceptan enteros positivos. */
private fun noteId(args: JsonObject): Long? = Args.string(args, "id_nota")?.toLongOrNull()?.takeIf { it > 0 }

/** `actualizar_nota`: cambia solo los campos enviados; los demás se conservan. */
class ActualizarNotaTool(
    private val repo: NoteRepository,
    private val text: (Int, Array<out Any>) -> String,
) : Tool {
    override val name = "actualizar_nota"
    override val description =
        "Edita una nota existente. Usa primero buscar_notas y toma id_nota del resultado. " +
            "Envía solo los campos que cambian. Si hay varias coincidencias, pide aclaración antes de elegir."
    override val parameters = ToolSchema.obj {
        integer("id_nota", "Identificador de la nota devuelto por buscar_notas", required = true)
        string("titulo", "Nuevo título")
        string("contenido", "Nuevo contenido completo; reemplaza al anterior")
        enum("categoria", "Nueva categoría", Category.labels)
    }
    override val requiresConfirmation = true
    override val feature = Feature.NONE
    override val androidPermissions: List<String> = emptyList()

    override fun summarize(args: JsonObject): String = noteId(args)?.let {
        message(R.string.notas_tool_resumen_actualizar_id, it)
    } ?: message(R.string.notas_editar_titulo)

    override suspend fun prepareSummary(args: JsonObject): String {
        val id = requireNotNull(noteId(args)) { message(R.string.notas_tool_id_invalido) }
        val changes = requireNotNull(changes(args)) { message(R.string.notas_tool_sin_cambios) }
        val note = requireNotNull(repo.byId(id)) { message(R.string.notas_tool_no_encontrada, id) }
        return message(R.string.notas_tool_resumen_actualizar, displayTitle(note), id, changes)
    }

    override suspend fun execute(args: JsonObject): ToolResult {
        val id = noteId(args) ?: return ToolResult.error(message(R.string.notas_tool_id_invalido))
        if (changes(args) == null) return ToolResult.error(message(R.string.notas_tool_sin_cambios))
        val category = Args.string(args, "categoria")
        if (category != null && Category.labels.none { it.equals(category, ignoreCase = true) }) {
            return ToolResult.error(message(R.string.notas_tool_categoria_invalida, Category.labels.joinToString()))
        }
        return try {
            val note = repo.byId(id) ?: return ToolResult.error(message(R.string.notas_tool_no_encontrada, id))
            repo.update(
                note,
                Args.string(args, "titulo") ?: note.title,
                Args.string(args, "contenido") ?: note.content,
                category?.let { c -> Category.labels.first { it.equals(c, ignoreCase = true) } } ?: note.category,
            )
            ToolResult.ok(message(R.string.notas_tool_actualizada, id))
        } catch (e: CancellationException) {
            throw e
        } catch (e: IllegalArgumentException) {
            ToolResult.error(e.message ?: message(R.string.notas_tool_error_actualizar))
        } catch (e: Exception) {
            ToolResult.error(message(R.string.notas_tool_error_actualizar))
        }
    }

    /** Texto de los cambios para la tarjeta del plan, o null si no se pidió ninguno. */
    private fun changes(args: JsonObject): String? = listOfNotNull(
        Args.string(args, "titulo")?.let { message(R.string.notas_tool_cambio_titulo, it) },
        Args.string(args, "contenido")?.let { message(R.string.notas_tool_cambio_contenido, it.take(PREVIEW)) },
        Args.string(args, "categoria")?.let { message(R.string.notas_tool_cambio_categoria, it) },
    ).takeIf { it.isNotEmpty() }?.joinToString("; ")

    private fun displayTitle(note: NoteEntity) = note.title.ifBlank { message(R.string.notas_sin_titulo) }

    private fun message(id: Int, vararg args: Any): String = text(id, args)

    private companion object { const val PREVIEW = 80 }
}

/** `eliminar_nota`: borra una nota por id después de la confirmación. */
class EliminarNotaTool(
    private val repo: NoteRepository,
    private val text: (Int, Array<out Any>) -> String,
) : Tool {
    override val name = "eliminar_nota"
    override val description =
        "Elimina una nota. Usa primero buscar_notas y toma id_nota del resultado. " +
            "Si hay varias coincidencias, pide aclaración antes de elegir."
    override val parameters = ToolSchema.obj {
        integer("id_nota", "Identificador de la nota devuelto por buscar_notas", required = true)
    }
    override val requiresConfirmation = true
    override val feature = Feature.NONE
    override val androidPermissions: List<String> = emptyList()

    override fun summarize(args: JsonObject): String = noteId(args)?.let {
        message(R.string.notas_tool_resumen_eliminar_id, it)
    } ?: message(R.string.notas_confirmar_titulo)

    override suspend fun prepareSummary(args: JsonObject): String {
        val id = requireNotNull(noteId(args)) { message(R.string.notas_tool_id_invalido) }
        val note = requireNotNull(repo.byId(id)) { message(R.string.notas_tool_no_encontrada, id) }
        val title = note.title.ifBlank { message(R.string.notas_sin_titulo) }
        return message(R.string.notas_tool_resumen_eliminar, title, id)
    }

    override suspend fun execute(args: JsonObject): ToolResult {
        val id = noteId(args) ?: return ToolResult.error(message(R.string.notas_tool_id_invalido))
        return try {
            val note = repo.byId(id) ?: return ToolResult.error(message(R.string.notas_tool_no_encontrada, id))
            repo.delete(note)
            ToolResult.ok(message(R.string.notas_tool_eliminada, id))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ToolResult.error(message(R.string.notas_tool_error_eliminar))
        }
    }

    private fun message(id: Int, vararg args: Any): String = text(id, args)
}
