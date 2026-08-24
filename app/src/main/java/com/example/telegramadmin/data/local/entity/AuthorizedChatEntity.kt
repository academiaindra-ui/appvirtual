package com.example.telegramadmin.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Chat, grupo o canal que el usuario autorizó explícitamente para que
 * el bot pueda enviarle mensajes o aplicar reglas automáticas.
 */
@Entity(tableName = "authorized_chats")
data class AuthorizedChatEntity(
    @PrimaryKey val chatId: Long,
    val title: String,
    val type: String, // private, group, supergroup, channel
    val addedAt: Long = System.currentTimeMillis()
)
