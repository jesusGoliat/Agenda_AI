package mx.ipn.escom.agendaia.history

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import mx.ipn.escom.agendaia.R
import mx.ipn.escom.agendaia.core.ui.Formats
import java.time.Instant
import java.time.ZoneId

private fun millisToText(ms: Long) =
    Formats.dateTime(Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDateTime())

private fun kindOf(name: String) = StepKind.entries.firstOrNull { it.name == name } ?: StepKind.ERROR

private fun statusOf(name: String) = RunStatus.entries.firstOrNull { it.name == name } ?: RunStatus.ERROR

private fun StepKind.icon(): ImageVector = when (this) {
    StepKind.INTERPRETANDO -> Icons.Default.Psychology
    StepKind.PLAN -> Icons.Default.Checklist
    StepKind.CONFIRMACION -> Icons.Default.TaskAlt
    StepKind.HERRAMIENTA -> Icons.Default.Build
    StepKind.RESPUESTA -> Icons.Default.ChatBubble
    StepKind.ERROR -> Icons.Default.ErrorOutline
}

/** Historial del agente (diapositiva 8): ejecuciones con línea de tiempo de pasos. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val vm: HistoryViewModel = viewModel(factory = viewModelFactory {
        initializer { HistoryViewModel(historyRepository(context.applicationContext)) }
    })
    val runs by vm.runs.collectAsStateWithLifecycle()
    var confirmClear by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(setOf<Long>()) }

    Scaffold(
        // El Scaffold de AppNavigation ya aplica las barras del sistema; no repetirlas.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = { Text(stringResource(R.string.historial_titulo)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.accion_regresar))
                    }
                },
                actions = {
                    if (!runs.isNullOrEmpty()) {
                        IconButton(onClick = { confirmClear = true }) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = stringResource(R.string.historial_borrar))
                        }
                    }
                },
            )
        },
    ) { padding ->
        val list = runs
        when {
            list == null -> Box(Modifier.fillMaxSize().padding(padding))
            list.isEmpty() -> Column(
                Modifier.fillMaxSize().padding(padding).padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.size(12.dp))
                Text(stringResource(R.string.historial_vacio_titulo), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.historial_vacio_detalle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            else -> LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(list, key = { it.run.id }) { item ->
                    val open = item.run.id in expanded
                    RunCard(item, open) {
                        expanded = if (open) expanded - item.run.id else expanded + item.run.id
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.historial_borrar_titulo)) },
            text = { Text(stringResource(R.string.historial_borrar_detalle)) },
            confirmButton = {
                TextButton(onClick = { vm.clear(); confirmClear = false }) { Text(stringResource(R.string.historial_borrar_confirmar)) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.accion_cancelar)) } },
        )
    }
}

@Composable
private fun RunCard(item: RunWithSteps, open: Boolean, onToggle: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onToggle)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(item.run.instruction, style = MaterialTheme.typography.titleSmall)
                    Text(millisToText(item.run.startedAt), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.width(8.dp))
                StatusChip(statusOf(item.run.status))
                Icon(
                    if (open) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = stringResource(if (open) R.string.historial_contraer else R.string.historial_expandir),
                )
            }
            if (open) {
                Spacer(Modifier.height(12.dp))
                if (item.steps.isEmpty()) {
                    Text(stringResource(R.string.historial_sin_pasos), style = MaterialTheme.typography.bodySmall)
                }
                item.steps.forEachIndexed { i, step -> StepRow(step, isLast = i == item.steps.lastIndex) }
                item.run.finalAnswer?.takeIf { it.isNotBlank() }?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.historial_respuesta_final), style = MaterialTheme.typography.labelMedium)
                    Text(it, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

/** El estado se muestra con texto además del color. */
@Composable
private fun StatusChip(status: RunStatus) {
    val (label, bg, fg) = when (status) {
        RunStatus.EN_CURSO -> Triple(R.string.historial_estado_en_curso, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
        RunStatus.COMPLETADO -> Triple(R.string.historial_estado_completado, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
        RunStatus.CANCELADO -> Triple(R.string.historial_estado_cancelado, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
        RunStatus.ERROR -> Triple(R.string.historial_estado_error, MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
    }
    Surface(color = bg, contentColor = fg, shape = RoundedCornerShape(50)) {
        Text(stringResource(label), style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}

/** Fila de la línea de tiempo: columna con punto + línea vertical y el contenido del paso. */
@Composable
private fun StepRow(step: AgentStepEntity, isLast: Boolean) {
    val kind = kindOf(step.kind)
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    Row(Modifier.height(IntrinsicSize.Min)) {
        Column(Modifier.width(28.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(24.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(kind.icon(), contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            if (!isLast) Box(Modifier.width(2.dp).weight(1f).background(lineColor))
        }
        Column(Modifier.padding(start = 10.dp, bottom = if (isLast) 0.dp else 14.dp)) {
            Text(step.title, style = MaterialTheme.typography.bodyMedium)
            if (step.detail.isNotBlank()) {
                Text(step.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (kind == StepKind.HERRAMIENTA) {
                val ok = step.success
                val result = when (ok) {
                    true -> "✓ " + stringResource(R.string.historial_correcto)
                    false -> "✗ " + stringResource(R.string.historial_fallo)
                    null -> null
                }
                val text = listOfNotNull(step.toolName, result).joinToString(" · ")
                if (text.isNotEmpty()) {
                    Text(
                        text,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (ok == false) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Text(millisToText(step.at), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
