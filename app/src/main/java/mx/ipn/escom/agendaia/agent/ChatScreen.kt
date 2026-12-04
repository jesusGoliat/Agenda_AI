package mx.ipn.escom.agendaia.agent

import androidx.compose.foundation.layout.WindowInsets
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mx.ipn.escom.agendaia.R
import mx.ipn.escom.agendaia.appContainer
import mx.ipn.escom.agendaia.core.permissions.AppPermissions
import mx.ipn.escom.agendaia.core.permissions.rememberPermissionRequest
import mx.ipn.escom.agendaia.settings.AppSettings
import mx.ipn.escom.agendaia.voice.rememberSpeechInput
import mx.ipn.escom.agendaia.voice.rememberTtsSpeaker
import java.util.Locale

/** Chat con el agente: texto o voz, plan a confirmar y etapas en vivo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(onOpenHistory: () -> Unit) {
    val context = LocalContext.current
    val container = context.appContainer
    val vm: AgentViewModel = viewModel(factory = AgentViewModel.Factory(container))
    val state by vm.state.collectAsStateWithLifecycle()
    val usage by vm.usage.collectAsStateWithLifecycle()
    val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    var input by rememberSaveable { mutableStateOf("") }

    // Voz: dictado (SpeechRecognizer) y lectura de respuestas (TextToSpeech).
    val speech = rememberSpeechInput(
        onResult = { input = it },
        onError = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() },
    )
    val tts = rememberTtsSpeaker()
    val requestMic = rememberPermissionRequest(AppPermissions.microphone) { granted ->
        if (granted) speech.start()
        else Toast.makeText(context, context.getString(R.string.agente_mic_sin_permiso), Toast.LENGTH_LONG).show()
    }
    val lastAnswer by vm.lastAnswer.collectAsStateWithLifecycle()
    LaunchedEffect(lastAnswer) {
        val a = lastAnswer
        if (a != null && settings.speakResponses) tts.speak(a)
    }

    val listState = rememberLazyListState()
    LaunchedEffect(state.messages.size, state.stages.size, state.pendingConfirmation) {
        val count = listState.layoutInfo.totalItemsCount
        if (count > 0) listState.animateScrollToItem(count - 1)
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            // El Scaffold de AppNavigation ya aplica la barra de estado.
            windowInsets = WindowInsets(0, 0, 0, 0),
            title = { Text(stringResource(R.string.nav_agente)) },
            actions = {
                IconButton(onClick = vm::clearConversation, enabled = !state.running) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = stringResource(R.string.agente_limpiar))
                }
                IconButton(onClick = onOpenHistory) {
                    Icon(Icons.Default.History, contentDescription = stringResource(R.string.nav_historial))
                }
            },
        )
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (vm.mockMode) {
                AssistChip(onClick = {}, label = { Text(stringResource(R.string.agente_modo_simulado)) })
            }
            AssistChip(
                onClick = {},
                label = {
                    Text(
                        stringResource(
                            R.string.agente_consumo,
                            String.format(Locale.US, "%.4f", usage.costUsd),
                            String.format(Locale.US, "%.2f", vm.budgetUsd),
                            usage.requests,
                        ),
                    )
                },
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.messages.isEmpty()) {
                item { Text(stringResource(R.string.agente_vacio), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            // Las etapas de la última instrucción van antes de su respuesta final.
            val last = state.messages.lastOrNull()
            val answerAfterStages = !state.running && state.stages.isNotEmpty() && last != null && !last.fromUser
            items(if (answerAfterStages) state.messages.dropLast(1) else state.messages) { m -> Bubble(m) }
            if (state.running || state.stages.isNotEmpty()) {
                item { Stages(state.stages, state.running) }
            }
            if (answerAfterStages) item { Bubble(last!!) }
            state.pendingConfirmation?.let { actions ->
                item { ConfirmationCard(actions, onConfirm = vm::confirm, onCancel = vm::cancelPlan) }
            }
        }

        val micAllowed = settings.microphoneEnabled && speech.isAvailable
        Row(
            Modifier.fillMaxWidth().padding(12.dp).imePadding(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(
                onClick = {
                    when {
                        speech.isListening.value -> speech.stop()
                        container.isPermissionGranted(android.Manifest.permission.RECORD_AUDIO) -> speech.start()
                        else -> requestMic()
                    }
                },
                enabled = micAllowed && !state.running,
            ) {
                Icon(
                    if (micAllowed) Icons.Default.Mic else Icons.Default.MicOff,
                    contentDescription = stringResource(
                        when {
                            !micAllowed -> R.string.agente_mic_desactivado
                            speech.isListening.value -> R.string.agente_mic_detener
                            else -> R.string.agente_mic_dictar
                        },
                    ),
                    tint = if (speech.isListening.value) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
            }
            OutlinedTextField(
                value = input,
                onValueChange = { input = it.take(500) },
                placeholder = { Text(stringResource(R.string.agente_placeholder)) },
                modifier = Modifier.weight(1f),
                maxLines = 4,
            )
            FilledIconButton(
                onClick = { vm.send(input); input = "" },
                enabled = input.isNotBlank() && !state.running,
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = stringResource(R.string.agente_enviar))
            }
        }
    }
}

@Composable
private fun Bubble(m: UiMessage) {
    Box(Modifier.fillMaxWidth(), contentAlignment = if (m.fromUser) Alignment.CenterEnd else Alignment.CenterStart) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = when {
                m.fromUser -> MaterialTheme.colorScheme.primary
                m.isError -> MaterialTheme.colorScheme.errorContainer
                else -> MaterialTheme.colorScheme.surfaceVariant
            },
            modifier = Modifier.widthIn(max = 320.dp),
        ) {
            Text(
                m.text,
                modifier = Modifier.padding(12.dp),
                color = when {
                    m.fromUser -> MaterialTheme.colorScheme.onPrimary
                    m.isError -> MaterialTheme.colorScheme.onErrorContainer
                    else -> MaterialTheme.colorScheme.onSurface
                },
            )
        }
    }
}

/** Línea de tiempo en vivo de la ejecución actual. */
@Composable
private fun Stages(stages: List<AgentStage>, running: Boolean) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .padding(12.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        stages.forEach { s ->
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    when (s.success) {
                        true -> Icons.Default.CheckCircle
                        false -> Icons.Default.Error
                        null -> Icons.Default.RadioButtonUnchecked
                    },
                    contentDescription = when (s.success) {
                        true -> stringResource(R.string.agente_etapa_ok)
                        false -> stringResource(R.string.agente_etapa_fallo)
                        null -> null
                    },
                    tint = if (s.success == false) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Column {
                    Text(s.title, style = MaterialTheme.typography.labelLarge)
                    if (s.detail.isNotBlank()) Text(s.detail, style = MaterialTheme.typography.bodySmall, maxLines = 6)
                }
            }
        }
        if (running) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                Text(stringResource(R.string.agente_trabajando), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
