package mx.ipn.escom.agendaia.llm

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mx.ipn.escom.agendaia.llm.dto.ChatMessage
import mx.ipn.escom.agendaia.llm.dto.FunctionDef
import mx.ipn.escom.agendaia.llm.dto.ToolDef
import kotlinx.serialization.json.buildJsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class FakeLlmTest {
    // Miércoles 10 de diciembre de 2025, 08:00.
    private val now = LocalDateTime.of(2025, 12, 10, 8, 0)
    private val phrase =
        "Agenda examen de Móviles el viernes a las 10, ponme una alarma una hora antes y anota llevar calculadora"

    private fun def(name: String) = ToolDef(function = FunctionDef(name, "d", buildJsonObject { }))
    private val allTools = listOf(
        "crear_evento", "poner_alarma", "guardar_nota", "crear_recordatorio", "buscar_notas", "consultar_eventos", "eliminar_evento",
        "actualizar_nota", "eliminar_nota",
        "listar_recordatorios", "cancelar_recordatorio",
    ).map(::def)

    private fun args(call: mx.ipn.escom.agendaia.llm.dto.ToolCall) = Json.parseToJsonElement(call.function.arguments).jsonObject

    @Test
    fun fraseDeEjemploProduceTresHerramientas() = runTest {
        val reply = FakeLlm { now }.complete(listOf(ChatMessage.user(phrase)), allTools)
        val calls = reply.message.toolCalls!!
        assertEquals(listOf("crear_evento", "poner_alarma", "guardar_nota"), calls.map { it.function.name })
        assertEquals(3, calls.map { it.id }.toSet().size)
        assertEquals("2025-12-12T10:00", args(calls[0])["inicio"]!!.jsonPrimitive.content)
        assertEquals("2025-12-12T09:00", args(calls[1])["fecha_hora"]!!.jsonPrimitive.content)
        assertNotNull(args(calls[2])["contenido"])
        assertNull(reply.usage)
    }

    @Test
    fun soloPideLasToolsDisponibles() = runTest {
        val reply = FakeLlm { now }.complete(listOf(ChatMessage.user(phrase)), listOf(def("guardar_nota")))
        assertEquals(listOf("guardar_nota"), reply.message.toolCalls!!.map { it.function.name })
    }

    @Test
    fun sinToolsDisponiblesNoPideNada() = runTest {
        val reply = FakeLlm { now }.complete(listOf(ChatMessage.user(phrase)), emptyList())
        assertTrue(reply.message.toolCalls.isNullOrEmpty())
        assertNotNull(reply.message.content)
    }

    @Test
    fun trasMensajesToolRespondeTexto() = runTest {
        val msgs = listOf(
            ChatMessage.user(phrase),
            ChatMessage.toolResult("sim_1", "{\"ok\":true}"),
            ChatMessage.toolResult("sim_2", "{\"ok\":true}"),
        )
        val reply = FakeLlm { now }.complete(msgs, allTools)
        assertTrue(reply.message.toolCalls.isNullOrEmpty())
        assertTrue(reply.message.content!!.contains("Listo"))
    }

    @Test
    fun eliminarConsultaLaFechaYUsaElIdDevuelto() = runTest {
        val llm = FakeLlm { now }
        val request = ChatMessage.user("Borra el examen del viernes")
        val lookup = llm.complete(listOf(request), allTools).message
        val call = lookup.toolCalls!!.single()
        assertEquals("consultar_eventos", call.function.name)
        assertEquals("2025-12-12", args(call)["desde"]!!.jsonPrimitive.content)
        assertEquals("examen", args(call)["titulo"]!!.jsonPrimitive.content)

        val result = ChatMessage.toolResult(call.id, """{"ok":true,"datos":[{"id_evento":42}]}""")
        val deletion = llm.complete(listOf(request, lookup, result), allTools).message.toolCalls!!.single()
        assertEquals("eliminar_evento", deletion.function.name)
        assertEquals("42", args(deletion)["id_evento"]!!.jsonPrimitive.content)

        val duplicate = ChatMessage.toolResult(call.id, """{"ok":true,"datos":[{"id_evento":42},{"id_evento":43}]}""")
        val ambiguous = llm.complete(listOf(request, lookup, duplicate), allTools).message
        assertNull(ambiguous.toolCalls)
        assertTrue(ambiguous.content.orEmpty().contains("varias coincidencias"))
    }

    @Test
    fun borrarYEditarNotaBuscanPrimeroYUsanElId() = runTest {
        for ((instruction, action) in listOf("Borra la nota integrales" to "eliminar_nota", "Edita la nota integrales: capítulo 6" to "actualizar_nota")) {
            val llm = FakeLlm { now }
            val request = ChatMessage.user(instruction)
            val lookup = llm.complete(listOf(request), allTools).message
            val call = lookup.toolCalls!!.single()
            assertEquals("buscar_notas", call.function.name)
            assertEquals("integrales", args(call)["texto"]!!.jsonPrimitive.content)

            val result = ChatMessage.toolResult(call.id, """{"ok":true,"datos":[{"id_nota":7}]}""")
            val change = llm.complete(listOf(request, lookup, result), allTools).message.toolCalls!!.single()
            assertEquals(action, change.function.name)
            assertEquals("7", args(change)["id_nota"]!!.jsonPrimitive.content)
            if (action == "actualizar_nota") assertEquals("capítulo 6", args(change)["contenido"]!!.jsonPrimitive.content)

            val twice = ChatMessage.toolResult(call.id, """{"ok":true,"datos":[{"id_nota":7},{"id_nota":8}]}""")
            assertNull(llm.complete(listOf(request, lookup, twice), allTools).message.toolCalls)
        }
    }

    @Test
    fun cancelarRecordatorioListaPrimeroYUsaElId() = runTest {
        val llm = FakeLlm { now }
        val request = ChatMessage.user("Cancela el recordatorio de renta")
        val lookup = llm.complete(listOf(request), allTools).message
        val call = lookup.toolCalls!!.single()
        assertEquals("listar_recordatorios", call.function.name)

        val result = ChatMessage.toolResult(call.id, """{"ok":true,"datos":[{"id_recordatorio":"a","titulo":"Pagar renta"},{"id_recordatorio":"b","titulo":"Llamar"}]}""")
        val cancel = llm.complete(listOf(request, lookup, result), allTools).message.toolCalls!!.single()
        assertEquals("cancelar_recordatorio", cancel.function.name)
        assertEquals("a", args(cancel)["id_recordatorio"]!!.jsonPrimitive.content)

        val list = llm.complete(listOf(ChatMessage.user("¿Qué recordatorios tengo?")), allTools).message
        assertEquals("listar_recordatorios", list.toolCalls!!.single().function.name)
    }

    @Test
    fun mensajeSinAccionRespondeTexto() = runTest {
        val reply = FakeLlm { now }.complete(listOf(ChatMessage.user("hola")), allTools)
        assertTrue(reply.message.toolCalls.isNullOrEmpty())
    }
}
