package mx.ipn.escom.agendaia.tools

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeParseException

/**
 * Constructor pequeño de esquemas JSON para los parámetros de las herramientas.
 *
 * ```
 * val parameters = ToolSchema.obj {
 *     string("titulo", "Título del evento", required = true)
 *     dateTime("inicio", "Inicio en formato ISO-8601 local", required = true)
 *     integer("duracion_min", "Duración en minutos")
 * }
 * ```
 */
object ToolSchema {

    class Builder {
        internal val properties = linkedMapOf<String, JsonObject>()
        internal val required = mutableListOf<String>()

        private fun add(name: String, required: Boolean, schema: JsonObject) {
            properties[name] = schema
            if (required) this.required += name
        }

        fun string(name: String, description: String, required: Boolean = false) =
            add(name, required, buildJsonObject { put("type", "string"); put("description", description) })

        fun integer(name: String, description: String, required: Boolean = false) =
            add(name, required, buildJsonObject { put("type", "integer"); put("description", description) })

        fun enum(name: String, description: String, values: List<String>, required: Boolean = false) =
            add(name, required, buildJsonObject {
                put("type", "string")
                put("description", description)
                put("enum", buildJsonArray { values.forEach { add(JsonPrimitive(it)) } })
            })

        /** Fecha y hora local sin zona: `2026-12-12T10:00`. */
        fun dateTime(name: String, description: String, required: Boolean = false) =
            string(name, "$description. Formato ISO-8601 local: AAAA-MM-DDTHH:MM", required)

        /** Fecha local: `2026-12-12`. */
        fun date(name: String, description: String, required: Boolean = false) =
            string(name, "$description. Formato AAAA-MM-DD", required)
    }

    fun obj(block: Builder.() -> Unit): JsonObject {
        val b = Builder().apply(block)
        return buildJsonObject {
            put("type", "object")
            put("properties", JsonObject(b.properties))
            put("required", buildJsonArray { b.required.forEach { add(JsonPrimitive(it)) } })
            put("additionalProperties", false)
        }
    }
}

/** Lectura segura de argumentos. Devuelven `null` si falta o el formato es inválido. */
object Args {
    fun string(args: JsonObject, key: String): String? =
        (args[key] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }

    fun int(args: JsonObject, key: String): Int? {
        val p = args[key] as? JsonPrimitive ?: return null
        return p.intOrNull ?: p.contentOrNull?.trim()?.toIntOrNull()
    }

    fun dateTime(args: JsonObject, key: String): LocalDateTime? = string(args, key)?.let {
        try {
            // Acepta «2026-12-12T10:00» y «2026-12-12T10:00:00»; ignora una «Z» final.
            LocalDateTime.parse(it.take(19).removeSuffix("Z"))
        } catch (e: DateTimeParseException) {
            null
        }
    }

    fun date(args: JsonObject, key: String): LocalDate? = string(args, key)?.let {
        try { LocalDate.parse(it.take(10)) } catch (e: DateTimeParseException) { null }
    }

    fun time(args: JsonObject, key: String): LocalTime? = string(args, key)?.let {
        try { LocalTime.parse(it) } catch (e: DateTimeParseException) { null }
    }

    fun element(args: JsonObject, key: String): JsonElement? = args[key]

    fun stringOrEmpty(args: JsonObject, key: String) = args[key]?.jsonPrimitive?.contentOrNull.orEmpty()
}
