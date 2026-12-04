package mx.ipn.escom.agendaia.calendar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

enum class CalendarMode { DIA, SEMANA, MES }

data class CalendarUiState(
    val month: YearMonth = YearMonth.now(),
    val selected: LocalDate = LocalDate.now(),
    val mode: CalendarMode = CalendarMode.MES,
    /** Eventos de toda la cuadrícula visible (para los puntos y las listas). */
    val events: List<CalendarEvent> = emptyList(),
    val error: String? = null,
) {
    /** Eventos del periodo elegido (día, semana o mes) para «Próximos eventos». */
    val visibleEvents: List<CalendarEvent>
        get() {
            val (from, to) = when (mode) {
                CalendarMode.DIA -> selected to selected
                CalendarMode.SEMANA -> weekStart(selected).let { it to it.plusDays(6) }
                CalendarMode.MES -> month.atDay(1) to month.atEndOfMonth()
            }
            return events.filter { it.start.toLocalDate() in from..to }
        }

    val daysWithEvents: Set<LocalDate> get() = events.map { it.start.toLocalDate() }.toSet()
}

/** Lunes de la semana de [d] (la cuadrícula empieza en lunes). */
fun weekStart(d: LocalDate): LocalDate = d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

/** Estado de la pantalla con StateFlow; sobrevive a rotaciones. */
class CalendarViewModel(app: Application) : AndroidViewModel(app) {
    private val gateway: CalendarGateway = AndroidCalendarGateway(app)
    private val _state = MutableStateFlow(CalendarUiState())
    val state: StateFlow<CalendarUiState> = _state.asStateFlow()

    fun setMode(mode: CalendarMode) { _state.update { it.copy(mode = mode) }; reload() }
    fun select(day: LocalDate) {
        _state.update { it.copy(selected = day, month = YearMonth.from(day)) }
        reload()
    }
    fun changeMonth(delta: Long) {
        _state.update {
            val m = it.month.plusMonths(delta)
            it.copy(month = m, selected = m.atDay(minOf(it.selected.dayOfMonth, m.lengthOfMonth())))
        }
        reload()
    }

    /** Carga desde el lunes anterior al día 1 hasta el domingo posterior al fin de mes (cubre la semana elegida). */
    fun reload() {
        val s = _state.value
        val from = minOf(weekStart(s.month.atDay(1)), weekStart(s.selected))
        val to = maxOf(s.month.atEndOfMonth(), weekStart(s.selected).plusDays(6)).plusDays(7)
        viewModelScope.launch {
            try {
                val list = gateway.events(from.atStartOfDay(), to.atStartOfDay())
                _state.update { it.copy(events = list, error = null) }
            } catch (e: SecurityException) {
                _state.update { it.copy(events = emptyList(), error = null) }
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: "Error al leer el calendario") }
            }
        }
    }
}
