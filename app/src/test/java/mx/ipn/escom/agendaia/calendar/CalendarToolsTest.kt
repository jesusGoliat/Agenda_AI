package mx.ipn.escom.agendaia.calendar

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import mx.ipn.escom.agendaia.R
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
    override suspend fun eventTitle(eventId: Long): String? = stored.find { it.id == eventId }?.title
    override suspend fun delete(eventId: Long): Boolean {
        val remaining = stored.filterNot { it.id == eventId }
        val found = remaining.size != stored.size
        stored = remaining
        return found
    }
}

class CalendarToolsTest {
    private val gateway = FakeCalendarGateway()
    private val crear = CrearEventoTool(gateway)
    private val consultar = ConsultarEventosTool(gateway)
    private val eliminar = EliminarEventoTool(gateway) { res, args ->
        when (res) {
            R.string.cal_eliminar_resumen -> "Eliminar evento «${args[0]}» (ID ${args[1]})."
            R.string.cal_eliminar_no_encontrado_id -> "No se encontró el evento con ID ${args.single()}."
            R.string.cal_eliminado_id -> "Evento con ID ${args.single()} eliminado."
            R.string.cal_eliminar_id_invalido -> "El ID del evento debe ser un número entero positivo."
            else -> error("Mensaje inesperado: $res")
        }
    }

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
        val event = arr[0] as JsonObject
        assertEquals(JsonPrimitive(1L), event["id_evento"])
        assertEquals("Clase", event["title"]!!.jsonPrimitive.content)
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
        assertEquals(setOf("id_evento"), required(eliminar.parameters))
        assertTrue(eliminar.requiresConfirmation)
    }

    @Test fun eliminarPorIdConservaElOtroEventoConElMismoTitulo() = runTest {
        val start = LocalDateTime.of(2026, 12, 12, 10, 0)
        val first = CalendarEvent(42, "Examen", start, start.plusHours(1))
        val second = first.copy(id = 4_294_967_296L)
        gateway.stored = listOf(first, second)
        val args = buildJsonObject { put("id_evento", second.id) }

        assertEquals("Eliminar evento «Examen» (ID 4294967296).", eliminar.prepareSummary(args))
        assertTrue(eliminar.execute(args).ok)
        assertEquals(listOf(first), gateway.stored)
    }

    @Test fun eliminarIdInexistenteDevuelveUnMensajeClaro() = runTest {
        val result = eliminar.execute(buildJsonObject { put("id_evento", 999) })
        assertFalse(result.ok)
        assertEquals("No se encontró el evento con ID 999.", result.message)
    }

    @Test fun eliminarRechazaUnIdNoPositivo() = runTest {
        val result = eliminar.execute(buildJsonObject { put("id_evento", 0) })
        assertFalse(result.ok)
        assertEquals("El ID del evento debe ser un número entero positivo.", result.message)
    }

    @Test fun summarizeIncluyeTituloYHora() {
        val s = crear.summarize(buildJsonObject { put("titulo", "Examen de cálculo"); put("inicio", "2026-12-12T10:00") })
        assertTrue(s, s.contains("Examen de cálculo"))
        assertTrue(s, s.contains("10:00"))
        assertTrue(s, s.contains("(60 min)"))
    }
}
