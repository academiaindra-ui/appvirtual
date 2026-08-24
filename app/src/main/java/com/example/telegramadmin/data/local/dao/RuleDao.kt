package com.example.telegramadmin.data.local.dao

import androidx.room.*
import com.example.telegramadmin.data.local.entity.RuleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RuleDao {

    @Query("SELECT * FROM rules ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<RuleEntity>>

    @Query("SELECT * FROM rules WHERE isActive = 1")
    suspend fun getActiveRules(): List<RuleEntity>

    @Query("SELECT * FROM rules WHERE id = :id")
    suspend fun getById(id: Long): RuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: RuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rules: List<RuleEntity>)

    @Delete
    suspend fun delete(rule: RuleEntity)

    @Query("DELETE FROM rules")
    suspend fun clearAll()

    @Query("SELECT * FROM rules")
    suspend fun getAllOnce(): List<RuleEntity>
}
