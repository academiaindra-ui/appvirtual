package com.example.telegramadmin.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.telegramadmin.data.local.entity.AuthorizedChatEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AuthorizedChatDao {

    @Query("SELECT * FROM authorized_chats ORDER BY title ASC")
    fun observeAll(): Flow<List<AuthorizedChatEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(chat: AuthorizedChatEntity)

    @Delete
    suspend fun delete(chat: AuthorizedChatEntity)

    @Query("SELECT * FROM authorized_chats")
    suspend fun getAllOnce(): List<AuthorizedChatEntity>
}
