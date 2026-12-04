package mx.ipn.escom.agendaia.alarms

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.util.Calendar

class AlarmPlannerTest {
    // Miércoles 9 dic 2026, 08:00
    private val now = LocalDateTime.of(2026, 12, 9, 8, 0)

    @Test fun pasado_es_error() {
        assertTrue(AlarmPlanner.plan(now.minusMinutes(1), now) is AlarmPlan.Error)
        assertTrue(AlarmPlanner.plan(now, now) is AlarmPlan.Error)
    }

    @Test fun mismo_dia_es_alarma_normal() {
        val p = AlarmPlanner.plan(now.withHour(18), now, "Gym") as AlarmPlan.Ok
        assertEquals(18, p.request.hour)
        assertEquals("Gym", p.request.message)
        assertTrue(p.request.days.isEmpty())
        assertNull(p.warning)
    }

    @Test fun manana_a_hora_anterior_es_proxima_ocurrencia() {
        val p = AlarmPlanner.plan(LocalDateTime.of(2026, 12, 10, 6, 30), now) as AlarmPlan.Ok
        assertTrue(p.request.days.isEmpty())
        assertNull(p.warning)
    }

    @Test fun a_tres_dias_repite_por_dia_de_semana_con_advertencia() {
        val p = AlarmPlanner.plan(LocalDateTime.of(2026, 12, 12, 9, 0), now) as AlarmPlan.Ok // sábado
        assertEquals(listOf(Calendar.SATURDAY), p.request.days)
        assertTrue(p.warning!!.contains("sábado"))
        assertTrue(p.warning!!.contains("bórrala"))
    }

    @Test fun a_diez_dias_es_error_que_sugiere_recordatorio() {
        val e = AlarmPlanner.plan(now.plusDays(10), now) as AlarmPlan.Error
        assertTrue(e.message.contains("recordatorio"))
    }

    @Test fun dias_de_calendar() {
        assertEquals(Calendar.SUNDAY, AlarmPlanner.calendarDay(java.time.DayOfWeek.SUNDAY))
        assertEquals(Calendar.MONDAY, AlarmPlanner.calendarDay(java.time.DayOfWeek.MONDAY))
    }
}
