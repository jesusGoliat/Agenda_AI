package mx.ipn.escom.agendaia.core.ui

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Formatos de fecha y hora en español de México (LECCIONES §5: un solo idioma). */
object Formats {
    val locale: Locale = Locale("es", "MX")
    private val date = DateTimeFormatter.ofPattern("EEE d MMM yyyy", locale)
    private val shortDate = DateTimeFormatter.ofPattern("EEE d MMM", locale)
    private val time = DateTimeFormatter.ofPattern("HH:mm", locale)

    fun date(d: LocalDate): String = date.format(d)
    fun shortDate(d: LocalDate): String = shortDate.format(d)
    fun time(t: LocalTime): String = time.format(t)
    fun dateTime(dt: LocalDateTime): String = "${shortDate.format(dt)}, ${time.format(dt)}"
}

/** Categorías de las capturas manuales (diapositiva 11). */
enum class Category(val label: String) {
    ESTUDIO("Estudio"), TRABAJO("Trabajo"), PERSONAL("Personal"), SALUD("Salud");

    companion object {
        fun fromLabel(label: String?): Category =
            entries.firstOrNull { it.label.equals(label, ignoreCase = true) || it.name.equals(label, ignoreCase = true) }
                ?: PERSONAL
        val labels: List<String> get() = entries.map { it.label }
    }
}
