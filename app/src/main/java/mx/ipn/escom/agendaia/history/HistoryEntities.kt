package mx.ipn.escom.agendaia.history

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Tipos de paso de una ejecución del agente (se guardan por nombre). */
enum class StepKind { INTERPRETANDO, PLAN, CONFIRMACION, HERRAMIENTA, RESPUESTA, ERROR }

/** Estado de una ejecución (se guarda por nombre). */
enum class RunStatus { EN_CURSO, COMPLETADO, CANCELADO, ERROR }

/** Una instrucción del usuario y su resultado. */
@Entity(tableName = "agent_runs")
data class AgentRunEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val instruction: String,
    val startedAt: Long,
    val finishedAt: Long? = null,
    val status: String,
    val finalAnswer: String? = null,
)

/** Paso de una ejecución. El borrado en cascada evita pasos huérfanos al limpiar el historial. */
@Entity(
    tableName = "agent_steps",
    foreignKeys = [
        ForeignKey(
            entity = AgentRunEntity::class,
            parentColumns = ["id"],
            childColumns = ["runId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("runId")],
)
data class AgentStepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val runId: Long,
    val at: Long,
    val kind: String,
    val title: String,
    val detail: String = "",
    val toolName: String? = null,
    val success: Boolean? = null,
)

data class RunWithSteps(
    @Embedded val run: AgentRunEntity,
    @Relation(parentColumn = "id", entityColumn = "runId") val steps: List<AgentStepEntity>,
)

@Dao
interface HistoryDao {
    @Insert
    suspend fun insertRun(run: AgentRunEntity): Long

    @Update
    suspend fun updateRun(run: AgentRunEntity)

    @Query("UPDATE agent_runs SET status = :status, finishedAt = :finishedAt, finalAnswer = :finalAnswer WHERE id = :id")
    suspend fun finishRun(id: Long, status: String, finishedAt: Long, finalAnswer: String?)

    @Insert
    suspend fun insertStep(step: AgentStepEntity): Long

    @Transaction
    @Query("SELECT * FROM agent_runs ORDER BY startedAt DESC")
    fun observeRuns(): Flow<List<RunWithSteps>>

    @Query("DELETE FROM agent_runs")
    suspend fun clearAll()
}
