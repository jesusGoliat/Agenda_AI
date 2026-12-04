package mx.ipn.escom.agendaia.reminders

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mx.ipn.escom.agendaia.R
import mx.ipn.escom.agendaia.tools.Feature
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class PendingReminderToolsTest {
    private val at = LocalDateTime.of(2026, 12, 20, 10, 0)
    private val scheduler = FakeReminderScheduler().apply {
        stored += PendingReminder("a", "Pagar renta", at)
        stored += PendingReminder("b", "Llamar", at.plusDays(1))
    }
    private val text: (Int, Array<out Any>) -> String = { res, args ->
        when (res) {
            R.string.recordatorios_tool_lista -> "Pendientes ${args[0]}: ${args[1]}"
            R.string.recordatorios_tool_no_encontrado -> "no pendiente"
            R.string.recordatorios_tool_resumen_cancelar -> "Cancelar «${args[0]}»"
            else -> "mensaje $res"
        }
    }
    private fun args(id: String) = JsonObject(mapOf("id_recordatorio" to JsonPrimitive(id)))

    @Test fun listarDevuelveIdsYTitulos() = runTest {
        val r = ListarRecordatoriosTool(scheduler, text).execute(JsonObject(emptyMap()))
        assertTrue(r.ok)
        val data = r.data as JsonArray
        assertEquals(listOf("a", "b"), data.map { it.jsonObject["id_recordatorio"]!!.jsonPrimitive.content })
        assertTrue(r.message.contains("Pagar renta"))
    }

    @Test fun cancelarQuitaSoloElIndicado() = runTest {
        val tool = CancelarRecordatorioTool(scheduler, text)
        assertEquals("Cancelar «Pagar renta»", tool.prepareSummary(args("a")))
        assertTrue(tool.execute(args("a")).ok)
        assertEquals(listOf("b"), scheduler.stored.map { it.id })
    }

    @Test fun cancelarIdInexistente() = runTest {
        val r = CancelarRecordatorioTool(scheduler, text).execute(args("zzz"))
        assertFalse(r.ok)
        assertEquals("no pendiente", r.message)
        assertEquals(2, scheduler.stored.size)
    }

    @Test fun metadatos() {
        val list = ListarRecordatoriosTool(scheduler, text)
        val cancel = CancelarRecordatorioTool(scheduler, text)
        assertFalse(list.requiresConfirmation)
        assertTrue(cancel.requiresConfirmation)
        assertEquals(Feature.NOTIFICATIONS, list.feature)
        assertEquals(Feature.NOTIFICATIONS, cancel.feature)
    }

    @Test fun losTagsConservanTituloYHora() {
        val tags = ReminderTags.of("Pagar: renta", at).toSet() + "recordatorio"
        assertEquals(PendingReminder("x", "Pagar: renta", at), ReminderTags.read("x", tags))
        assertEquals(PendingReminder("y", null, null), ReminderTags.read("y", setOf("recordatorio")))
    }
}
