package mx.ipn.escom.agendaia.reminders

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import mx.ipn.escom.agendaia.tools.Feature
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class FakeReminderScheduler(private val fail: String? = null) : ReminderScheduler {
    data class Call(val title: String, val text: String, val at: LocalDateTime)
    val calls = mutableListOf<Call>()
    override fun schedule(title: String, text: String, at: LocalDateTime): Result<String> {
        calls += Call(title, text, at)
        return if (fail == null) Result.success("id-1") else Result.failure(IllegalStateException(fail))
    }
    val stored = mutableListOf<PendingReminder>()
    override suspend fun pending(): List<PendingReminder> = stored.toList()
    override suspend fun cancel(id: String): Boolean = stored.removeAll { it.id == id }
}

class CrearRecordatorioToolTest {
    private val now = LocalDateTime.of(2026, 12, 9, 8, 0)
    private fun args(vararg p: Pair<String, String>) = JsonObject(p.associate { it.first to JsonPrimitive(it.second) })

    @Test fun ok() = runTest {
        val s = FakeReminderScheduler()
        val r = CrearRecordatorioTool(s) { now }.execute(args("titulo" to "Pagar renta", "fecha_hora" to "2026-12-20T10:00", "detalle" to "Transferencia"))
        assertTrue(r.message, r.ok)
        assertEquals(FakeReminderScheduler.Call("Pagar renta", "Transferencia", LocalDateTime.of(2026, 12, 20, 10, 0)), s.calls.single())
    }

    @Test fun sin_detalle_usa_titulo() = runTest {
        val s = FakeReminderScheduler()
        CrearRecordatorioTool(s) { now }.execute(args("titulo" to "Llamar", "fecha_hora" to "2026-12-20T10:00"))
        assertEquals("Llamar", s.calls.single().text)
    }

    @Test fun titulo_faltante() = runTest {
        val s = FakeReminderScheduler()
        assertFalse(CrearRecordatorioTool(s) { now }.execute(args("fecha_hora" to "2026-12-20T10:00")).ok)
        assertTrue(s.calls.isEmpty())
    }

    @Test fun pasado() = runTest {
        val s = FakeReminderScheduler()
        assertFalse(CrearRecordatorioTool(s) { now }.execute(args("titulo" to "X", "fecha_hora" to "2026-12-01T10:00")).ok)
        assertTrue(s.calls.isEmpty())
    }

    @Test fun scheduler_falla() = runTest {
        val r = CrearRecordatorioTool(FakeReminderScheduler("Sin cupo")) { now }
            .execute(args("titulo" to "X", "fecha_hora" to "2026-12-20T10:00"))
        assertFalse(r.ok)
        assertEquals("Sin cupo", r.message)
    }

    @Test fun esquema_y_metadatos() {
        val t = CrearRecordatorioTool(FakeReminderScheduler()) { now }
        assertEquals("crear_recordatorio", t.name)
        assertTrue(t.requiresConfirmation)
        assertEquals(Feature.NOTIFICATIONS, t.feature)
        val req = t.parameters["required"].toString()
        assertTrue(req.contains("titulo") && req.contains("fecha_hora"))
        assertFalse(req.contains("detalle"))
    }
}
