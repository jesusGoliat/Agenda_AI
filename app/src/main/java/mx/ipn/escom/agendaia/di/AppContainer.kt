package mx.ipn.escom.agendaia.di

import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import mx.ipn.escom.agendaia.agent.AgentLoop
import mx.ipn.escom.agendaia.agent.RoomAgentHistory
import mx.ipn.escom.agendaia.alarms.alarmTools
import mx.ipn.escom.agendaia.calendar.calendarTools
import mx.ipn.escom.agendaia.data.AppDatabase
import mx.ipn.escom.agendaia.history.historyRepository
import mx.ipn.escom.agendaia.llm.BudgetGuard
import mx.ipn.escom.agendaia.llm.FakeLlm
import mx.ipn.escom.agendaia.llm.LlmClient
import mx.ipn.escom.agendaia.llm.LlmConfig
import mx.ipn.escom.agendaia.llm.OpenAiClient
import mx.ipn.escom.agendaia.llm.usage.RoomUsageStore
import mx.ipn.escom.agendaia.llm.usage.UsageStore
import mx.ipn.escom.agendaia.notes.notesTools
import mx.ipn.escom.agendaia.reminders.reminderTools
import mx.ipn.escom.agendaia.settings.SettingsRepository
import mx.ipn.escom.agendaia.tools.ToolRegistry

/**
 * Inyección de dependencias manual: un solo objeto por app, creado en [mx.ipn.escom.agendaia.AgendaApp].
 * Cada módulo aporta sus herramientas con una función `xxxTools(context)` en su propia carpeta,
 * así los PRs de cada integrante no editan este archivo.
 */
class AppContainer(val context: Context) {

    val settings = SettingsRepository(context)

    val toolRegistry: ToolRegistry by lazy {
        ToolRegistry(
            calendarTools(context) +
                alarmTools(context) +
                reminderTools(context) +
                notesTools(context),
        )
    }

    /** Configuración de OpenAI desde .env (vía BuildConfig). */
    val llmConfig: LlmConfig by lazy { LlmConfig.fromBuildConfig() }

    val usageStore: UsageStore by lazy { RoomUsageStore(AppDatabase.get(context).usageDao()) }

    /** Modelo real (OpenAI) o simulado según LLM_MOCK. */
    private val llm: LlmClient by lazy {
        if (llmConfig.mock) FakeLlm()
        else OpenAiClient(llmConfig, usageStore, BudgetGuard(usageStore, llmConfig.budgetUsd))
    }

    val agentLoop: AgentLoop by lazy {
        AgentLoop(llm, toolRegistry, RoomAgentHistory(historyRepository(context)))
    }

    /** Capa 1: ¿Android concedió este permiso? */
    fun isPermissionGranted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}
