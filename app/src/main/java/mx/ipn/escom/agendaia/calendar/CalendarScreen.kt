package mx.ipn.escom.agendaia.calendar

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import mx.ipn.escom.agendaia.R
import mx.ipn.escom.agendaia.core.ui.Formats
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle

private fun hasRead(context: android.content.Context) =
    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

private fun hasWrite(context: android.content.Context) =
    ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED

/** Pantalla «Calendario»: cuadrícula mensual, selector Día/Semana/Mes y próximos eventos. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen() {
    val context = LocalContext.current
    val vm: CalendarViewModel = viewModel()
    val state by vm.state.collectAsState()
    var granted by remember { mutableStateOf(hasRead(context)) }
    var canDelete by remember { mutableStateOf(hasWrite(context)) }
    var showSheet by remember { mutableStateOf(false) }
    var pendingDeletion by remember { mutableStateOf<CalendarEvent?>(null) }

    LaunchedEffect(state.deletionMessage) {
        state.deletionMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            vm.clearDeletionMessage()
        }
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        granted = hasRead(context)
        canDelete = hasWrite(context)
        if (granted) vm.reload()
    }
    // Al volver a la pantalla (p. ej. de Ajustes del sistema) se revisa el permiso y se recargan los eventos.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        granted = hasRead(context)
        canDelete = hasWrite(context)
        if (granted) vm.reload()
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(stringResource(R.string.cal_titulo), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                val monthName = state.month.month.getDisplayName(TextStyle.FULL, Formats.locale)
                Text(
                    "${monthName.replaceFirstChar { it.uppercase() }} ${state.month.year}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item {
                val modes = listOf(
                    CalendarMode.DIA to R.string.cal_modo_dia,
                    CalendarMode.SEMANA to R.string.cal_modo_semana,
                    CalendarMode.MES to R.string.cal_modo_mes,
                )
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    modes.forEachIndexed { i, (mode, label) ->
                        SegmentedButton(
                            selected = state.mode == mode,
                            onClick = { vm.setMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(i, modes.size),
                        ) { Text(stringResource(label)) }
                    }
                }
            }
            if (!granted) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.cal_permiso_titulo), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.cal_permiso_texto), style = MaterialTheme.typography.bodyMedium)
                            Button(onClick = {
                                launcher.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR))
                            }) { Text(stringResource(R.string.cal_permiso_boton)) }
                        }
                    }
                }
            }
            if (state.mode == CalendarMode.MES) {
                item {
                    MonthGrid(
                        month = state.month,
                        selected = state.selected,
                        daysWithEvents = state.daysWithEvents,
                        onPrev = { vm.changeMonth(-1) },
                        onNext = { vm.changeMonth(1) },
                        onSelect = { vm.select(it) },
                    )
                }
            } else {
                item {
                    // En Día/Semana se navega con las mismas flechas, moviendo el día seleccionado.
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        val step = if (state.mode == CalendarMode.DIA) 1L else 7L
                        IconButton(onClick = { vm.select(state.selected.minusDays(step)) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = stringResource(R.string.cal_mes_anterior))
                        }
                        Text(Formats.date(state.selected), Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
                        IconButton(onClick = { vm.select(state.selected.plusDays(step)) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.ChevronRight, contentDescription = stringResource(R.string.cal_mes_siguiente))
                        }
                    }
                }
            }
            item { Text(stringResource(R.string.cal_proximos), style = MaterialTheme.typography.titleMedium) }
            val visible = state.visibleEvents
            if (visible.isEmpty()) {
                item {
                    Text(
                        state.error ?: stringResource(R.string.cal_sin_eventos),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(visible, key = { "${it.id}-${it.start}" }) { event ->
                    EventCard(
                        event,
                        showDate = state.mode != CalendarMode.DIA,
                        onDelete = if (granted && canDelete && !state.deleting) {
                            { pendingDeletion = event }
                        } else null,
                    )
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = { showSheet = true },
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            text = { Text(stringResource(R.string.cal_nuevo_evento)) },
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
        )
    }
    if (showSheet) {
        NuevoEventoSheet(onDismiss = { showSheet = false }, onSaved = { vm.reload() })
    }
    pendingDeletion?.let { event ->
        val title = event.title.ifBlank { stringResource(R.string.cal_evento_sin_titulo) }
        AlertDialog(
            onDismissRequest = { pendingDeletion = null },
            title = { Text(stringResource(R.string.cal_eliminar_titulo)) },
            text = { Text(stringResource(R.string.cal_eliminar_dialogo, title, Formats.dateTime(event.start))) },
            confirmButton = {
                TextButton(onClick = {
                    pendingDeletion = null
                    vm.deleteEvent(event.id)
                }) { Text(stringResource(R.string.cal_eliminar_accion)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletion = null }) { Text(stringResource(R.string.accion_cancelar)) }
            },
        )
    }
    LaunchedEffect(Unit) { vm.reload() }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    selected: LocalDate,
    daysWithEvents: Set<LocalDate>,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSelect: (LocalDate) -> Unit,
) {
    val today = LocalDate.now()
    val first = month.atDay(1)
    val offset = first.dayOfWeek.value - 1 // lunes = 0
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrev, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.ChevronLeft, contentDescription = stringResource(R.string.cal_mes_anterior))
            }
            Text(
                month.month.getDisplayName(TextStyle.FULL, Formats.locale).replaceFirstChar { it.uppercase() },
                Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium,
            )
            IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.ChevronRight, contentDescription = stringResource(R.string.cal_mes_siguiente))
            }
        }
        Row(Modifier.fillMaxWidth()) {
            java.time.DayOfWeek.entries.forEach { d ->
                Text(
                    d.getDisplayName(TextStyle.NARROW, Formats.locale).uppercase(),
                    Modifier.weight(1f), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        val rows = (offset + month.lengthOfMonth() + 6) / 7
        for (r in 0 until rows) {
            Row(Modifier.fillMaxWidth()) {
                for (c in 0 until 7) {
                    val n = r * 7 + c - offset + 1
                    if (n < 1 || n > month.lengthOfMonth()) {
                        Spacer(Modifier.weight(1f).aspectRatio(1f))
                    } else {
                        val day = month.atDay(n)
                        DayCell(day, day == selected, day == today, day in daysWithEvents, onSelect, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    day: LocalDate,
    isSelected: Boolean,
    isToday: Boolean,
    hasEvents: Boolean,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val bg = when {
        isSelected -> scheme.primary
        isToday -> scheme.primaryContainer
        else -> androidx.compose.ui.graphics.Color.Transparent
    }
    val fg = when {
        isSelected -> scheme.onPrimary
        isToday -> scheme.onPrimaryContainer
        else -> scheme.onSurface
    }
    val desc = Formats.date(day) + if (hasEvents) ", " + stringResource(R.string.cal_dia_con_eventos) else ""
    Box(
        modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .background(bg, CircleShape)
            .clickable { onSelect(day) }
            .semantics { contentDescription = desc },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(day.dayOfMonth.toString(), color = fg, style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal)
            // El punto no es el único indicador: también va en la descripción accesible.
            Box(Modifier.size(5.dp).background(if (hasEvents) fg else androidx.compose.ui.graphics.Color.Transparent, CircleShape))
        }
    }
}

@Composable
private fun EventCard(event: CalendarEvent, showDate: Boolean, onDelete: (() -> Unit)?) {
    val title = event.title.ifBlank { stringResource(R.string.cal_evento_sin_titulo) }
    // La categoría se guardó como primera línea de DESCRIPTION: «Categoría: X».
    val category = event.description?.lineSequence()?.firstOrNull()
        ?.takeIf { it.startsWith("Categoría:") }?.substringAfter(":")?.trim()
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.width(72.dp)) {
                Text(Formats.time(event.start.toLocalTime()), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (showDate) Text(Formats.shortDate(event.start.toLocalDate()), style = MaterialTheme.typography.labelSmall)
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                Text(category ?: stringResource(R.string.cal_evento_ev), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.cal_eliminar_descripcion, title))
                }
            }
        }
    }
}
