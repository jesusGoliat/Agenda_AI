package mx.ipn.escom.agendaia.agent

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.ipn.escom.agendaia.di.AppContainer
import mx.ipn.escom.agendaia.llm.dto.ChatMessage
import mx.ipn.escom.agendaia.llm.usage.UsageTotals

/** Mensaje de la conversación tal como se dibuja. */
data class UiMessage(val fromUser: Boolean, val text: String, val isError: Boolean = false)

data class ChatUiState(
    val messages: List<UiMessage> = emptyList(),
    val running: Boolean = false,
    val stages: List<AgentStage> = emptyList(),
    val pendingConfirmation: List<PlannedAction>? = null,
)

/** Estado de la conversación y pasos del agente (ViewModel + StateFlow, diapositiva 12). */
class AgentViewModel(private val container: AppContainer) : ViewModel() {

    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    val usage: StateFlow<UsageTotals> = container.usageStore.observeTotals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UsageTotals())

    val mockMode: Boolean get() = container.llmConfig.mock
    val budgetUsd: Double get() = container.llmConfig.budgetUsd

    /** Turnos previos (texto) que se reenvían al modelo como contexto. */
    private val conversation = mutableListOf<ChatMessage>()
    private var pendingDecision: CompletableDeferred<Boolean>? = null
    private var job: Job? = null

    /** Último texto final del agente, para leerlo en voz alta. */
    private val _lastAnswer = MutableStateFlow<String?>(null)
    val lastAnswer: StateFlow<String?> = _lastAnswer.asStateFlow()

    fun send(text: String) {
        val instruction = text.trim()
        if (instruction.isEmpty() || _state.value.running) return
        _state.update { it.copy(messages = it.messages + UiMessage(true, instruction), running = true, stages = emptyList()) }
        job = viewModelScope.launch {
            val settings = container.settings.current()
            val outcome = container.agentLoop.run(
                instruction = instruction,
                previous = conversation.toList(),
                settings = settings,
                isGranted = container::isPermissionGranted,
                confirm = { actions ->
                    val decision = CompletableDeferred<Boolean>()
                    pendingDecision = decision
                    _state.update { it.copy(pendingConfirmation = actions) }
                    try {
                        decision.await()
                    } finally {
                        pendingDecision = null
                        _state.update { it.copy(pendingConfirmation = null) }
                    }
                },
                onStage = { stage -> _state.update { it.copy(stages = it.stages + stage) } },
            )
            conversation += ChatMessage.user(instruction)
            conversation += ChatMessage.assistant(outcome.answer)
            while (conversation.size > 12) conversation.removeAt(0)
            val isError = outcome.status == AgentOutcome.Status.ERROR || outcome.status == AgentOutcome.Status.STEP_LIMIT
            _state.update { it.copy(messages = it.messages + UiMessage(false, outcome.answer, isError), running = false) }
            _lastAnswer.value = outcome.answer
        }
    }

    /** Una confirmación para todas las acciones del plan. */
    fun confirm() { pendingDecision?.complete(true) }

    fun cancelPlan() { pendingDecision?.complete(false) }

    fun clearConversation() {
        if (_state.value.running) return
        conversation.clear()
        _state.value = ChatUiState()
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = AgentViewModel(container) as T
    }
}
