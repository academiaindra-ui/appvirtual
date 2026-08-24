package com.example.telegramadmin.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.telegramadmin.data.local.entity.ActivityLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ActivityLogDao {

    @Query("SELECT * FROM activity_log ORDER BY timestamp DESC LIMIT 500")
    fun observeRecent(): Flow<List<ActivityLogEntity>>

    @Insert
    suspend fun insert(entry: ActivityLogEntity)

    @Query("DELETE FROM activity_log")
    suspend fun clearAll()

    @Query("DELETE FROM activity_log WHERE timestamp < :olderThan")
    suspend fun pruneOlderThan(olderThan: Long)

    @Query("SELECT COUNT(*) FROM activity_log")
    suspend fun count(): Int

    /**
     * Conserva solo las [max] entradas más recientes y borra el resto.
     * Optimización de rendimiento: evita que la tabla crezca sin límite
     * cuando el bot procesa muchos mensajes; se invoca periódicamente
     * desde el motor según `EngineConfig.maxHistoryEntries`.
     */
    @Query(
        "DELETE FROM activity_log WHERE id NOT IN " +
            "(SELECT id FROM activity_log ORDER BY timestamp DESC LIMIT :max)"
    )
    suspend fun pruneKeepingLatest(max: Int)
}
