package mx.ipn.escom.agendaia.alarms

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import mx.ipn.escom.agendaia.tools.Feature
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class FakeAlarmLauncher(private val result: Result<Unit> = Result.success(Unit)) : AlarmLauncher {
    val requests = mutableListOf<AlarmRequest>()
    override fun setAlarm(request: AlarmRequest): Result<Unit> { requests += request; return result }
}

class PonerAlarmaToolTest {
    private val now = LocalDateTime.of(2026, 12, 9, 8, 0)

    private fun args(vararg p: Pair<String, String>) = JsonObject(p.associate { it.first to JsonPrimitive(it.second) })

    @Test fun ok_programa_alarma() = runTest {
        val l = FakeAlarmLauncher()
        val r = PonerAlarmaTool(l) { now }.execute(args("fecha_hora" to "2026-12-09T09:00", "mensaje" to "Examen"))
        assertTrue(r.message, r.ok)
        assertEquals(AlarmRequest(9, 0, "Examen"), l.requests.single())
    }

    @Test fun launcher_falla_devuelve_error() = runTest {
        val l = FakeAlarmLauncher(Result.failure(IllegalStateException("Sin app de Reloj")))
        val r = PonerAlarmaTool(l) { now }.execute(args("fecha_hora" to "2026-12-09T09:00"))
        assertFalse(r.ok)
        assertEquals("Sin app de Reloj", r.message)
    }

    @Test fun fecha_invalida_o_faltante() = runTest {
        val l = FakeAlarmLauncher()
        val tool = PonerAlarmaTool(l) { now }
        assertFalse(tool.execute(args("fecha_hora" to "mañana")).ok)
        assertFalse(tool.execute(args()).ok)
        assertTrue(l.requests.isEmpty())
    }

    @Test fun fecha_pasada_es_error() = runTest {
        assertFalse(PonerAlarmaTool(FakeAlarmLauncher()) { now }.execute(args("fecha_hora" to "2026-12-01T09:00")).ok)
    }

    @Test fun esquema_y_metadatos() {
        val t = PonerAlarmaTool(FakeAlarmLauncher()) { now }
        assertEquals("poner_alarma", t.name)
        assertTrue(t.requiresConfirmation)
        assertEquals(Feature.NONE, t.feature)
        assertEquals(listOf("com.android.alarm.permission.SET_ALARM"), t.androidPermissions)
        val req = t.parameters["required"].toString()
        assertTrue(req.contains("fecha_hora"))
        assertFalse(req.contains("mensaje"))
        assertTrue(t.summarize(args("fecha_hora" to "2026-12-12T09:00", "mensaje" to "Examen")).startsWith("Poner alarma · "))
    }
}
