package mx.ipn.escom.agendaia.llm.usage

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Una fila por solicitud a la API: tokens y costo estimado (registro de consumo). */
@Entity(tableName = "consumo_ia")
data class UsageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val at: Long,
    val model: String,
    val promptTokens: Int,
    val completionTokens: Int,
    val costUsd: Double,
)

data class UsageTotals(val requests: Int = 0, val promptTokens: Int = 0, val completionTokens: Int = 0, val costUsd: Double = 0.0)

@Dao
interface UsageDao {
    @Insert
    suspend fun insert(entity: UsageEntity)

    @Query("SELECT COUNT(*) AS requests, COALESCE(SUM(promptTokens),0) AS promptTokens, COALESCE(SUM(completionTokens),0) AS completionTokens, COALESCE(SUM(costUsd),0) AS costUsd FROM consumo_ia")
    suspend fun totals(): UsageTotals

    @Query("SELECT COUNT(*) AS requests, COALESCE(SUM(promptTokens),0) AS promptTokens, COALESCE(SUM(completionTokens),0) AS completionTokens, COALESCE(SUM(costUsd),0) AS costUsd FROM consumo_ia")
    fun observeTotals(): Flow<UsageTotals>
}

/** Registro de consumo; interfaz para poder probar sin Room. */
interface UsageStore {
    suspend fun record(model: String, promptTokens: Int, completionTokens: Int)
    suspend fun totals(): UsageTotals
    fun observeTotals(): Flow<UsageTotals>
}

class RoomUsageStore(private val dao: UsageDao, private val clock: () -> Long = System::currentTimeMillis) : UsageStore {
    override suspend fun record(model: String, promptTokens: Int, completionTokens: Int) {
        dao.insert(
            UsageEntity(
                at = clock(),
                model = model,
                promptTokens = promptTokens,
                completionTokens = completionTokens,
                costUsd = mx.ipn.escom.agendaia.llm.Pricing.costUsd(promptTokens, completionTokens),
            ),
        )
    }

    override suspend fun totals() = dao.totals()
    override fun observeTotals(): Flow<UsageTotals> = dao.observeTotals().map { it }
}
