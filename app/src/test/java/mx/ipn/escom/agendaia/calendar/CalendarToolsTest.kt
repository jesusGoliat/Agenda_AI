package mx.ipn.escom.agendaia.calendar

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import mx.ipn.escom.agendaia.core.ui.Category
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

private class FakeCalendarGateway(var stored: List<CalendarEvent> = emptyList()) : CalendarGateway {
    val inserted = mutableListOf<NewEvent>()
    var lastRange: Pair<LocalDateTime, LocalDateTime>? = null
    override suspend fun events(from: LocalDateTime, to: LocalDateTime): List<CalendarEvent> {
        lastRange = from to to
        return stored
    }
    override suspend fun insert(event: NewEvent): Long { inserted += event; return 42L }
}

class CalendarToolsTest {
    private val gateway = FakeCalendarGateway()
    private val crear = CrearEventoTool(gateway)
    private val consultar = ConsultarEventosTool(gateway)

    @Test fun crearEventoValidoLlamaInsert() = runTest {
        val r = crear.execute(buildJsonObject {
            put("titulo", "Examen de cálculo"); put("inicio", "2026-12-12T10:00")
            put("duracion_min", 90); put("descripcion", "Repasar"); put("categoria", "Estudio")
        })
        assertTrue(r.message, r.ok)
        assertTrue(r.message.contains("42"))
        val e = gateway.inserted.single()
        assertEquals("Examen de cálculo", e.title)
        assertEquals(LocalDateTime.of(2026, 12, 12, 10, 0), e.start)
        assertEquals(90, e.durationMinutes)
        assertEquals(Category.ESTUDIO, e.category)
        assertEquals("Repasar", e.description)
    }

    @Test fun duracionPorDefecto60() = runTest {
        crear.execute(buildJsonObject { put("titulo", "X"); put("inicio", "2026-12-12T10:00") })
        assertEquals(60, gateway.inserted.single().durationMinutes)
    }

    @Test fun faltaTituloEsError() = runTest {
        val r = crear.execute(buildJsonObject { put("inicio", "2026-12-12T10:00") })
        assertFalse(r.ok); assertTrue(gateway.inserted.isEmpty())
    }

    @Test fun fechaInvalidaEsError() = runTest {
        val r = crear.execute(buildJsonObject { put("titulo", "X"); put("inicio", "mañana") })
        assertFalse(r.ok); assertTrue(gateway.inserted.isEmpty())
    }

    @Test fun duracionFueraDeRangoEsError() = runTest {
        for (d in listOf(4, 1441, 0, -5)) {
            val r = crear.execute(buildJsonObject { put("titulo", "X"); put("inicio", "2026-12-12T10:00"); put("duracion_min", d) })
            assertFalse("dur $d", r.ok)
        }
        assertTrue(gateway.inserted.isEmpty())
    }

    @Test fun consultarUnDia() = runTest {
        gateway.stored = listOf(
            CalendarEvent(1, "Clase", LocalDateTime.of(2026, 12, 12, 8, 0), LocalDateTime.of(2026, 12, 12, 9, 0)),
        )
        val r = consultar.execute(buildJsonObject { put("desde", "2026-12-12") })
        assertTrue(r.ok)
        assertEquals(LocalDateTime.of(2026, 12, 12, 0, 0) to LocalDateTime.of(2026, 12, 13, 0, 0), gateway.lastRange)
        val arr = r.data!!.jsonArray
        assertEquals(1, arr.size)
        assertEquals("Clase", (arr[0] as JsonObject)["title"]!!.jsonPrimitive.content)
        assertEquals("2026-12-12T08:00", (arr[0] as JsonObject)["inicio"]!!.jsonPrimitive.content)
        assertTrue(r.message.contains("Clase"))
    }

    @Test fun consultarSinEventos() = runTest {
        val r = consultar.execute(buildJsonObject { put("desde", "2026-12-12") })
        assertTrue(r.ok); assertTrue(r.message.startsWith("No hay eventos")); assertEquals(0, (r.data as JsonArray).size)
    }

    @Test fun hastaAnteriorADesdeEsError() = runTest {
        val r = consultar.execute(buildJsonObject { put("desde", "2026-12-12"); put("hasta", "2026-12-10") })
        assertFalse(r.ok)
    }

    @Test fun rangoMayorA31DiasEsError() = runTest {
        val r = consultar.execute(buildJsonObject { put("desde", "2026-01-01"); put("hasta", "2026-03-01") })
        assertFalse(r.ok)
    }

    @Test fun parametrosTienenTipoYRequeridos() {
        fun required(o: JsonObject) = o["required"]!!.jsonArray.map { it.jsonPrimitive.content }.toSet()
        assertEquals("object", crear.parameters["type"]!!.jsonPrimitive.content)
        assertEquals(setOf("titulo", "inicio"), required(crear.parameters))
        assertEquals("object", consultar.parameters["type"]!!.jsonPrimitive.content)
        assertEquals(setOf("desde"), required(consultar.parameters))
        assertTrue(crear.requiresConfirmation); assertFalse(consultar.requiresConfirmation)
    }

    @Test fun summarizeIncluyeTituloYHora() {
        val s = crear.summarize(buildJsonObject { put("titulo", "Examen de cálculo"); put("inicio", "2026-12-12T10:00") })
        assertTrue(s, s.contains("Examen de cálculo"))
        assertTrue(s, s.contains("10:00"))
        assertTrue(s, s.contains("(60 min)"))
    }
}
